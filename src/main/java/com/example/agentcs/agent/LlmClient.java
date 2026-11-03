package com.example.agentcs.agent;

import com.example.agentcs.util.Db;
import com.example.agentcs.util.Json;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 大模型客户端（OpenAI 兼容接口，DeepSeek / 通义 / 智谱都能用）。
 * <p>
 * 用 HttpURLConnection 手写，不引第三方 SDK —— 这样"一次 HTTP 请求 + 解析 SSE 增量"
 * 的完整过程都看得见，Servlet 那边也是同样的套路。
 * llm.enabled=false 时整个类不会被调用。
 */
public class LlmClient {

    private LlmClient() {
    }

    public static boolean isEnabled() {
        String enabled = Db.prop("llm.enabled", "false");
        String key = Db.prop("llm.apiKey", "");
        return "true".equalsIgnoreCase(enabled) && key != null && !key.trim().isEmpty();
    }

    /**
     * 流式请求，每收到一段增量就交给 sink。
     *
     * @return true 表示成功；false 表示失败，调用方应退回 MockBrain
     */
    public static boolean streamChat(List<Map<String, String>> messages, Consumer<String> sink) {
        HttpURLConnection conn = null;
        try {
            String base = Db.prop("llm.baseUrl", "https://api.deepseek.com/v1");
            String url = base.endsWith("/") ? base + "chat/completions" : base + "/chat/completions";

            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("model", Db.prop("llm.model", "deepseek-chat"));
            payload.put("messages", messages);
            payload.put("stream", Boolean.TRUE);
            payload.put("temperature", 0.3);

            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(60000);
            conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
            conn.setRequestProperty("Accept", "text/event-stream");
            conn.setRequestProperty("Authorization", "Bearer " + Db.prop("llm.apiKey", ""));

            try (OutputStream out = conn.getOutputStream()) {
                out.write(Json.MAPPER.writeValueAsBytes(payload));
                out.flush();
            }

            int code = conn.getResponseCode();
            if (code != 200) {
                String err = readAll(conn.getErrorStream());
                System.err.println("[Llm] HTTP " + code + " " + err);
                return false;
            }

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data:")) {
                    continue;
                }
                String data = line.substring(5).trim();
                if (data.isEmpty() || "[DONE]".equals(data)) {
                    continue;
                }
                JsonNode node = Json.MAPPER.readTree(data);
                JsonNode delta = node.path("choices").path(0).path("delta").path("content");
                if (!delta.isMissingNode() && !delta.isNull()) {
                    String piece = delta.asText();
                    if (piece != null && !piece.isEmpty()) {
                        sink.accept(piece);
                    }
                }
            }
            return true;
        } catch (Exception e) {
            System.err.println("[Llm] 调用失败，退回本地模拟客服: " + e);
            return false;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String readAll(java.io.InputStream in) {
        if (in == null) {
            return "";
        }
        try {
            StringBuilder sb = new StringBuilder();
            byte[] buf = new byte[2048];
            int n;
            while ((n = in.read(buf)) != -1) {
                sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}