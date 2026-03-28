# Java MVP 实现大纲

这份文档记录 `op-claw` 的第二步规划：把第一个 Java MVP 定义成一个足够小、便于学习、又方便后续扩展的版本。

## 1. MVP 目标

当本地 Java 服务能够完成下面这条链路时，第一阶段就算达标：

1. 通过 HTTP 接收一条测试消息
2. 把它规范化成领域内的消息对象
3. 解析 route 和 session key
4. 读取该 session 的 transcript 历史
5. 调用 OpenAI 兼容模型 provider
6. 持久化 user 和 assistant 消息
7. 返回文本回复

这个目标是刻意收窄的。重点是验证架构是否成立，而不是复刻完整 OpenClaw 产品。

## 2. 建议的模块结构

第一版只保留五个模块。

### `op-claw-core`

职责：

- 领域对象
- SPI 接口
- session key 语义
- routing 契约
- transcript 契约

### `op-claw-app`

职责：

- Spring Boot 启动入口
- 应用服务
- runtime orchestration
- 配置绑定
- composition root

### `op-claw-adapter-openai`

职责：

- OpenAI 兼容 API 客户端
- provider 实现
- 请求与响应映射

### `op-claw-adapter-http`

职责：

- HTTP 测试接口
- 请求到领域对象的映射
- reply payload 到 HTTP 响应的映射

### `op-claw-cli`

职责：

- 操作命令入口
- 本地配置校验
- 启动 app 或直接发起单轮 agent 测试

## 3. 核心领域对象

第一版实现之前，先把系统的“语言”定义清楚。

### 入站消息

`InboundMessage`

建议字段：

- `channel`
- `accountId`
- `chatType`
- `senderId`
- `targetId`
- `threadId`
- `text`
- `messageId`
- `receivedAt`

### Routing

`RoutePeer`

- `kind`
- `id`

`ResolvedRoute`

- `agentId`
- `sessionKey`
- `mainSessionKey`
- `matchedBy`

### Session 和 transcript

`SessionKey`

- 用来包装 canonical session key 字符串

`TranscriptEntry`

- `role`
- `content`
- `timestamp`

`SessionTranscript`

- `sessionKey`
- `entries`

### 模型调用相关

`AgentRequest`

- `agentId`
- `sessionKey`
- `userMessage`
- `history`

`AgentResponse`

- `text`
- `provider`
- `model`

### 回复对象

`ReplyPayload`

- `text`
- `sessionKey`
- `metadata`

## 4. 第一批 SPI 接口

### `ChannelAdapter`

用途：

- 把外部请求转换成 `InboundMessage`
- 把 `ReplyPayload` 转成外部响应或发送动作

### `ModelProvider`

用途：

- 接收 `AgentRequest`
- 返回 `AgentResponse`

### `SessionStore`

用途：

- 按 `SessionKey` 加载 transcript
- 追加 transcript entry

### `RouteResolver`

用途：

- 把 `InboundMessage` 映射成 `ResolvedRoute`

### `AgentRuntime`

用途：

- 编排 route 解析、历史加载、provider 调用、transcript 持久化和 reply 生成

## 5. 最小 session key 规则

第一版需要保持 session key 规则明确且稳定。

建议形式：

- 主会话：`agent:{agentId}:main`
- 私聊会话：`agent:{agentId}:{channel}:direct:{senderId}`
- 群聊会话：`agent:{agentId}:{channel}:group:{targetId}`

这已经足够接近 OpenClaw 的语义，既保留关键架构行为，也足够简单。

## 6. 最小 routing 规则

第一版 `RouteResolver` 只做下面这些事：

- 始终使用默认 agent `main`
- 当 `chatType=direct` 时，按 sender 路由
- 当 `chatType=group` 时，按 target 或 room id 路由
- 在 session key 中包含 channel 维度

更复杂的逻辑都放后面。

## 7. 最小配置模型

第一版配置结构要保留 OpenClaw 风格的概念，但不追求和 TypeScript 原版完全兼容。

建议 section：

- `gateway`
- `agents`
- `models`
- `channels`
- `session`
- `storage`

示例：

```yaml
gateway:
  port: 18789

agents:
  defaultAgentId: main

models:
  defaultProvider: openai
  providers:
    openai:
      baseUrl: https://api.openai.com
      apiKey: ${OPENAI_API_KEY}
      model: gpt-4.1

channels:
  http:
    enabled: true
    token: dev-token

session:
  mode: per-sender

storage:
  rootDir: ~/.op-claw
```

## 8. 主消息链路

第一版端到端实现要严格遵循下面这条路径：

1. 接收 HTTP 请求
2. 把请求映射成 `InboundMessage`
3. 解析 route
4. 按 session key 加载 transcript
5. 构建 `AgentRequest`
6. 调用 `ModelProvider`
7. 追加 user entry 和 assistant entry 到 transcript
8. 返回 `ReplyPayload`

这就是 MVP 的中心链路。

## 9. HTTP 测试通道

建议接口：

- `POST /api/messages`

建议请求体：

```json
{
  "channel": "http-test",
  "senderId": "user-001",
  "chatType": "direct",
  "text": "你好，介绍一下你自己"
}
```

建议响应体：

```json
{
  "sessionKey": "agent:main:http-test:direct:user-001",
  "reply": "..."
}
```

这个 HTTP adapter 的主要目的，是在接入真实 channel 之前先验证整体架构。

## 10. Transcript 存储

第一版建议使用文件系统，而不是数据库。

推荐方式：

- 每个 session 一个 JSONL 文件
- 每行一个 transcript entry
- 文件路径通过 session key 的安全编码或 hash 生成

原因：

- 实现简单
- 便于调试
- 易于手工检查
- 很适合学习阶段

## 11. OpenAI 兼容 provider 的范围

第一版 provider 只支持：

- `baseUrl`
- `apiKey`
- `model`
- 文本 chat history
- timeout
- 基础错误映射

第一版不要尝试支持：

- function calling
- structured output
- 多模态输入
- provider failover
- token accounting

## 12. 最小 CLI 范围

第一版 CLI 只保留：

- `gateway run`
- `config validate`
- `agent run`
- `status`

CLI 的目标是让系统可观察、可重跑，而不是和 OpenClaw 原版完全对齐。

## 13. 建议实现顺序

1. 父 Maven 工程
2. 模块骨架
3. 配置模型
4. 核心领域对象
5. session key 实现
6. 文件型 `SessionStore`
7. `RouteResolver`
8. OpenAI 兼容 `ModelProvider`
9. `AgentRuntime`
10. HTTP adapter
11. CLI 命令
12. 测试和样例配置

## 14. 第一批类清单

### `op-claw-core`

- `InboundMessage`
- `ChatType`
- `RoutePeer`
- `ResolvedRoute`
- `SessionKey`
- `TranscriptEntry`
- `SessionTranscript`
- `AgentRequest`
- `AgentResponse`
- `ReplyPayload`
- `ChannelAdapter`
- `ModelProvider`
- `SessionStore`
- `RouteResolver`
- `AgentRuntime`

### `op-claw-app`

- `OpClawApplication`
- `DefaultAgentRuntime`
- `DefaultRouteResolver`
- `FileSessionStore`
- `OpClawProperties`

### `op-claw-adapter-openai`

- `OpenAiCompatibleProvider`
- `OpenAiClient`
- `OpenAiChatRequest`
- `OpenAiChatResponse`

### `op-claw-adapter-http`

- `HttpMessageController`
- `HttpInboundRequest`
- `HttpReplyResponse`

### `op-claw-cli`

- `OpClawCli`
- `GatewayRunCommand`
- `ConfigValidateCommand`
- `AgentRunCommand`
- `StatusCommand`

## 15. MVP 完成标准

当下面这些条件全部满足时，第一阶段就完成：

1. 项目可以干净构建
2. 配置可以加载并通过校验
3. 一次 HTTP 请求可以触发模型回复
4. 同一 sender 的后续消息会复用同一份 transcript
5. 不同 session scope 之间保持隔离
6. 下一步增加第二个 channel 时，不需要重构 runtime core

## 16. MVP 之后的后续工作

建议第二阶段按下面顺序继续推进：

1. Telegram channel
2. 流式输出
3. 更完整的 CLI
4. plugin loading
5. tool execution loop
6. 更丰富的 routing 和 binding 规则