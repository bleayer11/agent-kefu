package com.example.agentcs.servlet;

import com.example.agentcs.dao.ChatDao;
import com.example.agentcs.util.Web;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 数据看板：会话量、消息量、转人工率、工具调用次数。 */
@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        // 看板属于"内部数据"，普通用户不该看到，这里做一次角色门禁
        if (!Web.isStaff(Web.currentUser(req))) {
            resp.sendRedirect(req.getContextPath() + "/chat");
            return;
        }
        req.setAttribute("stats", ChatDao.I.stats());
        req.setAttribute("toolLogs", ChatDao.I.recentTools(12));
        req.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(req, resp);
    }
}