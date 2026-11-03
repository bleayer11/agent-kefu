package com.example.agentcs.servlet;

import com.example.agentcs.dao.UserDao;
import com.example.agentcs.entity.User;
import com.example.agentcs.util.Web;
import com.example.agentcs.util.PasswordUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 登录：表单 POST → 校验 PBKDF2 密码 → 用户对象放进 Session。 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (Web.currentUser(req) != null) {
            resp.sendRedirect(req.getContextPath() + "/chat");
            return;
        }
        Object dbError = getServletContext().getAttribute("dbError");
        if (dbError != null) {
            req.setAttribute("dbError", dbError);
        }
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String username = Web.param(req, "username", "");
        String password = Web.param(req, "password", "");

        if (username.isEmpty() || password.isEmpty()) {
            fail(req, resp, "用户名和密码都要填");
            return;
        }

        User user;
        try {
            user = UserDao.I.findByUsername(username);
        } catch (RuntimeException e) {
            fail(req, resp, "数据库连不上：" + e.getMessage());
            return;
        }

        if (user == null || !checkPassword(password, user.getPassword())) {
            fail(req, resp, "用户名或密码错误");
            return;
        }

        // 防会话固定攻击：登录成功后换一个新的 session id（Servlet 3.1 API）
        try {
            req.changeSessionId();
        } catch (IllegalStateException ignore) {
            // 没有现成 session 时会抛这个异常，忽略即可
        }
        user.setPassword(null); // 密码不留在内存里的用户对象上
        req.getSession(true).setAttribute(Web.LOGIN_USER, user);
        resp.sendRedirect(req.getContextPath() + "/chat");
    }

    private boolean checkPassword(String raw, String hashed) {
        return PasswordUtil.verify(raw, hashed);
    }

    private void fail(HttpServletRequest req, HttpServletResponse resp, String msg)
            throws ServletException, IOException {
        req.setAttribute("error", msg);
        req.setAttribute("username", Web.param(req, "username", ""));
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
    }
}