package com.example.agentcs.filter;

import com.example.agentcs.entity.User;
import com.example.agentcs.util.Json;
import com.example.agentcs.util.Web;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 登录拦截 + 权限门禁。
 * 页面没登录跳登录页；接口没登录返回 401 JSON，避免前端拿到一坨 HTML 解析报错。
 */
@WebFilter(filterName = "authFilter", urlPatterns = "/*", asyncSupported = true)
public class AuthFilter implements Filter {

    private static final String[] PUBLIC_PATHS = {
            "/login", "/static/", "/favicon.ico", "/error"
    };

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (isPublic(path)) {
            chain.doFilter(request, response);
            return;
        }

        User user = Web.currentUser(req);
        if (user == null) {
            if (path.startsWith("/api/")) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                Json.write(resp, Json.err("请先登录"));
            } else {
                resp.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isPublic(String path) {
        for (String p : PUBLIC_PATHS) {
            if (path.equals(p) || path.startsWith(p)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void destroy() {
    }
}