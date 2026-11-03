package com.example.agentcs.servlet;

import com.example.agentcs.dao.ChatDao;
import com.example.agentcs.entity.ChatMessage;
import com.example.agentcs.entity.ChatSession;
import com.example.agentcs.entity.User;
import com.example.agentcs.service.AgentService;
import com.example.agentcs.util.Web;

import javax.servlet.AsyncContext;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * SSE 流式输出接口（打字机效果）。
 * <p>
 * 关键点：
 * 1. servlet 必须 @WebServlet(asyncSupported = true)，过滤器也要，否则 startAsync 抛异常；
 * 2. 请求线程立即返回，真正的生成任务丢到线程池，生成完调用 asyncContext.complete()；
 * 3. 响应头 Content-Type 必须是 text/event-stream。
 */
@WebServlet(urlPatterns = "/api/stream", asyncSupported = true)
public class ChatStreamServlet extends HttpServlet {

    private static final ExecutorService POOL = Executors.newFixedThreadPool(8, r -> {
        Thread t = new Thread(r, "sse-worker");
        t.setDaemon(true);
        return t;
    });

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        long messageId = Web.paramLong(req, "messageId", 0);
        ChatMessage msg = ChatDao.I.findMessage(messageId);
        if (msg == null) {
            writePlainError(resp, "消息不存在");
            return;
        }
        ChatSession session = ChatDao.I.findSession(msg.getSessionId());
        if (session == null) {
            writePlainError(resp, "会话不存在");
            return;
        }
        if (!Web.isStaff(user) && !session.getUserId().equals(user.getId())) {
            writePlainError(resp, "无权访问");
            return;
        }
        if (!ChatSession.AI.equals(session.getStatus())) {
            writePlainError(resp, "已转接人工，AI 已停止回复");
            return;
        }

        AsyncContext ctx = req.startAsync();
        ctx.setTimeout(180000L);
        POOL.submit(() -> generate(ctx, session.getId(), msg.getContent()));
    }

    private void generate(AsyncContext ctx, long sessionId, String userText) {
        HttpServletResponse resp = (HttpServletResponse) ctx.getResponse();
        PrintWriter writer = null;
        boolean aborted = false;
        try {
            resp.setContentType("text/event-stream;charset=UTF-8");
            resp.setHeader("Cache-Control", "no-cache, no-transform");
            resp.setHeader("Connection", "keep-alive");
            resp.setHeader("X-Accel-Buffering", "no");
            writer = resp.getWriter();

            final PrintWriter w = writer;
            final boolean[] stop = {false};
            Consumer<String> sink = delta -> {
                if (stop[0]) {
                    return;
                }
                try {
                    w.print("data: " + escape(delta) + "\n\n");
                    w.flush();
                } catch (Exception e) {
                    // 用户关掉页面了，后面的生成不再往连接里写
                    stop[0] = true;
                }
            };

            AgentService.Outcome outcome = AgentService.answer(sessionId, userText, sink);

            // 完整内容落库：即使用户中途断开，历史记录里也是完整的
            ChatDao.I.insertMessage(sessionId, "assistant", outcome.getText(), outcome.getSource());
            ChatDao.I.touch(sessionId);

            if (outcome.isNeedHandoff()) {
                w.print("event: handoff\ndata: " + outcome.getReason() + "\n\n");
            }
            w.print("event: done\ndata: end\n\n");
            w.flush();
        } catch (Exception e) {
            aborted = true;
            if (writer != null) {
                try {
                    writer.print("event: done\ndata: error\n\n");
                    writer.flush();
                } catch (Exception ignore) {
                }
            }
        } finally {
            if (aborted) {
                System.err.println("[SSE] 生成过程中断开");
            }
            try {
                ctx.complete();
            } catch (IllegalStateException ignore) {
                // 已经超时或被容器结束
            }
        }
    }

    /**
     * SSE 的 data 字段里不能直接出现换行：一个换行就代表"这条事件结束了"。
     * 所以先把换行换成字面量 \n 发出去，前端再还原。
     */
    private String escape(String s) {
        return s.replace("\r", "").replace("\n", "\\n");
    }

    private void writePlainError(HttpServletResponse resp, String msg) throws IOException {
        resp.setContentType("text/event-stream;charset=UTF-8");
        PrintWriter w = resp.getWriter();
        w.print("event: done\ndata: " + escape(msg) + "\n\n");
        w.flush();
    }
}