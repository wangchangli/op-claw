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

第一版项目骨架已建立，但当前环境中的 Java 版本仍低于目标版本，正式编译和运行需要先切换到 Java 21。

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
- transcript 会被写入本地文件
