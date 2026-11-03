package com.example.agentcs.servlet;

import com.example.agentcs.dao.ChatDao;
import com.example.agentcs.entity.ChatSession;
import com.example.agentcs.entity.User;
import com.example.agentcs.service.ChatService;
import com.example.agentcs.util.Web;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 会话记录页。
 * 普通用户只看自己的；客服和管理员看全部，点开某条还能看完整对话（用于质检/复盘）。
 */
@WebServlet("/sessions")
public class SessionPageServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = Web.currentUser(req);
        boolean staff = Web.isStaff(user);

        long id = Web.paramLong(req, "id", 0);
        ChatSession current = null;
        if (id > 0) {
            ChatSession s = ChatDao.I.findSession(id);
            // 越权校验：普通用户不能看别人的会话
            if (s != null && (staff || s.getUserId().equals(user.getId()))) {
                current = s;
            }
        }

        List<ChatSession> sessions = staff
                ? ChatDao.I.listAll()
                : ChatDao.I.listByUser(user.getId());

        req.setAttribute("sessions", sessions);
        if (current != null) {
            req.setAttribute("current", current);
            req.setAttribute("messages", ChatService.history(current.getId()));
        }
        req.getRequestDispatcher("/WEB-INF/views/sessions.jsp").forward(req, resp);
    }
}