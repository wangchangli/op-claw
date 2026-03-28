# op-claw

`op-claw` 是一个用 Java 重建 OpenClaw 核心架构的学习型项目。

当前目标不是完整复刻 OpenClaw，而是先做一个可理解、可扩展、可验证的 MVP：

- HTTP 测试消息入站
- route 和 session key 解析
- transcript 文件持久化
- OpenAI 兼容 provider 调用
- 文本回复输出

## 文档

- [docs/00-plan.md](docs/00-plan.md)
- [docs/01-openclaw-core-architecture.md](docs/01-openclaw-core-architecture.md)
- [docs/02-java-mvp-implementation-outline.md](docs/02-java-mvp-implementation-outline.md)
- [docs/03-project-skeleton-and-core-runtime.md](docs/03-project-skeleton-and-core-runtime.md)
- [docs/04-build-environment-and-first-e2e.md](docs/04-build-environment-and-first-e2e.md)
- [docs/05-validation-and-cli-runtime.md](docs/05-validation-and-cli-runtime.md)
- [docs/06-config-health-and-errors.md](docs/06-config-health-and-errors.md)

## 当前工程结构

- `op-claw-core`: 领域对象和 SPI 接口
- `op-claw-app`: Spring Boot 应用和运行时编排
- `op-claw-adapter-openai`: OpenAI 兼容 provider
- `op-claw-adapter-http`: HTTP 测试通道
- `op-claw-cli`: 最小命令行入口

## 本地要求

- Java 21
- Maven 3.9+

## 当前状态

第一版项目骨架和主消息链路已经建立，并且已经补上了一批关键验证：

- direct session 复用验证
- 不同 sender 的 session 隔离验证
- group session scope 验证
- provider 请求格式验证
- transcript 持久化后重新加载验证
- CLI `agent-run` 已接入真实 runtime
- `config-validate` 会对配置文件做实际绑定和规则校验
- `/api/health` 可返回当前运行时健康摘要
- HTTP 接口已具备统一错误响应结构

## 本地运行

先切到 Java 21：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
```

编译：

```bash
mvn -q -DskipTests compile
```

启动应用：

```bash
export OPENAI_API_KEY=your-api-key
mvn -pl op-claw-app spring-boot:run
```

发送一条测试消息：

```bash
curl -X POST http://localhost:18789/api/messages \
	-H 'Content-Type: application/json' \
	-d '{
		"channel": "http-test",
		"senderId": "user-001",
		"chatType": "direct",
		"text": "你好，介绍一下你自己"
	}'
```

查看健康状态：

```bash
curl http://localhost:18789/api/health
```

通过 CLI 发起一轮本地调用：

```bash
export OPENAI_API_KEY=your-api-key
mvn -q -pl op-claw-cli -am org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
	-Dexec.mainClass=ai.openclaw.opclaw.cli.OpClawCli \
	-Dexec.args='agent-run --message "你好" --channel cli --sender user-001'
```

校验配置文件：

```bash
mvn -q -DskipTests install
```

然后运行：

```bash
mvn -q -f op-claw-cli/pom.xml org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
	-Dexec.mainClass=ai.openclaw.opclaw.cli.OpClawCli \
	-Dexec.classpathScope=runtime \
	-Dexec.args='config-validate -f op-claw-app/src/main/resources/application.yml'
```

## 测试

运行端到端测试：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
mvn -q test
```

这组测试会启动一个 mock OpenAI 兼容服务，验证：

- HTTP 消息可以得到回复
- 同一 sender 会复用同一 session
- 不同 sender 会生成不同 session
- 不同 group scope 会生成不同 session
- provider 请求体会带上正确的 model、history 和鉴权头
- transcript 会被写入本地文件
- transcript 可以被新的 store 实例重新加载
- 健康检查接口可返回结构化状态
- 验证错误、鉴权错误和 provider 错误会返回统一 JSON 错误结构
