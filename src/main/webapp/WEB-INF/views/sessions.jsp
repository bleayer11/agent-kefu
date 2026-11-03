<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="会话记录"/>
<%@ include file="common/header.jsp" %>

<h2 class="page-title">会话记录</h2>

<c:choose>
    <c:when test="${empty sessions}">
        <div class="card muted">还没有会话，先去「在线咨询」问一句试试。</div>
    </c:when>
    <c:otherwise>
        <div class="sessions-layout">
            <div class="sessions-list">
                <c:forEach var="s" items="${sessions}">
                    <a class="item ${current != null && current.id == s.id ? 'active' : ''}"
                       href="${pageContext.request.contextPath}/sessions?id=${s.id}">
                        <div class="top">
                            <span>#${s.id} ${s.title}</span>
                            <c:choose>
                                <c:when test="${s.status == 'AI'}"><span class="badge ai">${s.statusText}</span></c:when>
                                <c:when test="${s.status == 'WAIT_HUMAN'}"><span class="badge wait">${s.statusText}</span></c:when>
                                <c:when test="${s.status == 'HUMAN'}"><span class="badge human">${s.statusText}</span></c:when>
                                <c:otherwise><span class="badge closed">${s.statusText}</span></c:otherwise>
                            </c:choose>
                        </div>
                        <div class="sub">${s.userName} · 更新于 ${s.updateTime}</div>
                    </a>
                </c:forEach>
            </div>

            <div class="transcript">
                <c:choose>
                    <c:when test="${current == null}">
                        <p class="muted">从左边点一条会话，这里是完整对话，可以当客服质检的复盘材料。</p>
                    </c:when>
                    <c:otherwise>
                        <p class="muted" style="margin-top:0">
                            会话 #${current.id} · ${current.userName} · ${current.statusText} · 开始于 ${current.createTime}
                        </p>
                        <c:forEach var="m" items="${messages}">
                            <div class="msg ${m.role == 'user' ? 'user' : m.role}">
                                <div class="bubble">
                                    <div class="meta">
                                        ${m.role == 'user' ? current.userName : (m.role == 'agent' ? '人工客服' : '智能客服')}
                                        · ${m.createTime}
                                        <c:if test="${m.role != 'user'}">· ${m.source == 'llm' ? '大模型' : (m.source == 'human' ? '人工' : '本地模拟')}</c:if>
                                    </div>
                                    ${m.content}
                                </div>
                            </div>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </c:otherwise>
</c:choose>

<%@ include file="common/footer.jsp" %>