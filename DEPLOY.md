# DEPLOY.md —— 智选商城 · Agent 智能客服系统 部署手册

## 1. 环境前提
- JDK 8 及以上（本项目 pom 以 maven.compiler.release=8 产出 Java 8 字节码；已在 JDK 11 与 JDK 25 上验证）
- Maven 3.6+（仅用于打包）
- MySQL 8.0（5.7 亦可），账号需有 CREATE 权限（程序自动建库）
- Tomcat 9.0.x  ⚠️ 必须 9，不能用 10/11：Tomcat 10+ 包名换成 jakarta.servlet，本项目会直接 404

## 2. 拿到代码
git clone https://github.com/bleayer11/agent-kefu.git
cd agent-kefu

## 3. 配置数据库（唯一必改项）
编辑 src/main/resources/db.properties：
  db.url=jdbc:mysql://localhost:3306/agent_kefu?useUnicode=true&characterEncoding=utf8
         &serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
  db.username=root
  db.password=你的MySQL密码
  db.autoInit=true      # 首次启动自动建库/建表/灌演示数据，务必保持 true
  db.poolSize=10
  llm.enabled=false     # 默认走本地 MockBrain，断网也能演示；配 Key 才走真大模型
说明：库名 agent_kefu 不用提前建，Db.init() 会 CREATE DATABASE IF NOT EXISTS。
      llm.enabled=true 时才需要 llm.baseUrl / llm.apiKey / llm.model（OpenAI 兼容协议）。

## 4. 构建
mvn -B -DskipTests clean package
产物：target/agent-kefu.war（约 10 MB，已含 druid/jackson/mysql 驱动/jstl，无需往 Tomcat lib 拷 jar）
无外网时可用离线仓库：mvn -B -o -DskipTests -Dmaven.repo.local=D:/m2repo package

## 5. 部署与启动
copy target\agent-kefu.war %TOMCAT_HOME%\webapps\
%TOMCAT_HOME%\bin\startup.bat           # Linux: $TOMCAT_HOME/bin/startup.sh
Tomcat 自动解压为 webapps\agent-kefu\。想用根路径访问就把 war 改名 ROOT.war。
IDEA 部署：Run → Tomcat Server → Local，Deployment 加 agent-kefu:war exploded，context 填 /agent-kefu。

## 6. 首次启动自动发生的事
AppInitListener.contextInitialized() → Db.init()：
  CREATE DATABASE IF NOT EXISTS agent_kefu（utf8mb4）
  → 建 Druid 连接池 → 执行 db/schema.sql（7 张表，CREATE TABLE IF NOT EXISTS，可重复执行）
  → seedUsers() 写 admin/kefu/user（PBKDF2 加盐哈希，密码都是 123456）
  → seedKnowledge() 写 4 篇演示知识库并切片 → RagRetriever.refresh() 加载内存索引
首次启动会慢 1~2 秒。

## 7. 验证访问
http://localhost:8080/agent-kefu/       # 自动跳登录页
演示账号（密码统一 123456）：
  admin 系统管理员：全部功能 + 知识库维护 + 数据看板
  kefu  客服小李：工单列表、接单、回复、关单
  user  张三：提问、看历史、转人工
验证清单：① 登录页无乱码 ② 错误密码提示「用户名或密码错误」不报 500
  ③ user 登录出现欢迎语 ④ 问「我的订单到哪了」逐字吐出顺丰单号 SF1234567890
  ⑤ 问「新疆那边一般几天能送到」引用《物流时效说明》 ⑥ 点转人工状态变「等待客服」
  ⑦ kefu 接单回复后 user 刷新可见 ⑧ admin 上传 txt 后立即能检索到
  ⑨ admin 看板有数字 ⑩ user 访问 /kb、/handoff、/dashboard 被拦回 /chat

## 8. 常见问题（故障分支）
- 404 且 NoClassDefFoundError: javax/servlet/... → 用了 Tomcat 10/11，换回 Tomcat 9
- 404 且 webapps 下无 agent-kefu 目录 → war 没放对位置 / Tomcat 没启动，看 logs/catalina.*.log
- 500 Communications link failure → MySQL 没启动 / 端口不对，确认 db.url 的 host:port
- 500 Access denied for user → 账号密码错，改 db.properties
- 500 Unknown database 'agent_kefu' → db.autoInit 被改成 false，改回 true
- 500 Table 'agent_kefu.sys_user' doesn't exist → 建表脚本中途失败，看日志里的 SQL 报错，删库重建
- 导航栏中文乱码、正文正常 → header.jsp/footer.jsp 静态包含，片段首行必须有 <%@ page pageEncoding="UTF-8" %>
- 输入框中文变问号 → EncodingFilter 必须映射 /* 且 asyncSupported=true
- 回复一下子全出来不是逐字 → 浏览器不支持 SSE 或被代理缓冲，换 Chrome/Edge，反向代理关 proxy_buffering
- 重复提交插入两条 → POST 一律 sendRedirect，不要 forward
- 端口 8080 被占用 → 改 conf/server.xml 的 Connector port，或停掉旧实例（本机实测 8080 被占用，改用独立 CATALINA_BASE + 8081）
- 重置数据：DROP DATABASE agent_kefu; 下次启动自动重建并重新灌种子数据

## 9. 停止
%TOMCAT_HOME%\bin\shutdown.bat
