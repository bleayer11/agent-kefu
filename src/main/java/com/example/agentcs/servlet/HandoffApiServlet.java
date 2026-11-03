package com.example.agentcs.servlet;

import com.example.agentcs.dao.ChatDao;
import com.example.agentcs.dao.HandoffDao;
import com.example.agentcs.entity.ChatSession;
import com.example.agentcs.entity.User;
import com.example.agentcs.service.HandoffService;
import com.example.agentcs.util.Json;
import com.example.agentcs.util.Web;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 转人工接口。
 * POST /api/handoff/request  用户发起转人工（前端 fetch，JSON）
 * POST /api/handoff/accept   客服接单（JSP 表单提交）
 * POST /api/handoff/reply    客服回复（JSP 表单提交）
 * POST /api/handoff/close    客服关单（JSP 表单提交）
 * GET  /api/handoff/list     工单列表（JSON）
 */
@WebServlet("/api/handoff/*")
public class HandoffApiServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        String ctx = req.getContextPath();

        if ("/request".equals(path)) {
            Map<String, Object> body = Json.readBody(req);
            long sid = Web.toLong(String.valueOf(body.get("sessionId")), 0);
            String reason = body.get("reason") == null ? "" : String.valueOf(body.get("reason")).trim();

            ChatSession session = sid > 0 ? ChatDao.I.findSession(sid) : null;
            if (session == null || !session.getUserId().equals(user.getId())) {
                Json.writeErr(resp, 403, "会话不存在");
                return;
            }
            long ticketId = HandoffService.request(session.getId(), user.getId(),
                    reason.isEmpty() ? "用户主动转人工" : reason);
            Map<String, Object> data = new LinkedHashMap<String, Object>();
            data.put("ticketId", ticketId);
            Json.writeOk(resp, data);
            return;
        }

        if (!Web.isStaff(user)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "只有客服能操作工单");
            return;
        }

        long ticketId = Web.paramLong(req, "ticketId", 0);
        if (ticketId <= 0) {
            resp.sendRedirect(ctx + "/handoff?err=" + enc("工单编号不正确"));
            return;
        }

        try {
            if ("/accept".equals(path)) {
                HandoffService.accept(ticketId, user.getId());
                resp.sendRedirect(ctx + "/handoff?ok=" + enc("已接单，请到会话记录里查看完整对话"));
            } else if ("/reply".equals(path)) {
                HandoffService.reply(ticketId, user.getId(), Web.param(req, "content", ""));
                resp.sendRedirect(ctx + "/handoff?ok=" + enc("回复已发送"));
            } else if ("/close".equals(path)) {
                HandoffService.close(ticketId);
                resp.sendRedirect(ctx + "/handoff?ok=" + enc("工单已关闭"));
            } else {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (IllegalArgumentException e) {
            resp.sendRedirect(ctx + "/handoff?err=" + enc(e.getMessage()));
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        if (!Web.isStaff(user)) {
            Json.writeErr(resp, 403, "无权查看工单");
            return;
        }
        String status = Web.param(req, "status", "");
        Json.writeOk(resp, HandoffDao.I.listViews(status.isEmpty() ? null : status));
    }

    private String enc(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}