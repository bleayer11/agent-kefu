<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="转人工工作台"/>
<%@ include file="common/header.jsp" %>

<h2 class="page-title">转人工工作台</h2>

<c:if test="${not empty param.ok}">
    <div class="notice ok">${param.ok}</div>
</c:if>
<c:if test="${not empty param.err}">
    <div class="notice error">${param.err}</div>
</c:if>

<div class="card" style="display:flex;gap:8px;align-items:center">
    <span class="muted" style="margin-right:6px">筛选：</span>
    <a class="btn ${empty filter ? 'primary' : 'ghost'}" href="${pageContext.request.contextPath}/handoff">全部</a>
    <a class="btn ${filter == 'WAIT' ? 'primary' : 'ghost'}" href="${pageContext.request.contextPath}/handoff?status=WAIT">待接单</a>
    <a class="btn ${filter == 'DOING' ? 'primary' : 'ghost'}" href="${pageContext.request.contextPath}/handoff?status=DOING">处理中</a>
    <a class="btn ${filter == 'DONE' ? 'primary' : 'ghost'}" href="${pageContext.request.contextPath}/handoff?status=DONE">已关闭</a>
</div>

<c:choose>
    <c:when test="${empty tickets}">
        <div class="card muted">这个筛选条件下暂时没有工单。</div>
    </c:when>
    <c:otherwise>
        <c:forEach var="t" items="${tickets}">
            <div class="card">
                <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:16px">
                    <div>
                        <div>
                            <b>工单 #${t.id}</b>
                            <span class="muted">· 会话 #${t.sessionId} · 提交于 ${t.createTime}</span>
                            <c:choose>
                                <c:when test="${t.status == 'WAIT'}"><span class="badge wait">${t.statusText}</span></c:when>
                                <c:when test="${t.status == 'DOING'}"><span class="badge human">${t.statusText}</span></c:when>
                                <c:otherwise><span class="badge closed">${t.statusText}</span></c:otherwise>
                            </c:choose>
                        </div>
                        <div class="muted" style="margin:6px 0">
                            用户：${t.userName}　受理客服：${empty t.agentName ? '未接单' : t.agentName}
                        </div>
                        <div>用户说：${t.reason}</div>
                    </div>
                    <a class="btn ghost" href="${pageContext.request.contextPath}/sessions?id=${t.sessionId}">查看完整对话</a>
                </div>

                <c:if test="${t.status != 'DONE'}">
                    <div style="display:flex;gap:10px;margin-top:12px;align-items:flex-end">
                        <c:if test="${t.agentId == null}">
                            <form method="post" action="${pageContext.request.contextPath}/api/handoff/accept">
                                <input type="hidden" name="ticketId" value="${t.id}">
                                <button type="submit" class="btn primary">接单</button>
                            </form>
                        </c:if>
                        <form method="post" action="${pageContext.request.contextPath}/api/handoff/reply"
                              style="flex:1;display:flex;gap:8px">
                            <input type="hidden" name="ticketId" value="${t.id}">
                            <input type="text" name="content" placeholder="输入回复内容，用户刷新会话就能看到">
                            <button type="submit" class="btn primary">回复</button>
                        </form>
                    </div>
                    <div style="margin-top:8px;display:flex;gap:10px">
                        <form method="post" action="${pageContext.request.contextPath}/api/handoff/close"
                              onsubmit="return confirm('关闭后会话结束，用户再提问会开新会话，确定？')">
                            <input type="hidden" name="ticketId" value="${t.id}">
                            <button type="submit" class="btn danger">关闭工单</button>
                        </form>
                    </div>
                </c:if>
            </div>
        </c:forEach>
    </c:otherwise>
</c:choose>

<%@ include file="common/footer.jsp" %>