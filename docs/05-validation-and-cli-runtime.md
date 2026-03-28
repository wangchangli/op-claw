# 第 5 步：验证闭环补齐与 CLI 接入真实运行时

这份文档记录 `op-claw` 的第 5 个阶段性动作：把第 4 步里已经跑通的 MVP 原型，继续补齐关键验证，并把 CLI 从占位命令变成真正可以调用 runtime 的入口。

## 这一步的目标

第 4 步证明了最小 HTTP 链路可以工作，但还不能说第一阶段的验证已经完整。

这一阶段的目标是：

1. 补上 group session 相关验证
2. 验证 provider 请求格式是否正确
3. 验证 transcript 在“新实例重新加载”场景下仍然可恢复
4. 让 CLI 的 `agent-run` 真正接入 Spring runtime

这一步的重点不是继续扩展功能，而是把“已经有的 MVP”验证扎实。

## 为什么先做这一步

在继续做健康检查、配置校验、错误处理之前，先补验证闭环有两个好处：

- 先把 MVP 的成立条件验证完整
- 给后续增强建立更稳定的回归基线

如果这一步不做，后面每一次增强都容易变成“边改边猜现在到底有没有被破坏”。

## 这一步实际做了什么

### 1. 让 CLI 的 `agent-run` 接入真实 runtime

更新了：

- [op-claw-cli/pom.xml](../op-claw-cli/pom.xml)
- [AgentRunCommand](../op-claw-cli/src/main/java/ai/openclaw/opclaw/cli/AgentRunCommand.java)

这里的关键变化是：

- `op-claw-cli` 不再只依赖 `op-claw-core`
- `AgentRunCommand` 会启动一个非 Web 的 Spring 上下文
- 然后直接获取 `AgentRuntime` bean
- 再把 CLI 参数组装成 `InboundMessage`
- 最终输出真实的 `sessionKey`、`reply` 和 `metadata`

这样 CLI 不再只是打印占位信息，而是已经具备本地重跑主链路的能力。

### 2. 补 direct session 场景下的 provider 请求格式断言

更新了：

- [HttpMessageFlowTest](../op-claw-app/src/test/java/ai/openclaw/opclaw/app/HttpMessageFlowTest.java)

在原有“同一 sender 连续两轮对话”的测试上，新增了对 `MockWebServer` 收到请求的断言，验证：

- `Authorization` 请求头是否正确
- `model` 字段是否正确
- 第一轮是否只带当前 user message
- 第二轮是否带上前一轮 user / assistant 历史，再附加当前 user message

这让“provider 请求格式正确”不再只是推测，而是有了自动化验证。

### 3. 补 group session scope 验证

同样更新了：

- [HttpMessageFlowTest](../op-claw-app/src/test/java/ai/openclaw/opclaw/app/HttpMessageFlowTest.java)

新增了 group 场景测试，验证：

- 同一个 `room` 的消息会落到同一条 group session
- 不同 `room` 会生成不同的 group session

这一步把原先只验证 direct sender 的测试补成了同时覆盖 direct 和 group 两种主要 scope。

### 4. 补 transcript 可重载验证

新增了：

- [FileSessionStoreTest](../op-claw-app/src/test/java/ai/openclaw/opclaw/app/storage/FileSessionStoreTest.java)

这个测试做的事情很直接：

- 用第一个 `FileSessionStore` 实例写入 transcript
- 再创建第二个全新的 `FileSessionStore` 实例
- 从同一个存储根目录重新加载 transcript
- 断言历史消息仍然完整存在

这验证了文件型 transcript 存储至少在“进程重建 / store 重建”这一层面是可恢复的。

## 这一阶段的重要设计决策

### 决策 1：CLI 通过 Spring 上下文复用现有 runtime，而不是单独再写一套装配逻辑

如果为 CLI 单独手写一套 runtime 初始化逻辑，会很快出现两套 wiring：

- HTTP 走一套
- CLI 走一套

这会让系统边界变得不可靠。

所以这里选择让 CLI 直接启动一个 `WebApplicationType.NONE` 的 Spring 上下文，复用已有 bean 装配。

### 决策 2：先补最关键的验证，不急着做更大范围增强

这一阶段故意没有一起做健康检查、配置校验、错误处理改造，因为这些工作虽然重要，但它们不应该抢在“MVP 是否已经被验证”之前。

## 这一步的结果

经过这一阶段，`op-claw` 的第一阶段验证闭环明显更完整了：

- direct session 复用已验证
- sender 隔离已验证
- group session scope 已验证
- provider 请求格式已验证
- transcript 重载恢复已验证
- CLI 已能调用真实 runtime

这意味着第 4 步时“可以跑”的 MVP，现在已经更接近“可以被证明成立”的 MVP。

## 实际验证命令

这一阶段真正跑过的命令是：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
mvn -q test
```

测试通过，说明这批新增验证和 CLI 接线没有破坏当前系统。

## 到这一步时，还剩下什么

虽然验证闭环已经明显补强，但“强化当前 MVP”还有几项事情没有做：

- 配置校验增强
- 健康检查
- 错误响应改进
- transcript 文件结构整理

这些更偏工程增强，而不是第一阶段是否成立的最小证明。

## 下一步

下一步建议进入“轻量工程增强”阶段，优先顺序是：

1. 配置校验
2. 健康检查
3. 错误响应改进

等这几个点稳定后，再决定是否整理 transcript 文件结构，或者开始接入第一个真实 channel。