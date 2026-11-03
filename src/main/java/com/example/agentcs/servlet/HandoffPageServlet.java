package com.example.agentcs.servlet;

import com.example.agentcs.dao.HandoffDao;
import com.example.agentcs.entity.User;
import com.example.agentcs.util.Web;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 转人工工作台：客服/管理员看工单队列，接单、回复、关单。 */
@WebServlet("/handoff")
public class HandoffPageServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = Web.currentUser(req);
        if (!Web.isStaff(user)) {
            resp.sendRedirect(req.getContextPath() + "/chat");
            return;
        }
        String status = Web.param(req, "status", "");
        req.setAttribute("tickets", HandoffDao.I.listViews(status.isEmpty() ? null : status));
        req.setAttribute("filter", status);
        req.getRequestDispatcher("/WEB-INF/views/handoff.jsp").forward(req, resp);
    }
}