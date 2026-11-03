package com.example.agentcs.servlet;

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

/**
 * 聊天页。
 * urlPatterns 里写 "" 表示应用根路径，直接访问 http://localhost:8080/agent-kefu/ 也能进来。
 */
@WebServlet(urlPatterns = {"/chat", ""})
public class ChatPageServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = Web.currentUser(req);
        ChatSession session = ChatService.ensureSession(user.getId());
        req.setAttribute("sessionId", session.getId());
        req.setAttribute("sessionStatus", session.getStatus());
        req.getRequestDispatcher("/WEB-INF/views/chat.jsp").forward(req, resp);
    }
}