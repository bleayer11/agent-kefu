package com.example.agentcs.servlet;

import com.example.agentcs.dao.KbDao;
import com.example.agentcs.entity.User;
import com.example.agentcs.util.Web;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 知识库管理页：只有管理员能进（RBAC 的最小实现）。 */
@WebServlet("/kb")
public class KbPageServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = Web.currentUser(req);
        if (!Web.isAdmin(user)) {
            resp.sendRedirect(req.getContextPath() + "/chat");
            return;
        }
        req.setAttribute("docs", KbDao.I.listDocs());
        req.getRequestDispatcher("/WEB-INF/views/kb.jsp").forward(req, resp);
    }
}