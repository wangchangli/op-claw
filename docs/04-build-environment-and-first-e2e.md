# 第 4 步：构建环境打通与首个端到端闭环

这份文档记录 `op-claw` 的第 4 个阶段性动作：解决本地构建环境阻塞，并真正跑通第一条可验证的端到端消息链路。

## 这一步的目标

在第 3 步完成项目骨架后，还不能直接说 MVP 已经“能工作”。

这一阶段的目标是：

1. 打通 Java 21 构建环境
2. 解决 Maven 仓库解析问题
3. 接入 OpenAI 兼容 provider
4. 增加 HTTP 测试通道
5. 增加最小 CLI 占位命令
6. 增加端到端自动化测试
7. 验证 HTTP -> runtime -> provider -> transcript 链路真实可用

## 为什么必须先做这一步

仅有项目骨架并不能证明架构成立。

只有当下面这件事真实发生，MVP 才算开始站住：

- 发一条 HTTP 消息
- 路由出 session
- 带着历史去请求模型
- 返回一条回复
- 把 transcript 写到本地

所以这一阶段的重点，是把“看起来对”变成“真的能跑”。

## 这一步实际做了什么

### 1. 解决 Maven 全局私有镜像问题

当时本机的 `~/.m2/settings.xml` 指向了一个不可达的私有 Artifactory，导致依赖解析失败。

为了不破坏全局环境，项目内新增了：

- [.mvn/maven.config](../.mvn/maven.config)
- [.mvn/settings.xml](../.mvn/settings.xml)

这样 `op-claw` 会优先使用项目内的 Maven Central 配置，而不是继承不可达的全局私有镜像。

### 2. 解决 Java 21 环境问题

最开始本机只有：

- Java 19
- Java 8

项目目标是 Java 21，所以需要补齐 JDK 21。

一开始尝试过 Homebrew 公式安装 `openjdk@21`，但它需要完整 Xcode，这条路在当前环境下不可行。随后改成用户目录安装方案，把 Java 21 直接安装到：

- `~/Library/Java/JavaVirtualMachines/...`

这样无需 `sudo`，也不修改系统级路径。

之后通过下面方式确认可用：

```bash
/usr/libexec/java_home -V
```

并通过：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
```

切换到 Java 21。

### 3. 接入 OpenAI 兼容 provider

新增的主要文件：

- [OpenAiProviderProperties](../op-claw-adapter-openai/src/main/java/ai/openclaw/opclaw/adapter/openai/OpenAiProviderProperties.java)
- [OpenAiChatRequest](../op-claw-adapter-openai/src/main/java/ai/openclaw/opclaw/adapter/openai/OpenAiChatRequest.java)
- [OpenAiChatResponse](../op-claw-adapter-openai/src/main/java/ai/openclaw/opclaw/adapter/openai/OpenAiChatResponse.java)
- [OpenAiClient](../op-claw-adapter-openai/src/main/java/ai/openclaw/opclaw/adapter/openai/OpenAiClient.java)
- [OpenAiCompatibleProvider](../op-claw-adapter-openai/src/main/java/ai/openclaw/opclaw/adapter/openai/OpenAiCompatibleProvider.java)
- [OpenAiProviderConfiguration](../op-claw-adapter-openai/src/main/java/ai/openclaw/opclaw/adapter/openai/OpenAiProviderConfiguration.java)

这一步完成后，系统已经能够通过 OpenAI 兼容接口发起一轮最小 chat completion 请求。

### 4. 增加 HTTP 测试通道

新增的主要文件：

- [HttpChannelProperties](../op-claw-adapter-http/src/main/java/ai/openclaw/opclaw/adapter/http/HttpChannelProperties.java)
- [HttpAdapterConfiguration](../op-claw-adapter-http/src/main/java/ai/openclaw/opclaw/adapter/http/HttpAdapterConfiguration.java)
- [HttpInboundRequest](../op-claw-adapter-http/src/main/java/ai/openclaw/opclaw/adapter/http/HttpInboundRequest.java)
- [HttpReplyResponse](../op-claw-adapter-http/src/main/java/ai/openclaw/opclaw/adapter/http/HttpReplyResponse.java)
- [HttpMessageController](../op-claw-adapter-http/src/main/java/ai/openclaw/opclaw/adapter/http/HttpMessageController.java)

这一步把第一个真正的“channel”落地了，虽然它只是一个 HTTP 测试通道，但它已经具备真正的入站适配意义。

### 5. 增加最小 CLI

新增的主要文件：

- [OpClawCli](../op-claw-cli/src/main/java/ai/openclaw/opclaw/cli/OpClawCli.java)
- [GatewayRunCommand](../op-claw-cli/src/main/java/ai/openclaw/opclaw/cli/GatewayRunCommand.java)
- [ConfigValidateCommand](../op-claw-cli/src/main/java/ai/openclaw/opclaw/cli/ConfigValidateCommand.java)
- [AgentRunCommand](../op-claw-cli/src/main/java/ai/openclaw/opclaw/cli/AgentRunCommand.java)
- [StatusCommand](../op-claw-cli/src/main/java/ai/openclaw/opclaw/cli/StatusCommand.java)

当前 CLI 还是最小占位版本，但已经把“后续作为控制入口”这条路径固定下来。

### 6. 完善 README 和运行说明

更新了 [README.md](../README.md)，加入：

- Java 21 切换方式
- 编译命令
- 启动应用命令
- 发送 HTTP 测试消息的示例
- 测试命令

这样后续每次都可以基于 README 重跑当前阶段。

### 7. 增加端到端测试

新增测试文件：

- [HttpMessageFlowTest](../op-claw-app/src/test/java/ai/openclaw/opclaw/app/HttpMessageFlowTest.java)

这个测试用 `MockWebServer` 模拟 OpenAI 兼容接口，并验证：

- HTTP 消息可以得到回复
- 同一 sender 会复用同一 session
- 不同 sender 会生成不同 session
- transcript 文件被正确写入

## 这一阶段的重要修正

### 修正 1：HTTP adapter 不应该反向依赖 app 配置类

在初版实现中，HTTP adapter 一度错误依赖了 app 模块中的配置对象，这会破坏模块边界。

后来改成：

- HTTP adapter 自己持有 `HttpChannelProperties`

这样 adapter 边界恢复正确，依赖方向也更清晰。

### 修正 2：Provider 代码避免使用不必要的 JDK 特性假设

在 provider 实现中做了一个小修正，避免把 `List` 的访问写得过于依赖特定方法，从而保持实现简单、直观、稳定。

## 这一步的结果

经过这一阶段，`op-claw` 已经不只是“可以编译的项目骨架”，而是一个真正可以验证主链路的 MVP 原型：

- 项目可以在 Java 21 下编译
- 项目内 Maven 配置可独立工作
- HTTP 通道可以接收入站消息
- runtime 可以根据 sender 生成稳定 session
- provider 可以发起一轮 OpenAI 兼容请求
- transcript 可以写入本地文件
- 端到端测试可以证明这条链路成立

## 实际验证命令

这一步中真正跑过的重要命令包括：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
mvn -q -DskipTests compile
```

以及：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
mvn -q test
```

测试结果通过，说明端到端链路成立。

## 到这一步时，MVP 已经具备的能力

1. Java 多模块工程可构建
2. 有明确的 core、app、adapter、cli 边界
3. 可以通过 HTTP 接口接收入站消息
4. 可以按 sender 生成稳定 session key
5. 可以将历史消息持久化为 transcript 文件
6. 可以通过 OpenAI 兼容协议完成一轮模型调用
7. 可以通过自动化测试验证上述行为

## 下一步

下一步不再是证明“能不能跑”，而是增强当前 MVP，使它更像一个真正可用的内核。优先方向包括：

- 让 CLI 真正调用 runtime
- 增加配置校验和健康检查
- 增加 group session 测试
- 改进错误响应
- 整理 transcript 文件结构

等这些都稳定后，再进入第一个真实 channel，例如 Telegram。