package com.example.agentcs.filter;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import java.io.IOException;

/**
 * 统一 UTF-8 编码。
 * <p>
 * 必须在任何 getParameter 之前执行，否则 POST 里的中文会变成乱码。
 * asyncSupported 要打开，否则 /api/stream 的 startAsync 会抛异常。
 */
@WebFilter(filterName = "encodingFilter", urlPatterns = "/*", asyncSupported = true)
public class EncodingFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        chain.doFilter(req, resp);
    }

    @Override
    public void destroy() {
    }
}