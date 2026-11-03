package com.example.agentcs.util;

import com.example.agentcs.entity.User;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Servlet 层的小工具：取当前登录用户、取参数、读文件流、重定向。
 * 集中在这里是为了让业务代码不重复写 request.getParameter 之类的样板。
 */
public final class Web {

    public static final String LOGIN_USER = "loginUser";

    private Web() {
    }

    public static User currentUser(HttpServletRequest req) {
        Object o = req.getSession().getAttribute(LOGIN_USER);
        return o instanceof User ? (User) o : null;
    }

    public static boolean isAdmin(User u) {
        return u != null && "ADMIN".equals(u.getRole());
    }

    public static boolean isStaff(User u) {
        return u != null && ("ADMIN".equals(u.getRole()) || "AGENT".equals(u.getRole()));
    }

    public static String param(HttpServletRequest req, String name, String def) {
        String v = req.getParameter(name);
        return v == null ? def : v.trim();
    }

    public static long paramLong(HttpServletRequest req, String name, long def) {
        return toLong(req.getParameter(name), def);
    }

    public static long toLong(String v, long def) {
        if (v == null || v.isEmpty()) {
            return def;
        }
        try {
            return Long.parseLong(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static void redirect(HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(path);
    }

    /** 读取上传文件的文本内容（知识库只支持纯文本类文件）。 */
    public static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        String text = new String(bos.toByteArray(), StandardCharsets.UTF_8);
        // 去掉 UTF-8 BOM，否则第一个字符会变成乱码
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        return text;
    }
}