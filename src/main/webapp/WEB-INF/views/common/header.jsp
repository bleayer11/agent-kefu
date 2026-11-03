<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>${empty pageTitle ? '智能客服' : pageTitle} · 智选商城</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css">
</head>
<body>
<header class="topbar">
    <div class="brand">智选商城<span>智能客服</span></div>
    <nav class="menu">
        <a href="${pageContext.request.contextPath}/chat">在线咨询</a>
        <a href="${pageContext.request.contextPath}/sessions">会话记录</a>
        <c:if test="${sessionScope.loginUser.role == 'ADMIN'}">
            <a href="${pageContext.request.contextPath}/kb">知识库</a>
        </c:if>
        <c:if test="${sessionScope.loginUser.role != 'USER'}">
            <a href="${pageContext.request.contextPath}/handoff">转人工工作台</a>
            <a href="${pageContext.request.contextPath}/dashboard">数据看板</a>
        </c:if>
    </nav>
    <div class="user">
        <span class="avatar-sm">${sessionScope.loginUser.realName}</span>
        <span class="role-tag">${sessionScope.loginUser.roleText}</span>
        <a class="logout" href="${pageContext.request.contextPath}/logout">退出</a>
    </div>
</header>
<main class="page">