package com.example.agentcs.servlet;

import com.example.agentcs.dao.ChatDao;
import com.example.agentcs.entity.ChatMessage;
import com.example.agentcs.entity.ChatSession;
import com.example.agentcs.entity.User;
import com.example.agentcs.service.ChatService;
import com.example.agentcs.util.Json;
import com.example.agentcs.util.Web;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 聊天接口（JSON）。
 * POST /api/chat/send   发一条消息，返回 messageId，前端再拿它去开 SSE 流
 * POST /api/chat/reset  结束当前会话、开新会话
 * GET  /api/chat/history 拉历史消息
 */
@WebServlet("/api/chat/*")
public class ChatApiServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        String path = path(req);

        if ("/send".equals(path)) {
            handleSend(req, resp, user);
        } else if ("/reset".equals(path)) {
            ChatSession s = ChatService.reset(user.getId());
            Map<String, Object> data = new LinkedHashMap<String, Object>();
            data.put("sessionId", s.getId());
            Json.writeOk(resp, data);
        } else {
            Json.writeErr(resp, 404, "未知接口");
        }
    }

    private void handleSend(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException {
        Map<String, Object> body = Json.readBody(req);
        String text = str(body.get("message"));
        if (text.isEmpty()) {
            Json.writeErr(resp, 400, "消息不能为空");
            return;
        }
        if (text.length() > 2000) {
            Json.writeErr(resp, 400, "消息太长了，2000 字以内");
            return;
        }

        long sid = Web.toLong(str(body.get("sessionId")), 0);
        ChatSession session = sid > 0 ? ChatDao.I.findSession(sid) : null;
        // 会话不存在或不属于当前用户，就回到自己的会话，避免越权写别人的会话
        if (session == null || !session.getUserId().equals(user.getId())) {
            session = ChatService.ensureSession(user.getId());
        }

        long messageId = ChatService.save(session.getId(), "user", text, "user");

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("sessionId", session.getId());
        data.put("messageId", messageId);

        // 已经转人工了：AI 不再回答，消息留给人工客服处理
        if (!ChatSession.AI.equals(session.getStatus())) {
            data.put("handoff", Boolean.TRUE);
            data.put("tip", "已转接人工客服，消息已送达，请稍候");
        }
        Json.writeOk(resp, data);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        String path = path(req);
        if (!"/history".equals(path)) {
            Json.writeErr(resp, 404, "未知接口");
            return;
        }

        long sid = Web.paramLong(req, "sessionId", 0);
        ChatSession session = sid > 0 ? ChatDao.I.findSession(sid) : ChatService.ensureSession(user.getId());
        if (session == null) {
            Json.writeErr(resp, 404, "会话不存在");
            return;
        }
        boolean mine = session.getUserId().equals(user.getId());
        if (!mine && !Web.isStaff(user)) {
            Json.writeErr(resp, 403, "无权查看该会话");
            return;
        }

        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        for (ChatMessage m : ChatService.history(session.getId())) {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", m.getId());
            item.put("role", m.getRole());
            item.put("content", m.getContent());
            item.put("source", m.getSource());
            item.put("createTime", m.getCreateTime());
            list.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("sessionId", session.getId());
        data.put("status", session.getStatus());
        data.put("messages", list);
        Json.writeOk(resp, data);
    }

    private String path(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null ? "" : p;
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}