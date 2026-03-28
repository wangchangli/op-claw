# 第 3 步：项目骨架与核心运行时

这份文档记录 `op-claw` 的第 3 个阶段性动作：把前面已经确认好的 MVP 方案，真正落成一个 Java 多模块项目骨架，并放入第一批核心运行时代码。

## 这一步的目标

在这一阶段，我们不追求“系统立刻可用”，而是先把最重要的工程骨架固定下来，让后续开发建立在清晰边界之上。

这一阶段的目标是：

1. 建立 Maven 父工程
2. 建立 5 个子模块
3. 定义第一批核心领域对象
4. 定义第一批 SPI 接口
5. 放入最小 route、runtime、session store 实现
6. 建立 Spring Boot 应用入口

## 为什么先做这个

前两步已经明确了 OpenClaw 的核心架构，以及 Java MVP 的边界。接下来如果不先把骨架搭起来，后续每加一个功能都会反复讨论“类应该放哪里、模块怎么依赖、边界怎么划”。

所以这一阶段的重点是：

- 先固定项目结构
- 先固定对象语言
- 先固定依赖方向

只有这样，后面的 HTTP 通道、provider、CLI 和测试才能稳定长出来。

## 这一步实际做了什么

### 1. 建立父 Maven 工程

新增文件：

- [pom.xml](../pom.xml)

在父工程中完成了：

- Java 21 目标版本设定
- Spring Boot 依赖管理
- 多模块结构定义
- 编译插件和测试插件管理

### 2. 建立 5 个子模块

新增模块：

- [op-claw-core](../op-claw-core)
- [op-claw-app](../op-claw-app)
- [op-claw-adapter-openai](../op-claw-adapter-openai)
- [op-claw-adapter-http](../op-claw-adapter-http)
- [op-claw-cli](../op-claw-cli)

每个模块都补上了自己的 `pom.xml`。

### 3. 建立核心领域对象

核心对象放在 [op-claw-core](../op-claw-core) 中，主要包括：

- [ChatType](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/ChatType.java)
- [InboundMessage](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/InboundMessage.java)
- [RoutePeer](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/RoutePeer.java)
- [ResolvedRoute](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/ResolvedRoute.java)
- [SessionKey](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/SessionKey.java)
- [TranscriptEntry](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/TranscriptEntry.java)
- [SessionTranscript](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/SessionTranscript.java)
- [AgentRequest](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/AgentRequest.java)
- [AgentResponse](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/AgentResponse.java)
- [ReplyPayload](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/ReplyPayload.java)

这些对象的意义在于，它们把系统里的“业务语言”固定下来，避免后续代码到处拼装 Map、String 和匿名结构。

### 4. 建立 SPI 接口

核心 SPI 放在 [op-claw-core/src/main/java/ai/openclaw/opclaw/core/spi](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/spi) 中，主要包括：

- [ChannelAdapter](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/spi/ChannelAdapter.java)
- [ModelProvider](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/spi/ModelProvider.java)
- [SessionStore](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/spi/SessionStore.java)
- [RouteResolver](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/spi/RouteResolver.java)
- [AgentRuntime](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/spi/AgentRuntime.java)

这一步把“核心运行时”和“外围接入层”之间的边界先定义清楚了。

### 5. 放入第一批运行时实现

在 [op-claw-app](../op-claw-app) 中加入了：

- [OpClawApplication](../op-claw-app/src/main/java/ai/openclaw/opclaw/OpClawApplication.java)
- [OpClawProperties](../op-claw-app/src/main/java/ai/openclaw/opclaw/app/config/OpClawProperties.java)
- [CoreRuntimeConfiguration](../op-claw-app/src/main/java/ai/openclaw/opclaw/app/config/CoreRuntimeConfiguration.java)
- [DefaultRouteResolver](../op-claw-app/src/main/java/ai/openclaw/opclaw/app/runtime/DefaultRouteResolver.java)
- [DefaultAgentRuntime](../op-claw-app/src/main/java/ai/openclaw/opclaw/app/runtime/DefaultAgentRuntime.java)
- [FileSessionStore](../op-claw-app/src/main/java/ai/openclaw/opclaw/app/storage/FileSessionStore.java)
- [application.yml](../op-claw-app/src/main/resources/application.yml)

这些实现完成了 MVP 主链路中的几个核心点：

- 默认 routing
- session key 生成
- transcript 文件持久化
- 单轮 agent runtime 编排
- Spring Boot 启动装配

## 这一步的重要设计决策

### 决策 1：模块不再继续细分

虽然还可以把 `config`、`runtime`、`storage` 再单独拆模块，但第一阶段没有这么做。原因是当前更重要的是可理解性，而不是模块数量。

### 决策 2：先用文件型 transcript

没有引入数据库，而是先用 [FileSessionStore](../op-claw-app/src/main/java/ai/openclaw/opclaw/app/storage/FileSessionStore.java) 把 transcript 写成 JSONL 文件。这样实现简单、便于调试，也更适合学习阶段。

### 决策 3：先固定 SessionKey 语义

在 [SessionKey](../op-claw-core/src/main/java/ai/openclaw/opclaw/core/model/SessionKey.java) 中，先固定了：

- `agent:{agentId}:main`
- `agent:{agentId}:{channel}:direct:{senderId}`
- `agent:{agentId}:{channel}:group:{targetId}`

这一步非常关键，因为它决定后面的 route、transcript 和上下文复用是否稳定。

## 这一阶段的结果

经过这一步，`op-claw` 已经从“只有规划文档”的状态，进入了“有真实 Java 工程骨架”的状态。

虽然当时还没有打通真实 provider 和 HTTP 闭环，但核心骨架已经具备：

- 可理解的模块划分
- 可复用的领域对象
- 明确的 SPI 边界
- 可扩展的最小运行时

这意味着后续的功能添加将不再是临时拼接，而是在已有骨架上扩展。

## 当时遇到的问题

这一阶段主要是架构和项目结构层的工作，本身没有碰到产品逻辑层面的复杂问题。

真正暴露出来的两个后续问题是：

1. 本机 Java 版本还不是 Java 21
2. Maven 依赖解析受全局私有镜像配置影响

这两个问题留到了下一步处理。

## 下一步

下一步的重点不再是继续搭骨架，而是把环境打通，并让第一个完整闭环跑起来：

- 解决 Java 21
- 解决 Maven 仓库问题
- 接入 OpenAI 兼容 provider
- 增加 HTTP 测试通道
- 做端到端测试验证

对应文档：

- [04-build-environment-and-first-e2e.md](./04-build-environment-and-first-e2e.md)