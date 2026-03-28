# 第 6 步：配置校验、健康检查与统一错误响应

这份文档记录 `op-claw` 的第 6 个阶段性动作：在核心链路和关键验证已经站住之后，补上最基本的工程可用性能力，让当前 MVP 更像一个真正可维护、可观察的内核。

## 这一步的目标

这一阶段聚焦三个点：

1. 配置校验真正落地
2. 健康检查接口可用
3. HTTP 错误输出统一结构化

这一步不是继续扩展业务能力，而是提升当前系统的可操作性和调试体验。

## 为什么现在做这一步

在第 5 步补齐验证闭环之后，当前 MVP 已经能证明“主链路成立”。

接下来最值得优先做的，不是马上接新 channel，而是先补上三种基础工程能力：

- 配置出错时要尽早报错
- 系统运行状态要能快速探测
- 失败响应要让人看得懂

这三件事做好后，后面无论是继续增强当前 MVP，还是接入第一个真实 channel，都会明显更稳。

## 这一步实际做了什么

### 1. 增加显式配置校验

更新了：

- [OpClawProperties](../op-claw-app/src/main/java/ai/openclaw/opclaw/app/config/OpClawProperties.java)
- [CoreRuntimeConfiguration](../op-claw-app/src/main/java/ai/openclaw/opclaw/app/config/CoreRuntimeConfiguration.java)
- [OpenAiProviderProperties](../op-claw-adapter-openai/src/main/java/ai/openclaw/opclaw/adapter/openai/OpenAiProviderProperties.java)
- [OpenAiProviderConfiguration](../op-claw-adapter-openai/src/main/java/ai/openclaw/opclaw/adapter/openai/OpenAiProviderConfiguration.java)

这里没有只停留在注解层，而是增加了显式 `validate()` 方法，并在关键 bean 创建前调用。这样做的原因是：

- 校验行为更直接
- 失败路径更稳定
- CLI 和应用启动都能复用同一套规则

当前已经覆盖的关键校验包括：

- `opclaw.gateway.port` 必须大于 0
- `opclaw.agents.default-agent-id` 不能为空
- `opclaw.storage.root-dir` 不能为空
- `opclaw.models.providers.openai.base-url` 不能为空
- `opclaw.models.providers.openai.model` 不能为空
- `opclaw.models.providers.openai.timeout` 不能为空

### 2. 让 `config-validate` 真正做绑定和校验

更新了：

- [ConfigValidateCommand](../op-claw-cli/src/main/java/ai/openclaw/opclaw/cli/ConfigValidateCommand.java)

这次不再通过“尝试启动整个 Spring 应用”来间接验证配置，而是改成：

- 直接读取传入的 YAML 或 properties 文件
- 用 Spring Binder 绑定到配置对象
- 调用共享的 `validate()` 规则

这样命令的职责更单纯，也更容易得到稳定输出。

另外，这一步还补上了一个实际暴露出来的缺口：`application.yml` 里用了 Spring 常见的 `${ENV:default}` 占位符形式，如果 CLI 只做原始字符串绑定，就会在解析端口这类字段时失败。现在 `config-validate` 会先解析这类占位符，再进入绑定和校验流程，因此默认配置文件也可以被直接验证。

### 3. 增加健康检查接口

新增了：

- [HealthController](../op-claw-app/src/main/java/ai/openclaw/opclaw/app/web/HealthController.java)
- [HealthResponse](../op-claw-app/src/main/java/ai/openclaw/opclaw/app/web/HealthResponse.java)

当前暴露：

- `GET /api/health`

这个接口会返回：

- 当前状态 `ok`
- 默认 agent id
- gateway port
- HTTP channel 是否启用
- OpenAI base URL
- OpenAI model
- transcript 存储根目录

它的目标不是替代更完整的可观测系统，而是给当前 MVP 一个足够实用的“我现在活着且配置大致正确”的探针。

### 4. 统一 HTTP 错误响应结构

新增了：

- [ApiErrorResponse](../op-claw-adapter-http/src/main/java/ai/openclaw/opclaw/adapter/http/ApiErrorResponse.java)
- [HttpApiExceptionHandler](../op-claw-adapter-http/src/main/java/ai/openclaw/opclaw/adapter/http/HttpApiExceptionHandler.java)

同时更新了：

- [HttpMessageController](../op-claw-adapter-http/src/main/java/ai/openclaw/opclaw/adapter/http/HttpMessageController.java)

这一步之后，常见错误会统一返回 JSON，而不是散落成默认异常输出。当前已经覆盖：

- 请求体验证失败 -> `validation_error`
- token 错误 -> `unauthorized`
- channel 被禁用 -> `service_unavailable`
- provider 侧状态异常 -> `provider_error`
- 其他未处理异常 -> `internal_error`

这样后续无论是手工调试还是接入真实 channel，都更容易定位失败原因。

## 这一步补了哪些测试

新增了：

- [HttpApiBehaviorTest](../op-claw-app/src/test/java/ai/openclaw/opclaw/app/HttpApiBehaviorTest.java)
- [ConfigurationValidationTest](../op-claw-app/src/test/java/ai/openclaw/opclaw/app/config/ConfigurationValidationTest.java)

这些测试覆盖了：

- `/api/health` 返回结构化健康信息
- 请求体验证失败时返回统一错误结构
- token 错误时返回统一错误结构
- provider 返回异常结果时返回统一错误结构
- 配置校验逻辑能拦住无效 port 和空 model

## 这一阶段的重要设计决策

### 决策 1：配置校验优先复用共享规则，而不是散落在多个入口各写一套

如果把校验逻辑分别写在：

- Spring 启动入口
- CLI 命令
- Controller

很快会出现规则漂移。

所以这里选择：

- 配置对象负责描述和校验自己的约束
- 应用启动和 CLI 命令都复用这套规则

### 决策 2：健康检查先做轻量摘要，不提前引入更重的监控体系

当前阶段的目标是给 MVP 一个够用的探针，而不是一下子把 Actuator、metrics、复杂 readiness/liveness 分层全部引进来。

### 决策 3：错误响应先保证结构统一，再考虑更细的错误分类

第一阶段最重要的是避免默认异常输出直接暴露到调用侧。更细的错误模型可以在后面继续演进。

## 这一步的结果

经过这一阶段，当前 MVP 比第 5 步时更接近一个“可维护的服务内核”：

- 配置错误不再只能靠运行时碰撞发现
- 系统有了明确的健康探针
- HTTP 接口失败时输出统一 JSON
- 配置校验、健康检查、错误处理都有自动化测试兜底

## 实际验证命令

这一阶段真正跑过的重要命令是：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
mvn -q test
```

测试通过，说明这批增强没有破坏现有链路。

## 到这一步时，当前 MVP 已经具备的新增工程能力

1. 配置对象带显式校验逻辑
2. CLI 可对配置文件执行绑定和规则校验
3. 服务可通过 `/api/health` 暴露健康摘要
4. API 错误响应已统一为结构化 JSON

## 下一步

下一步再继续增强，优先方向可以是：

1. transcript 文件结构整理
2. status 命令增强
3. 第一个真实 channel 接入

如果仍然坚持“先把内核打磨扎实”，那就先做 transcript 结构和 status；如果希望更快进入真实使用场景，就开始准备 Telegram channel。