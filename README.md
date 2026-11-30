# 智选商城 · Agent 智能客服系统

JavaEE 期末大作业（选题 15A：Agent 智能客服 Web 系统）。

> 仓库地址：<https://github.com/bleayer11/agent-kefu>
>
> 部署照第三节一步步做即可，约 10 分钟；只看效果的话，第六节有演示脚本。
>
> **独立部署手册**：[DEPLOY.md](DEPLOY.md)（可从零复现；含环境前提、构建命令、数据库初始化、启动命令、验证清单与 12 条常见故障分支）。
>
> ## 配对部署验证
>
> 【待补：请在此记录「本项目已由搭档沈新林在 <环境> 中独立部署成功」，并附搭档仓库中的部署记录 / issue 链接或截图；未验证前请保留本占位。】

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
| JDK | 8 及以上 | `pom.xml` 里 `<maven.compiler.release>8</maven.compiler.release>`，编出来是 Java 8 字节码；本项目在 JDK 25 上构建并运行验证过 |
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
