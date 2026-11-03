# 智选商城 · Agent 智能客服系统

JavaEE 期末大作业（选题 15A：Agent 智能客服 Web 系统）。整套系统是**纯 Servlet + JSP + JDBC**，没有 Spring、没有 Spring Boot、没有 MyBatis，用最原始的方式把"会话 / 知识库 / Agent / 转人工 / 记录"这五件事写完。

> 仓库地址：<https://github.com/bleayer11/agent-kefu>
>
> 部署照第三节一步步做即可，约 10 分钟；只看效果的话，第六节有演示脚本。

---

## 一、题目要求 → 实现位置

| 题目要求 | 本项目实现 | 代码位置 |
| --- | --- | --- |
| 多轮会话 | `chat_session` + `chat_message` 两张表，界面发消息、刷历史 | `ChatDao`、`ChatService` |
| Agent 对话 | 一次提问依次走：记忆 → 工具 → 检索 → 生成 | `agent/AgentService` |
| 知识库 | 后台上传文档，自动切片入 `kb_chunk` | `KbService`、`KbDao` |
| 工具调用 | 订单/会员/发票/退款四类查询，调用写日志 | `agent/ToolRegistry`、`tool_call_log` |
| 转人工 | 用户点「转人工」建工单，客服接单后接管会话 | `HandoffService`、`HandoffDao` |
| 记录与统计 | 会话数、消息数、转人工率、工具调用次数看板 | `ChatDao.stats()`、`/dashboard` |
| 权限 | USER / AGENT / ADMIN 三种角色 | `AuthFilter` + 各 Servlet 内门禁 |

---

## 二、技术栈

| 层 | 技术 | 说明 |
| --- | --- | --- |
| 容器 | Tomcat 9（javax.servlet 4.0） | **注意：不能用 Tomcat 10+**，那边包名换成 `jakarta.servlet`，本项目会直接 404 |
| 视图 | JSP + JSTL + 原生 CSS | JSP 只做展示，业务逻辑一律不进 JSP 脚本片段 |
| 控制 | Servlet 3.0 注解 | `@WebServlet` / `@WebFilter` / `@WebListener`；`web.xml` 只留了一段 JSP 编码配置 |
| 数据 | JDBC + PreparedStatement 手写 DAO | 事务自己 `setAutoCommit(false)`，没有 ORM |
| 连接池 | Druid | 在 `AppInitListener` 里手工初始化 |
| JSON | Jackson | 前后端交互统一 `{code,msg,data}` |
| 密码 | PBKDF2-HMAC-SHA256 | 60000 次迭代 + 16 字节随机盐，存 `pbkdf2$次数$盐$哈希` |
| 流式输出 | Servlet 异步 + SSE | `AsyncContext` + `text/event-stream`，模拟大模型逐字吐字 |

---

## 三、部署教程（从零到能跑）

> 全流程约 10 分钟。**只有一处必须改**：`db.properties` 里的数据库密码。其余复制粘贴即可。

### 3.1 环境要求

| 组件 | 版本要求 | 说明 |
| --- | --- | --- |
| JDK | 8 及以上（8 / 11 / 17 / 21 / 25 都测过） | `pom.xml` 里 `<maven.compiler.release>8</maven.compiler.release>`，高版本 JDK 也能编 |
| Maven | 3.6+ | 只用来打包，不需要装到系统路径，能跑 `mvn` 就行 |
| MySQL | 8.0（5.7 亦可） | 库表由程序自动创建，只要账号有建库权限 |
| Tomcat | **9.0.x** | ⚠️ 必须 9。Tomcat 10 / 11 把包名换成了 `jakarta.servlet`，本项目会直接 404 |

怎么确认 Tomcat 版本：`%TOMCAT_HOME%\RELEASE-NOTES` 文件第一行，或启动日志里的 `Server version: Apache Tomcat/9.0.xx`。

### 3.2 第一步：拿到代码

```bash
git clone https://github.com/bleayer11/agent-kefu.git
cd agent-kefu
```

习惯用 IDEA 的话：`File → Open` 选这个目录，IDEA 会自动识别成 Maven 项目并下载依赖。

### 3.3 第二步：确认 MySQL 能连上

先确认服务在跑（Windows 用管理员 PowerShell 执行）：

```powershell
Get-Service MySQL80          # 状态应为 Running
Start-Service MySQL80        # 没启动就启动它
```

能登录即可，**不需要手工建库**：

```bash
mysql -uroot -p -e "select version();"
```

> 如果你用的账号不是 `root`，或者密码不是 `123456`，下一步改配置就行；该账号需要 `CREATE` 权限（因为要自动建库）。

### 3.4 第三步：改数据库配置（唯一必改项）

打开 `src/main/resources/db.properties`：

```properties
db.url=jdbc:mysql://localhost:3306/agent_kefu?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
db.username=root
db.password=你的密码        # ← 改这里
db.autoInit=true           # 首次启动自动建库/建表/灌演示数据
db.poolSize=10

llm.enabled=false          # 默认走本地模拟客服，断网也能演示
```

| 配置项 | 作用 |
| --- | --- |
| `db.url` | 连接串。库名 `agent_kefu` 不用提前建，程序会 `CREATE DATABASE IF NOT EXISTS` |
| `db.username` / `db.password` | 你的 MySQL 账号密码 |
| `db.autoInit` | `true` 时自动建库建表并写入演示账号与 4 篇知识库；表已存在不会重复写 |
| `db.poolSize` | Druid 连接池上限 |
| `llm.enabled` | `false` 走 `MockBrain`（本地模拟，不花钱、不怕断网）；`true` 走真大模型 |
| `llm.baseUrl` / `llm.apiKey` / `llm.model` | 仅在 `llm.enabled=true` 时需要，OpenAI 兼容协议，可指向 DeepSeek / 通义等 |

改完**不要**把 `db.autoInit` 设成 `false`，否则第一次启动不会建表。

### 3.5 第四步：打包出 war

```bash
mvn -B -DskipTests clean package
```

产物：`target/agent-kefu.war`（约 10 MB，里面已经含了 druid、jackson、mysql 驱动、jstl，**不需要**再把 jar 拷进 Tomcat 的 lib）。

> **没有外网怎么办**（机房/实验室常见）：把本地 Maven 仓库复制一份再删掉 `_remote.repositories`，用离线模式构建：
> ```bash
> cp -r ~/.m2/repository D:/m2repo
> find D:/m2repo -name "_remote.repositories" -delete
> mvn -B -o -DskipTests -Dmaven.repo.local=D:/m2repo package
> ```

### 3.6 第五步：部署到 Tomcat 9

把 war 放进 webapps，**文件名就是访问路径**：

```bash
copy target\agent-kefu.war %TOMCAT_HOME%\webapps\
%TOMCAT_HOME%\bin\startup.bat
```

部署后 Tomcat 会自动解压成 `webapps\agent-kefu\`。想部署到根路径（`http://localhost:8080/` 直接访问），把 war 改名成 `ROOT.war` 再放进去即可。

**在 IDEA 里跑**：`Run → Edit Configurations → + → Tomcat Server → Local`，Deployment 页签加 `artifact: agent-kefu:war exploded`，Application context 填 `/agent-kefu`，然后启动。

### 3.7 第六步：访问

```
http://localhost:8080/agent-kefu/
```

会自动跳到登录页。演示账号见 3.9，密码统一 `123456`。

> 端口不是 8080 的话，看 `%TOMCAT_HOME%\conf\server.xml` 里 `<Connector port="...">` 的值。

### 3.8 首次启动发生了什么

1. `AppInitListener` 收到 `contextInitialized`，调用 `Db.init()`；
2. 读 `db.properties` → `CREATE DATABASE IF NOT EXISTS agent_kefu`；
3. 建 Druid 连接池；
4. 执行 `db/schema.sql`（7 张表，`CREATE TABLE IF NOT EXISTS`，可重复执行）；
5. `seedUsers()` 写入 `admin` / `kefu` / `user` 三个账号（PBKDF2 加盐哈希，不是明文）；
6. `seedKnowledge()` 写入 4 篇演示知识库并切片；
7. `RagRetriever.refresh()` 把切片加载进内存索引。

所以**第一次启动会慢一两秒**，之后就快了。

### 3.9 演示账号（密码都是 `123456`）

| 账号 | 角色 | 能干什么 |
| --- | --- | --- |
| `user` | 普通用户 | 提问、看历史、转人工 |
| `kefu` | 人工客服 | 工单列表、接单、回复、关单 |
| `admin` | 管理员 | 以上全部 + 知识库维护 + 数据看板 |

### 3.10 演示脚本（答辩直接照着点）
1. `user` 登录 → 问「我的订单到哪了」→ 看到工具调用结果（顺丰单号）。
2. 问「新疆那边一般几天能送到」→ 看到引用知识库《物流时效说明》。
3. 点「转人工」→ 会话状态变「等待客服」。
4. `kefu` 登录 → 工单页接单 → 回复一句 → `user` 刷新看到人工消息。
5. `admin` 登录 → 知识库上传一份 txt → 回 `user` 提问新内容 → 能检索到。
6. `admin` 看看板 → 会话数、转人工率、工具调用次数都是真实数据。

### 3.11 部署成功的验证清单

按顺序点一遍，全过就说明环境没问题：

| # | 检查点 | 期望结果 |
| --- | --- | --- |
| 1 | 访问 `/agent-kefu/` | 自动跳登录页，页面无乱码 |
| 2 | 错误密码登录 | 提示「用户名或密码错误」，不报 500 |
| 3 | `user` 登录 | 进入对话页，出现欢迎语 |
| 4 | 发「我的订单到哪了」 | 逐字吐出订单信息（顺丰单号 SF1234567890） |
| 5 | 发「新疆那边一般几天能送到」 | 回复里引用知识库《物流时效说明》 |
| 6 | 点「转人工」 | 会话状态变「等待客服」 |
| 7 | `kefu` 登录 → 工单 → 接单并回复 | `user` 刷新能看到人工消息 |
| 8 | `admin` 登录 → 知识库上传 txt | 上传后立即能检索到新内容 |
| 9 | `admin` → 数据看板 | 会话数、消息数、转人工率都有数字 |
| 10 | 用 `user` 访问 `/kb`、`/handoff`、`/dashboard` | 被拦回对话页（权限生效） |

### 3.12 常见问题排查

| 现象 | 原因 | 解决 |
| --- | --- | --- |
| 访问 404，日志有 `NoClassDefFoundError: javax/servlet/...` | 用了 Tomcat 10 / 11 | 换 Tomcat 9；或者把 `pom.xml` 里的 `javax.servlet` 依赖换成 `jakarta.servlet` 并改 import（本项目不这么做） |
| 404 且 webapps 下没有 `agent-kefu` 目录 | war 没放对位置 / Tomcat 没启动 | 确认 `webapps\agent-kefu.war` 存在，看 `logs\catalina.*.log` |
| 500：`Communications link failure` | MySQL 没启动 / 端口不对 | `Get-Service MySQL80` 看状态；确认 `db.url` 的 host:port |
| 500：`Access denied for user` | 账号密码错 | 改 `db.properties` 的 `db.username` / `db.password` |
| 500：`Unknown database 'agent_kefu'` | `db.autoInit` 被改成 `false` | 改回 `true`，或手工 `CREATE DATABASE agent_kefu DEFAULT CHARSET utf8mb4` |
| 500：`Table 'agent_kefu.sys_user' doesn't exist` | 建表脚本中途失败 | 看日志里的 SQL 报错；删库重建（见 3.13） |
| 页面能开但一提问就报错 | 连接池初始化失败，看 `logs\catalina.out` | 通常是数据库配置问题，同上 |
| **只有导航栏中文乱码，正文正常** | `header.jsp` / `footer.jsp` 被静态包含，片段没声明编码 | 已修复：片段首行有 `<%@ page pageEncoding="UTF-8" %>`，别删 |
| 输入框中文变问号 | 请求编码没生效 | 确认 `EncodingFilter` 映射在 `/*` 且 `@WebFilter` 的 `asyncSupported=true` |
| 回复一下子全出来，不是逐字 | 浏览器不支持 SSE 或被代理缓冲 | 换 Chrome / Edge；反向代理需关掉 `proxy_buffering` |
| 重复提交导致插入两条数据 | 直接 forward 没重定向 | 本项目 POST 一律 `sendRedirect`，若自己加功能注意这个 |
| 端口 8080 被占用 | 已有别的服务 | 改 `conf/server.xml` 的 `Connector port`，或用 `shutdown.bat` 停旧实例 |

### 3.13 停止服务与重置数据

```bash
%TOMCAT_HOME%\bin\shutdown.bat      # 停 Tomcat
```

想从干净数据重来（清掉所有会话、工单、日志，重新灌演示数据）：

```sql
DROP DATABASE agent_kefu;
```

下次启动 Tomcat 会自动重建并重新灌种子数据。

---

## 四、目录结构

```
agent-kefu/
├── pom.xml
└── src/main/
    ├── java/com/example/agentcs/
    │   ├── agent/          ← Agent 核心（不依赖任何框架，纯 Java）
    │   │   ├── AgentService.java     编排：记忆 → 工具 → 检索 → 生成
    │   │   ├── RagRetriever.java     内存检索（二元组 + 归一化打分）
    │   │   ├── ToolRegistry.java     工具注册与关键词路由
    │   │   ├── PromptBuilder.java    拼提示词（系统角色 + 知识 + 历史）
    │   │   ├── LlmClient.java        真大模型客户端（可关）
    │   │   └── MockBrain.java        本地模拟大脑（默认走这个）
    │   ├── dao/            ← JDBC 手写 DAO
    │   ├── entity/         ← 实体（JavaBean）
    │   ├── filter/         ← EncodingFilter、AuthFilter
    │   ├── listener/       ← AppInitListener（连接池 + 建表）
    │   ├── service/        ← 业务层
    │   ├── servlet/        ← 页面 Servlet + JSON 接口 Servlet
    │   └── util/           ← Db、Json、Web、PasswordUtil
    ├── resources/
    │   ├── db.properties
    │   └── db/schema.sql
    └── webapp/
        ├── WEB-INF/views/  ← JSP（login/chat/sessions/kb/handoff/dashboard）
        ├── WEB-INF/web.xml ← 只有 jsp-config（统一 JSP 编码）
        └── static/         ← app.css、chat.js
```

---

## 五、一次提问到底发生了什么（答辩主线）

```
浏览器回车
  └─ POST /api/chat/send  {message:"我的订单到哪了"}
       ├─ EncodingFilter   统一 UTF-8（必须在取参数之前）
       ├─ AuthFilter       没登录直接 401 JSON
       ├─ ChatApiServlet   取 sessionId、存用户消息 → 返回 messageId
       └─ 浏览器开 EventSource: GET /api/stream?messageId=xx
            └─ ChatStreamServlet（asyncSupported = true）
                 ├─ startAsync() 把请求挂起，主线程不占 Tomcat 工作线程
                 ├─ AgentService.reply(sessionId, question)
                 │    ├─ ① 记忆：chatDao.recentMessages(sessionId, 8) 取最近 8 条
                 │    ├─ ② 工具：toolRegistry.tryInvoke() 命中关键词 → 模拟查单 → 写 tool_call_log
                 │    ├─ ③ 检索：ragRetriever.retrieve(question, 3) 从内存切片里打分取 Top3
                 │    ├─ ④ 生成：MockBrain.compose()（或 LlmClient 调真模型）
                 │    └─ ⑤ 落库：assistant 消息 source=mock/llm
                 └─ 边生成边 flush：data: 一段文字\n\n
                     结束发 event: done
```

为什么要用异步 + SSE：普通 Servlet 一个请求占一个线程，大模型吐 10 秒就把线程池占满；`AsyncContext` 让请求挂起后释放线程，这是"流式输出"在原生 JavaEE 里的标准写法。

---

## 六、Agent 部分怎么讲（重点，别只说是"调 API"）

### 1. 检索（RAG 的最小可用版）
`RagRetriever` 启动时把 `kb_chunk` 全量读进内存，检索时：
- 把问题和切片都去掉标点、切**二元组**（"退货"→"退货"、"七天无理由"→"七天","天无","无理","理由"…）；
- 问题里每个二元组在切片中出现就 +1，整句被包含再 +3；
- 用 `score / sqrt(切片长度+1)` 归一化，防止长切片靠字数占便宜；
- 降序取 Top3。

这比"关键词 equals"鲁棒，比 embedding 好实现，答辩时能说清"为什么这样打分"。

### 2. 工具调用（function calling 的土办法）
`ToolRegistry` 里一张表：工具名 → 关键词数组 → 执行函数。命中就走工具，结果优先于知识库，并写 `tool_call_log`（工具名、参数 JSON、耗时）。日志表就是"可观测性"的雏形——出问题能回放是哪次调用答错的。

换成真模型的 function calling，只需要把这张表序列化成 JSON 塞进 tools 参数，骨架不变。

### 3. 记忆
短期记忆 = 最近 8 条消息（`recentMessages` 用子查询取最近 N 条再升序，避免全表排序）；会话级记忆 = 一条 `chat_session`。

### 4. 兜底与转人工
检索为空 + 工具未命中 → 兜底话术并引导点「转人工」。这条路径是**产品必备**，模型不知道就要认怂，不能瞎编。

### 5. 真模型开关
`db.properties` 里 `llm.enabled=false` 时走 `MockBrain`（完全离线、答辩不怕没网），改成 `true` 并填 `llm.apiKey` 就走 `LlmClient`（OpenAI 兼容协议，BaseURL 可指向 DeepSeek/通义等）。**同一套编排，只换"大脑"**，这就是分层的好处。

---

## 七、JavaEE 知识点清单（对着讲）

| 知识点 | 在哪里体现 |
| --- | --- |
| Servlet 生命周期 | 各 `HttpServlet` 的 `init/doGet/doPost/destroy` |
| 注解式配置 | `@WebServlet`、`@WebFilter`、`@WebListener`、`@MultipartConfig`，Servlet/Filter/Listener 全不用 web.xml |
| JSP 配置 | `WEB-INF/web.xml` 里只有 `jsp-config`：统一源文件编码 + 去指令空行 |
| Filter 链 | `EncodingFilter`（设编码、必须先于取参数）+ `AuthFilter`（登录与权限） |
| Listener | `AppInitListener` 在 `contextInitialized` 里建连接池、建表、灌数据 |
| Session 管理 | 登录后 `changeSessionId()` 防会话固定攻击，`invalidate()` 退出 |
| 请求转发 vs 重定向 | 页面用 `forward`（URL 不变），提交后 `sendRedirect`（防表单重复提交） |
| 文件上传 | `@MultipartConfig` + `req.getPart("file")`，限制 10MB |
| 异步 Servlet / SSE | `asyncSupported=true` + `AsyncContext`，`text/event-stream` 逐段 flush |
| JDBC 事务 | 知识库上传：插文档 + 插切片 + 回填 `chunk_count` 在同一事务里 |
| 连接池 | Druid 在 Listener 初始化，`close()` 在 `contextDestroyed` 释放 |
| SQL 注入防护 | 全部 `PreparedStatement`，没有字符串拼 SQL |
| 密码安全 | PBKDF2 加盐哈希 + 定长比较（`MessageDigest.isEqual`） |
| JSTL | `<c:forEach>`、`<c:if>`、`<c:out>`，页面零 Java 代码 |
| 分层 | Servlet（接入）→ Service（业务）→ DAO（数据）→ Entity（模型） |

---

## 八、数据表

| 表 | 作用 |
| --- | --- |
| `sys_user` | 账号、角色（USER/AGENT/ADMIN）、PBKDF2 密码 |
| `kb_document` | 知识库文档（标题、分类、正文、切片数） |
| `kb_chunk` | 文档切片，检索的最小单位 |
| `chat_session` | 会话（状态 AI / WAIT_HUMAN / HUMAN / CLOSED） |
| `chat_message` | 消息（role: user/assistant/agent；source: mock/llm/human） |
| `handoff_ticket` | 转人工工单（WAIT/DOING/DONE，记录接单人、接单/关单时间） |
| `tool_call_log` | 工具调用日志（工具名、参数、结果、耗时） |

`chat_message.source` 这个字段容易被忽略但很重要：一眼能看出这条回复是本地模拟、真模型还是人工，做效果对比时离不开它。

---

## 九、可能的提问与回答

**Q：为什么不用 Spring Boot？**
A：课程要求是 JavaEE。Servlet 规范里连接池、事务、权限、异步都得自己管，正好把"框架帮你做的事"摊开看一遍。项目里每个 Spring 概念都能指出对应物：`AppInitListener` ≈ 自动配置，`AuthFilter` ≈ Spring Security，手写 DAO ≈ MyBatis。

**Q：Agent 是不是就调了个大模型接口？**
A：不是。编排层 `AgentService` 才是主体：记忆、工具路由、检索、兜底、落库、转人工全在这里，模型只是"生成"这一步的可替换零件。关掉 `llm.enabled` 系统照样能答，这说明编排没绑死在模型上。

**Q：检索为什么不用向量库？**
A：作业环境要能离线跑、能讲清楚原理。二元组 + 长度归一化在小知识库上召回够用，且每一步打分都能解释。要升级，把 `RagRetriever.retrieve()` 换成向量相似度即可，接口不变。

**Q：并发怎么办？**
A：连接池限流，慢请求走 `AsyncContext` 不占线程，SSE 结束必须 `asyncContext.complete()`，否则连接泄漏。

**Q：数据看板的转人工率怎么算？**
A：`tickets / sessions`，四舍五入到一位小数。分子是工单数，分母是会话数，所以一个会话多次转人工会 >100%，这是业务口径问题，答辩时可以主动说明"更严谨应该按去重会话算"。

---

## 十、还能加分的扩展（有余力再做）

- 知识库上传支持 PDF/Word（加 `pdfbox` / `poi` 解析）
- 会话导出 Excel（`XSSFWorkbook`）
- 敏感词过滤 Filter
- 定时任务统计日报（`ScheduledExecutorService` 起在 Listener 里）
- 把 `ToolRegistry` 换成真模型的 function calling
- 检索升级为向量：`kb_chunk` 加一列存向量（或用外部向量库）

---

## 十一、踩过的坑（写进报告很加分）

1. **Tomcat 10+ 报 404 / ClassNotFound**：包名从 `javax.servlet` 变成 `jakarta.servlet`，本项目必须用 Tomcat 9。
2. **中文乱码**：`EncodingFilter` 必须在任何 `getParameter` 之前执行；响应侧 `setContentType("text/html;charset=UTF-8")`。
3. **SSE 卡住不返回**：忘了 `asyncSupported = true`（Servlet 和 Filter 都要加），或没调 `asyncContext.complete()`。
4. **建表脚本执行了但表不存在**：脚本里注释行和 `CREATE TABLE` 粘在一起被当成注释整段跳过，必须先剥注释再按分号切（`Db.runSqlScript` 里有注释说明）。
5. **表单重复提交**：POST 处理完一律 `sendRedirect`，不要直接 `forward` 到结果页。
6. **连接泄漏**：`Connection`、`PreparedStatement`、`ResultSet` 全部 try-with-resources。
7. **只有导航栏中文乱码、正文正常**（本项目真踩过）：`header.jsp` / `footer.jsp` 是被 `<%@ include %>` 静态包含的**片段**，Tomcat 对片段单独判定编码，没有自己的 `pageEncoding` 就按 ISO-8859-1 读，于是「智选商城」变成「æ™ºé€‰å•†åŸŽ」。修法：片段首行自己也写 `<%@ page pageEncoding="UTF-8" %>`（值相同，Jasper 允许重复声明）。`web.xml` 里的 `jsp-property-group` 是按主页面 URL 匹配的，管不到被包含的片段，别指望它。