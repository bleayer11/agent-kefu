package com.example.agentcs.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 极简 JSON 工具。JavaEE 里没有 @RestController，所有接口的 JSON 输出
 * 都靠这里统一处理，保证返回格式一致：{ code, msg, data }。
 */
public final class Json {

    public static final ObjectMapper MAPPER = new ObjectMapper();

    private Json() {
    }

    public static Map<String, Object> ok(Object data) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("code", 0);
        m.put("msg", "ok");
        m.put("data", data);
        return m;
    }

    public static Map<String, Object> ok(String msg, Object data) {
        Map<String, Object> m = ok(data);
        m.put("msg", msg);
        return m;
    }

    public static Map<String, Object> err(String msg) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("code", 1);
        m.put("msg", msg);
        m.put("data", null);
        return m;
    }

    public static void write(HttpServletResponse resp, Map<String, Object> body) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        MAPPER.writeValue(resp.getWriter(), body);
    }

    public static void writeOk(HttpServletResponse resp, Object data) throws IOException {
        write(resp, ok(data));
    }

    public static void writeErr(HttpServletResponse resp, int status, String msg) throws IOException {
        resp.setStatus(status);
        write(resp, err(msg));
    }

    /** 读取请求体为 Map；空 body 返回空 Map，避免调用方到处判空。 */
    public static Map<String, Object> readBody(HttpServletRequest req) throws IOException {
        java.io.BufferedReader reader = req.getReader();
        StringBuilder sb = new StringBuilder();
        char[] buf = new char[1024];
        int n;
        while ((n = reader.read(buf)) != -1) {
            sb.append(buf, 0, n);
        }
        String s = sb.toString().trim();
        if (s.isEmpty()) {
            return new LinkedHashMap<String, Object>();
        }
        return MAPPER.readValue(s, new TypeReference<LinkedHashMap<String, Object>>() {
        });
    }

    public static String toJson(Object o) {
        try {
            return MAPPER.writeValueAsString(o);
        } catch (Exception e) {
            return "{}";
        }
    }
}