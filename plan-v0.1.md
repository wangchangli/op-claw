## Plan: Java OpenClaw Learning MVP

先用“边学边做”的方式在 op-claw 中实现一个 Java 21 的 OpenClaw 最小可用版。顺序不是先追求完整工程，而是先建立对 OpenClaw 核心架构的理解，再把最重要的 4 条主链路做出来：配置、路由、会话、模型调用。MVP 只追求能稳定跑通一条最小使用链路：HTTP 测试消息 -> 路由 -> 会话历史 -> OpenAI 兼容模型 -> 文本回复。等这条链路稳定后，再逐步扩展真实渠道、插件、工具和更完整的 CLI。

**Steps**
1. Phase A - 先学清楚 OpenClaw 的核心骨架
   先把 OpenClaw 拆成几个你必须理解的部分：Gateway、Channel、Routing、Session、Agent Runtime、Provider、Plugin SDK、Config。每一块都用“它解决什么问题、核心输入输出是什么、在代码里在哪里”来理解，而不是先看实现细节。这个阶段的目标是建立正确的心智模型。
2. Phase B - 圈定 Java MVP 的最小功能面
   在理解原版骨架后，只保留第一阶段真正必要的能力：独立配置文件、基础 session key、文件型 transcript、一个默认 agent、一个 OpenAI 兼容 provider、一个 HTTP 测试通道、最小 gateway 入口、最小 CLI。明确哪些内容后置，例如 Telegram、Discord、工具循环、媒体、外部插件、Dashboard。
3. Phase C - 项目骨架与模块边界
   在 op-claw 建立多模块 Maven 工程，但模块数量保持克制，优先保证你容易理解。建议最初只拆成 core、app、adapter-openai、adapter-http、cli 五块，而不是一开始过度细分。等你真正感到边界稳定后，再进一步拆 config 或 runtime 模块。
4. Phase D - 先定义领域模型，再写框架代码
   先定义最关键的数据结构和接口：InboundMessage、RoutePeer、ResolvedRoute、SessionKey、TranscriptEntry、AgentRequest、AgentResponse、ChannelAdapter、ModelProvider、SessionStore。这个阶段不急着接 Spring Controller；先把系统的语言建立起来，否则后面代码会越来越乱。
5. Phase E - 路由与会话主链路
   优先实现 session key 和 route resolver，因为这两者决定整个系统如何“记住对话”。第一阶段只支持默认 agent、direct 与 group 两种基本语义，以及基础 channel 或 account 维度。不要一开始实现 OpenClaw 的全部 binding 能力，但接口要给未来扩展留口子。
6. Phase F - 模型调用主链路
   实现一个 OpenAI 兼容 provider，先支持最基础的文本请求和文本响应。这里优先做非流式调用，因为它最容易验证链路；流式输出可以放在 MVP 尾声或下一阶段。目标是先证明 Java 版 runtime 已经能带着历史消息完成一轮对话。
7. Phase G - HTTP 测试通道与最小 Gateway
   用 Spring Boot 提供一个最小 app 入口和 HTTP 测试通道。接收到一条入站消息后，统一走 route -> session -> provider -> reply 的主链路。这个通道本质上是给你学习和调试用的，它的价值是帮助你在没有真实 Telegram 或 Discord 集成时先验证架构。
8. Phase H - 最小 CLI 与样例配置
   加一个非常轻量的 CLI，命令只保留最必要的几个，例如 gateway run、config validate、agent run、status。再提供一份最小样例配置和最小 README，让你每次都能从命令行重跑整个系统，形成稳定的学习闭环。
9. Phase I - MVP 收口与扩展路线
   当上面的主链路稳定后，再决定下一步优先做什么。建议扩展顺序是：Telegram channel -> streaming -> 更完整 CLI -> 插件加载 -> 工具调用循环。不要同时开多个方向，否则会一边学一边失焦。

**Relevant files**
- /Users/changliwang/workspace/openclaw/README.md — 理解产品定位、用户路径、核心能力边界的最佳入口
- /Users/changliwang/workspace/openclaw/VISION.md — 理解项目目标、设计取舍、为什么要保持 core 精简
- /Users/changliwang/workspace/openclaw/src/gateway/server.impl.ts — Gateway 在原版里承担哪些职责，便于判断 Java 版第一阶段要裁掉什么
- /Users/changliwang/workspace/openclaw/src/channels/plugins/types.plugin.ts — Channel 在原版中的抽象边界，便于设计 Java adapter 接口
- /Users/changliwang/workspace/openclaw/src/routing/resolve-route.ts — 路由输入输出与匹配层次的主要参考
- /Users/changliwang/workspace/openclaw/src/routing/session-key.ts — session key 语义、normalization 和线程扩展的主要参考
- /Users/changliwang/workspace/openclaw/src/auto-reply/dispatch.ts — 最小消息处理主链路的参考
- /Users/changliwang/workspace/openclaw/src/config/io.ts — 配置系统在原版里负责哪些事情，便于 MVP 做减法
- /Users/changliwang/workspace/openclaw/src/cli/program/core-command-descriptors.ts — Java CLI 第一阶段保留哪些命令名的参考
- /Users/changliwang/workspace/openclaw/src/plugin-sdk/core.ts — Plugin SDK 概念兼容的主要参考

**Verification**
1. 你能够用自己的话解释 OpenClaw 的 6 个核心部分各自负责什么，以及为什么 Gateway 不能直接等于“一个聊天接口”。
2. 在 op-claw 中跑起最小 app，用 HTTP 发一条消息，验证链路：入站 -> route -> session load -> model call -> transcript append -> reply。
3. 连续发送两条同一会话消息，验证上下文被正确保留，而不是每次都无状态。
4. 切换一个不同 sender 或不同 channel scope，验证 session key 分离正确。
5. 用 mock OpenAI 兼容服务验证 provider，请求结构和错误处理都可控。
6. 让 CLI 完成一次最小本地运行，确保样例配置、应用入口和测试通道三者是一致的。

**Decisions**
- 当前目标是“学习驱动的 MVP”，不是第一阶段就做成原版 OpenClaw 的 Java 替代品
- 第一阶段最重要的是心智模型和主链路打通，不是功能数量
- 配置和状态先独立设计，保留概念兼容，不追求与 TS 版共享本地数据
- Provider 先直接基于 WebClient 实现，避免过早引入额外抽象
- 模块拆分先保守，保证你能看懂和控制复杂度，再逐步细化

**Further Considerations**
1. 如果你希望更快得到“能用的东西”，第二阶段优先补 Telegram；如果你希望更快理解架构，第二阶段优先补 streaming 和更清晰的 runtime 分层。
2. 如果后面发现 Spring Boot 对最小 CLI 不够顺手，可以把 CLI 保持成独立模块，不强行和 app 生命周期绑死。
3. 在 Java 版里，很多原版 TypeScript 的灵活设计需要收敛成更明确的对象模型；这不是坏事，反而是这次重构最有价值的学习点。
