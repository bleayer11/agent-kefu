<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="数据看板"/>
<%@ include file="common/header.jsp" %>

<h2 class="page-title">数据看板</h2>

<div class="stat-grid">
    <div class="stat">
        <div class="k">会话总数</div>
        <div class="v">${stats.sessions}</div>
    </div>
    <div class="stat">
        <div class="k">消息总数</div>
        <div class="v">${stats.messages} <small>用户 ${stats.userMessages}</small></div>
    </div>
    <div class="stat">
        <div class="k">转人工工单</div>
        <div class="v">${stats.tickets} <small>待接 ${stats.waiting}</small></div>
    </div>
    <div class="stat">
        <div class="k">转人工率</div>
        <div class="v">${stats.handoffRate}</div>
    </div>
    <div class="stat">
        <div class="k">知识库文档</div>
        <div class="v">${stats.docs}</div>
    </div>
    <div class="stat">
        <div class="k">知识切片</div>
        <div class="v">${stats.chunks}</div>
    </div>
    <div class="stat">
        <div class="k">工具调用次数</div>
        <div class="v">${stats.tools}</div>
    </div>
    <div class="stat">
        <div class="k">平均每会话消息</div>
        <div class="v">
            <c:choose>
                <c:when test="${stats.sessions > 0}">
                    ${stats.messages / stats.sessions} <small>条</small>
                </c:when>
                <c:otherwise>0</c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<div class="card">
    <h3>最近的工具调用（tool_call_log）</h3>
    <c:choose>
        <c:when test="${empty toolLogs}">
            <p class="muted">还没有工具调用。去聊天页问一句「我的快递到哪了」就会出现。</p>
        </c:when>
        <c:otherwise>
            <table class="grid">
                <tr>
                    <th style="width:60px">ID</th>
                    <th style="width:70px">会话</th>
                    <th style="width:130px">工具</th>
                    <th>参数</th>
                    <th style="width:70px">耗时</th>
                    <th style="width:140px">时间</th>
                </tr>
                <c:forEach var="log" items="${toolLogs}">
                    <tr>
                        <td>${log.id}</td>
                        <td>#${log.sessionId}</td>
                        <td><span class="badge ai">${log.toolName}</span></td>
                        <td class="muted">${log.params}</td>
                        <td>${log.costMs} ms</td>
                        <td class="muted">${log.createTime}</td>
                    </tr>
                </c:forEach>
            </table>
        </c:otherwise>
    </c:choose>
</div>

<div class="card">
    <h3>这些数字怎么算的</h3>
    <ul class="steps" style="padding-left:18px">
        <li><b>转人工率</b>　工单数 ÷ 会话数。会话表只看 chat_session，工单表只看 handoff_ticket，两张表都是纯 SQL 聚合。</li>
        <li><b>工具调用</b>　每次 ToolRegistry 命中都往 tool_call_log 写一条，连参数和耗时一起记，方便回头分析哪类问题最费劲。</li>
        <li><b>知识切片</b>　一篇文档按 120 字左右切开存 kb_chunk，切片数就是 RAG 的检索粒度。</li>
    </ul>
</div>

<%@ include file="common/footer.jsp" %>