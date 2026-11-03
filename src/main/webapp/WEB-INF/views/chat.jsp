<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="在线咨询"/>
<%@ include file="common/header.jsp" %>

<div class="chat-layout">
    <section class="chat-panel">
        <div class="chat-head">
            <div>
                <strong>智选商城智能客服</strong>
                <span class="muted">知识库 + 工具调用 + 人工转接</span>
            </div>
            <div class="chat-actions">
                <button id="handoffBtn" class="btn ghost" type="button">转人工</button>
                <button id="newBtn" class="btn ghost" type="button">新会话</button>
            </div>
        </div>

        <div id="msgList" class="msg-list"></div>

        <div class="chat-input">
            <textarea id="input" rows="2" placeholder="输入问题，Enter 发送，Shift + Enter 换行"></textarea>
            <button id="sendBtn" class="btn primary" type="button">发送</button>
        </div>
        <div class="chat-tips">
            试试问：「退货怎么操作」「我的快递到哪了」「积分能怎么用」「能开发票吗」
        </div>
    </section>

    <aside class="chat-aside">
        <h3>这条会话背后发生了什么</h3>
        <ol class="steps">
            <li><b>记忆</b>　取最近 8 条消息当上下文</li>
            <li><b>工具</b>　命中「订单/物流/积分/发票」就查一次，调用记进 tool_call_log</li>
            <li><b>RAG</b>　问题切二元组，检索知识库切片</li>
            <li><b>生成</b>　SSE 流式吐字；没配大模型时用本地模拟客服</li>
            <li><b>转人工</b>　超出能力范围一键 handoff，状态机切换</li>
        </ol>
        <c:if test="${sessionStatus != 'AI'}">
            <div class="notice warn">
                当前会话已转人工，AI 暂停回复；人工客服的回复会出现在聊天窗口里。
            </div>
        </c:if>
    </aside>
</div>

<script>
    window.CTX = '${pageContext.request.contextPath}';
    window.SESSION_ID = ${sessionId};
</script>
<script src="${pageContext.request.contextPath}/static/js/chat.js"></script>

<%@ include file="common/footer.jsp" %>