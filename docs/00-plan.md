# op-claw 总体计划

## 目标

以“边学边做”的方式，在这个仓库里实现一个 Java 版本的 OpenClaw。

第一阶段的目标不是追求和 OpenClaw 完全对齐，而是先做出一个稳定的 MVP，证明 OpenClaw 的核心架构可以在 Java 中成立。这个 MVP 需要打通以下关键链路：

- 入站消息
- 路由解析
- 会话加载
- 模型调用
- 回复生成
- transcript 持久化

这个 MVP 应该足够小，小到可以从头看到尾；同时也要足够稳，能作为后续扩展的基础。

## 项目原则

1. 先理解原版架构，再复制行为。
2. 第一版尽量小而完整，不追求功能堆叠。
3. 在关键处保留 OpenClaw 的核心概念：gateway、channel 抽象、routing、session key 语义、provider 边界、plugin 边界。
4. 在主消息链路稳定之前，推迟高级功能。
5. 优先保证对象边界和职责清晰，而不是过早追求功能数量。
6. 每完成一个明确步骤，都补一份过程文档，记录当时做了什么、为什么这样做、结果如何、下一步是什么。
7. 每个阶段完成后，如果这一阶段涉及代码或文件修改，就用 Git 提交一次对应变更，保留清晰的阶段演进记录。

## 推进顺序

### 阶段 A - 先理解 OpenClaw

从三个角度理解 OpenClaw：

- 产品视角
- 架构视角
- 代码组织视角

重点理解这些部分：

- Gateway
- Channel 抽象
- Routing
- Session key 语义
- Agent runtime
- Provider 抽象
- Plugin SDK
- Config 和状态管理

产出：

- [01-openclaw-core-architecture.md](./01-openclaw-core-architecture.md)

### 阶段 B - 圈定 Java MVP 边界

只保留能够证明架构成立的能力：

- 最小 gateway 应用
- 最小配置模型
- route resolver
- session key 规则
- 文件型 transcript 存储
- 一个默认 agent
- 一个 OpenAI 兼容 provider
- 一个 HTTP 测试通道
- 最小 CLI
- 仅保留内部 SPI 边界

产出：

- [02-java-mvp-implementation-outline.md](./02-java-mvp-implementation-outline.md)

### 阶段 C - 搭建项目骨架

创建一个小型多模块 Maven 工程，模块包括：

- `op-claw-core`
- `op-claw-app`
- `op-claw-adapter-openai`
- `op-claw-adapter-http`
- `op-claw-cli`

第一版避免过度拆分。只有在边界已经被证明有价值时，再新增模块。

### 阶段 D - 先实现系统的“语言”

在接入框架代码之前，先定义领域对象和 SPI 接口。

核心领域对象：

- `InboundMessage`
- `RoutePeer`
- `ResolvedRoute`
- `SessionKey`
- `TranscriptEntry`
- `SessionTranscript`
- `AgentRequest`
- `AgentResponse`
- `ReplyPayload`

核心 SPI 接口：

- `ChannelAdapter`
- `ModelProvider`
- `SessionStore`
- `RouteResolver`
- `AgentRuntime`

### 阶段 E - 实现主消息链路

先打通最小工作链路：

1. 接收 HTTP 消息
2. 规范化为 `InboundMessage`
3. 解析 route
4. 加载 session transcript
5. 调用 model provider
6. 追加 transcript
7. 返回 reply payload

### 阶段 F - 增加可操作入口

增加：

- Spring Boot 应用入口
- HTTP 测试接口
- 最小 CLI 命令
- 样例配置

### 阶段 G - 验证并迭代

重点验证：

- 同一个 sender 会复用同一条 session
- 不同 sender 或 group 会生成不同 session
- transcript 在重启后仍然可恢复
- provider 请求格式正确
- 整条链路可以通过 CLI 或 HTTP 在本地重跑

## MVP 定义

当下面这些条件全部成立时，MVP 才算完成：

1. 项目可以通过 Maven 构建
2. 配置可以正常加载
3. 本地 HTTP 请求能够触发 AI 回复
4. 会话历史可以被持久化并复用
5. 主消息链路可理解、可测试
6. 后续新增第二个 channel 时，不需要重做核心设计

## 明确后置的内容

以下内容不属于第一阶段：

- Telegram、Discord、Slack 等真实 channel
- 流式输出
- 工具调用循环
- 媒体处理链路
- Dashboard 或 Web UI
- 外部插件加载
- 高级安全与 pairing 规则
- 复杂 binding 规则
- 多 provider failover

## 当前文档集合

- [00-plan.md](./00-plan.md)
- [01-openclaw-core-architecture.md](./01-openclaw-core-architecture.md)
- [02-java-mvp-implementation-outline.md](./02-java-mvp-implementation-outline.md)
- [03-project-skeleton-and-core-runtime.md](./03-project-skeleton-and-core-runtime.md)
- [04-build-environment-and-first-e2e.md](./04-build-environment-and-first-e2e.md)
- [05-validation-and-cli-runtime.md](./05-validation-and-cli-runtime.md)
- [06-config-health-and-errors.md](./06-config-health-and-errors.md)