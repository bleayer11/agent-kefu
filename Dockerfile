# 课程实验七部署工件：Tomcat 9 官方镜像（javax.servlet，不能用 Tomcat 10+）
# 注意：本工件未在本次本机环境验证（WSL 被安全策略禁用 / Docker Desktop 无法安装）。
#       最终部署方式为 Tomcat9 手动 WAR 部署，详见 DEPLOY.md。
# 构建前需先执行 mvn -B -DskipTests clean package 产出 target/agent-kefu/
FROM tomcat:9-jdk11-temurin
LABEL maintainer="bleayer11" description="智选商城 Agent 智能客服系统 / JavaEE8 + javax.servlet"

# 直接放入已解压的 webapp，避免 WAR 解压时序导致配置覆盖失效
COPY target/agent-kefu/ /usr/local/tomcat/webapps/agent-kefu/
COPY docker/db.properties /usr/local/tomcat/webapps/agent-kefu/WEB-INF/classes/db.properties

EXPOSE 8080
CMD ["catalina.sh", "run"]
