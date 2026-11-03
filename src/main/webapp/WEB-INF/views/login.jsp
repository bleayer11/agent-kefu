<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>登录 · 智选商城智能客服</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css">
</head>
<body class="login-body">
<div class="login-card">
    <h1>智选商城智能客服</h1>
    <p class="muted">JavaEE 期末项目 · Servlet + JSP + MySQL</p>

    <c:if test="${not empty error}">
        <div class="notice error">${error}</div>
    </c:if>
    <c:if test="${not empty dbError}">
        <div class="notice error">
            数据库初始化失败：${dbError}<br>
            请检查 MySQL 是否启动、db.properties 里的账号密码是否正确。
        </div>
    </c:if>

    <form method="post" action="${pageContext.request.contextPath}/login">
        <label>用户名</label>
        <input type="text" name="username" value="${username}" placeholder="admin / kefu / user" autocomplete="off">
        <label>密码</label>
        <input type="password" name="password" placeholder="123456">
        <button type="submit" class="btn primary block">登 录</button>
    </form>

    <div class="demo-accounts">
        <p>演示账号（密码都是 123456）</p>
        <ul>
            <li><b>user</b> 张三 —— 普通用户，提问、转人工</li>
            <li><b>kefu</b> 客服小李 —— 人工客服，接单回复</li>
            <li><b>admin</b> 管理员 —— 知识库维护、看板</li>
        </ul>
    </div>
</div>
</body>
</html>