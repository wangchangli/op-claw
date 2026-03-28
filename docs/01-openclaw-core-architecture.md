# OpenClaw 核心架构说明

这份文档记录 `op-claw` 的第一步学习内容：在用 Java 重建 OpenClaw 之前，先理解 OpenClaw 的核心组织方式。

## 1. OpenClaw 是什么

OpenClaw 不是一个简单的“LLM 聊天壳”。

它更像一个本地运行的 AI 控制平面，把下面这些东西统一到同一个系统里：

- 消息渠道
- AI 模型提供商
- 对话路由
- 会话持久化
- 工具与自动化能力
- CLI、Web UI 等控制入口

从用户角度看，它的使用路径很简单：安装、跑 onboarding、启动 gateway、发送消息。但从内部架构看，它是一个长期运行、持续维护状态、并且要连接很多外部系统的产品。

主要参考资料：

- OpenClaw 入门文档：https://docs.openclaw.ai/start/getting-started
- OpenClaw 仓库概览：`/Users/changliwang/workspace/openclaw/README.md`
- OpenClaw 项目愿景：`/Users/changliwang/workspace/openclaw/VISION.md`

## 2. 最核心的消息路径

OpenClaw 最重要的架构主链路是：

`入站消息 -> Channel -> Route Resolver -> Session -> Agent Runtime -> Provider -> Reply Dispatcher -> 出站 Channel`

只要这条链路稳定，其他能力都可以继续往上叠加。

## 3. Gateway

参考代码：

- `/Users/changliwang/workspace/openclaw/src/gateway/server.impl.ts`

### 它解决什么问题

Gateway 是系统中枢。它负责协调运行时状态、channel 集成、配置加载、agent 调用，以及整个控制面的入口。

### 主要职责

- 加载配置
- 初始化 secrets 和鉴权
- 加载插件
- 启动运行时服务
- 暴露 HTTP 和 WebSocket 接口
- 接收入站事件
- 把消息派发到 agent 主链路
- 管理 session 和系统状态

### 为什么对 Java 版重要

Java MVP 也必须有 gateway，但第一版只需要“最小 gateway”。只保留跑通主消息链路所需要的职责即可。

### MVP 需要保留

- 应用启动入口
- 运行时 wiring
- 入站消息派发
- 配置加载

### MVP 先不做

- 完整 WebSocket 控制面
- 远程节点
- sidecar 服务
- Tailscale 暴露
- 高级热重载行为

## 4. Channel 抽象

参考代码：

- `/Users/changliwang/workspace/openclaw/src/channels/plugins/types.plugin.ts`

### 它解决什么问题

每个平台的消息协议都不同。OpenClaw 通过统一的 channel plugin 契约，避免把 Telegram、Discord、Slack 这些平台逻辑硬编码进 core。

### 主要职责

- 解析和校验 channel 配置
- 接收入站消息或轮询消息
- 规范化入站消息
- 发送出站消息
- 暴露平台特有能力
- 应用平台特有规则，例如 mentions 或安全策略

### 为什么对 Java 版重要

Java 版要保留这个抽象，而不是保留原版所有 feature surface。第一版只需要一个足以证明边界合理的 adapter。

### MVP 需要保留

- `ChannelAdapter` 这条边界
- 一个 HTTP 测试 channel
- 一个统一的入站消息模型

### MVP 先不做

- Telegram
- Discord
- Slack
- mention gating
- pairing 和 allowlist 逻辑
- action API

## 5. Routing

参考代码：

- `/Users/changliwang/workspace/openclaw/src/routing/resolve-route.ts`

### 它解决什么问题

不是所有消息都应该落在同一段上下文里。Routing 决定某条入站消息应该交给哪个 agent、哪个 session 来处理。

### 常见输入

- channel id
- account id
- sender id
- peer 类型
- group 或 channel id
- thread 或 parent context

### 常见输出

- `agentId`
- `sessionKey`
- `mainSessionKey`
- `matchedBy`

### 为什么对 Java 版重要

Java MVP 即使很小，也必须有 routing。没有 routing，系统就没法正确维护会话边界。

### MVP 需要保留

- 默认 agent
- direct chat route
- group route
- 基础 channel 维度

### MVP 先不做

- guild 或 team 匹配
- role-based binding
- 高级 binding 编译
- 跨 channel identity link

## 6. Session 模型

参考代码：

- `/Users/changliwang/workspace/openclaw/src/routing/session-key.ts`

### 它解决什么问题

系统需要一个稳定规则，来判断哪些消息属于同一段对话。

### 为什么 session key 很关键

OpenClaw 并不是把记忆当成一串散乱消息，而是把历史附着在结构化 session key 上。这个 key 同时是持久化单位，也是上下文复用单位。

### 示例语义

- `agent:main:main`
- `agent:main:http-test:direct:user-001`
- `agent:main:http-test:group:team-room-1`

### 为什么对 Java 版重要

这是 OpenClaw 里最值得保留的概念之一。它简单、稳定，而且直接决定上下文边界是否正确。

### MVP 需要保留

- 明确的 `SessionKey` 值对象
- direct session scope
- group session scope
- 按 session key 持久化 transcript

### MVP 先不做

- 复杂 thread suffix 语义
- alias 兼容
- identity link 折叠

## 7. Agent runtime

参考代码：

- `/Users/changliwang/workspace/openclaw/src/auto-reply/dispatch.ts`

### 它解决什么问题

Agent runtime 负责把一次入站消息转成一次 assistant turn。它会带上历史消息、模型选择和回复组装逻辑来完成这一轮处理。

### 主要职责

- 补全 inbound context
- 加载 session 历史
- 构建模型请求
- 调用 provider
- 收集回答
- 追加 transcript
- 生成 reply payload

### 为什么对 Java 版重要

这是 MVP 的核心。第一版 runtime 应该刻意做薄，只处理单轮文本对话。

### MVP 需要保留

- 加载历史
- 调用 provider
- 持久化 user 和 assistant 消息
- 返回文本回复

### MVP 先不做

- tools
- streaming block
- subagent
- 高级 prompt 组装
- 多模态 turn

## 8. Provider 抽象

高层参考：

- `/Users/changliwang/workspace/openclaw/README.md`

### 它解决什么问题

不同模型提供商有不同 API 和鉴权方式。OpenClaw 通过 provider boundary 把它们隔离在 core 之外。

### 为什么对 Java 版重要

MVP 虽然只需要一个 provider 实现，但仍然必须先定义抽象，否则核心 runtime 会永久绑死在某一种 HTTP schema 上。

### MVP 需要保留

- `ModelProvider` 接口
- 一个 OpenAI 兼容实现
- 文本请求与文本响应

### MVP 先不做

- Anthropic
- Gemini
- model failover
- usage accounting
- 更高级的 provider 能力

## 9. Config 和状态管理

参考代码：

- `/Users/changliwang/workspace/openclaw/src/config/io.ts`

### 它解决什么问题

OpenClaw 是一个长期运行的系统，所以配置不是简单的启动参数，而是架构的一部分。

### 原版主要职责

- 解析 JSON5
- 处理环境变量替换
- 应用默认值
- 校验配置结构
- 管理配置持久化相关问题
- 安全演进 legacy config

### 为什么对 Java 版重要

Java 版要保留“结构化配置 + 本地状态目录”的理念，但第一版必须大幅简化实现。

### MVP 需要保留

- 一份本地配置文件
- 环境变量支持
- 基础校验
- transcript 的存储根目录

### MVP 先不做

- include 文件
- config migration 系统
- 写回审计
- 与 TypeScript 配置完全兼容

## 10. Plugin 边界

参考代码：

- `/Users/changliwang/workspace/openclaw/src/plugin-sdk/index.ts`
- `/Users/changliwang/workspace/openclaw/src/plugin-sdk/core.ts`

### 它解决什么问题

OpenClaw 希望保持 core 可扩展。新的 channel、provider 和可选能力，理论上都应该通过一条明确的 SDK 边界接入。

### 为什么对 Java 版重要

Java MVP 需要保留“可扩展边界”的概念，但不需要一开始就实现完整 plugin runtime。

### MVP 需要保留

- 内部 SPI 接口
- 清晰的 adapter 边界

### MVP 先不做

- 外部 jar 加载
- plugin 安装流程
- 完整 SDK surface

## 11. CLI 作为控制入口

参考代码：

- `/Users/changliwang/workspace/openclaw/src/cli/program/core-command-descriptors.ts`

### 它解决什么问题

OpenClaw 是 terminal-first 的。CLI 是系统的主要控制和观察入口之一。

### 为什么对 Java 版重要

MVP 不需要原版那样完整的 CLI，但仍然应该暴露最小可操作入口。

### MVP 需要保留

- `gateway run`
- `config validate`
- `agent run`
- `status`

### MVP 先不做

- onboarding
- dashboard
- backup 和 reset 流程
- 完整消息管理命令

## 12. 给 op-claw 的架构总结

对 Java 重写来说，最需要保留的 OpenClaw 概念是：

1. 一个统一的入站消息模型
2. 先做 route resolution，再做 model invocation
3. 结构化的 session key 语义
4. 基于 transcript 的上下文复用
5. provider 和 channel 的边界
6. 一个明确但尽量薄的 agent runtime

其他能力都可以后续继续叠加。