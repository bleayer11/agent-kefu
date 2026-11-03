<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="知识库"/>
<%@ include file="common/header.jsp" %>

<h2 class="page-title">知识库管理</h2>

<c:if test="${param.ok == '1'}">
    <div class="notice ok">操作成功，检索缓存已刷新，下一次提问就会用到新内容。</div>
</c:if>
<c:if test="${param.err == 'empty'}">
    <div class="notice error">内容为空：请上传 .txt/.md 文件，或者直接把文字粘到下面的输入框。</div>
</c:if>
<c:if test="${param.err == 'size'}">
    <div class="notice error">文件太大了，单个文件限制 10MB。</div>
</c:if>
<c:if test="${param.err == 'fail'}">
    <div class="notice error">操作失败，具体原因看 Tomcat 控制台日志。</div>
</c:if>

<div class="card">
    <h3>上传文档（.txt / .md，或直接粘贴文字）</h3>
    <form method="post" action="${pageContext.request.contextPath}/api/kb/upload" enctype="multipart/form-data">
        <div class="row">
            <div>
                <label>标题（留空自动取文件名）</label>
                <input type="text" name="title" placeholder="例如：退换货政策">
            </div>
            <div>
                <label>分类</label>
                <input type="text" name="category" value="售后" placeholder="售后 / 物流 / 会员">
            </div>
        </div>
        <label>选择文件</label>
        <input type="file" name="file" accept=".txt,.md,text/plain">
        <label>或者直接粘贴内容</label>
        <textarea name="content" rows="5" placeholder="把文档正文粘贴到这里，会自动按 120 字左右切分成片段存库"></textarea>
        <div style="margin-top:12px">
            <button type="submit" class="btn primary">上传并切分入库</button>
            <span class="muted" style="margin-left:10px">入库后立刻能被 RAG 检索到，不用重启</span>
        </div>
    </form>
</div>

<div class="card">
    <h3>已有文档</h3>
    <c:choose>
        <c:when test="${empty docs}">
            <p class="muted">知识库还是空的，先上传一篇试试。</p>
        </c:when>
        <c:otherwise>
            <table class="grid">
                <tr>
                    <th style="width:60px">ID</th>
                    <th>标题</th>
                    <th style="width:80px">分类</th>
                    <th style="width:90px">切片数</th>
                    <th style="width:130px">上传时间</th>
                    <th>内容摘要</th>
                    <th style="width:80px">操作</th>
                </tr>
                <c:forEach var="d" items="${docs}">
                    <tr>
                        <td>${d.id}</td>
                        <td>${d.title}</td>
                        <td><span class="badge">${d.category}</span></td>
                        <td>${d.chunkCount} 片</td>
                        <td class="muted">${d.createTime}</td>
                        <td class="muted">${d.summary}</td>
                        <td>
                            <form method="post" action="${pageContext.request.contextPath}/api/kb/delete"
                                  onsubmit="return confirm('删除后这个文档的切片就不能被检索了，确定？')">
                                <input type="hidden" name="id" value="${d.id}">
                                <button type="submit" class="btn danger">删除</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
            </table>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="common/footer.jsp" %>