package com.example.agentcs.service;

import com.example.agentcs.agent.LlmClient;
import com.example.agentcs.agent.MockBrain;
import com.example.agentcs.agent.PromptBuilder;
import com.example.agentcs.agent.RagRetriever;
import com.example.agentcs.agent.ToolRegistry;
import com.example.agentcs.dao.ChatDao;
import com.example.agentcs.entity.ChatMessage;

import java.util.List;
import java.util.function.Consumer;

/**
 * Agent 主流程（整条链路都在这一个方法里，方便讲）。
 * <p>
 * 记忆（取最近 N 条消息） → 工具（该查订单就查订单） → RAG（检索知识库片段）
 * → 组 Prompt → 大模型流式生成 → 判断是否要转人工。
 */
public class AgentService {

    /** 一次回答的结果。 */
    public static class Outcome {
        private String text;
        private String source = "mock";
        private boolean needHandoff;
        private String reason;

        public String getText() {
            return text;
        }

        public String getSource() {
            return source;
        }

        public boolean isNeedHandoff() {
            return needHandoff;
        }

        public String getReason() {
            return reason;
        }
    }

    private static final int MEMORY_ROUNDS = 8;
    private static final int TOP_K = 3;

    private AgentService() {
    }

    /**
     * @param sessionId 会话 id（用于取记忆、写工具日志）
     * @param userText  用户这句话
     * @param sink      每生成一段就回调一次，Servlet 里直接往 SSE 里写
     */
    public static Outcome answer(long sessionId, String userText, Consumer<String> sink) {
        // 1. 记忆：最近 8 条消息作为上下文
        List<ChatMessage> history = ChatDao.I.recentMessages(sessionId, MEMORY_ROUNDS);

        // 2. 工具：命中业务关键词就查一次（并把调用写进 tool_call_log）
        ToolRegistry.ToolResult tool = ToolRegistry.tryInvoke(sessionId, userText);

        // 3. RAG：检索知识库
        List<RagRetriever.Hit> hits = RagRetriever.retrieve(userText, TOP_K);

        Outcome outcome = new Outcome();
        StringBuilder full = new StringBuilder();
        Consumer<String> tee = delta -> {
            full.append(delta);
            sink.accept(delta);
        };

        boolean llmOk = false;
        if (LlmClient.isEnabled()) {
            llmOk = LlmClient.streamChat(PromptBuilder.build(history, hits, tool), tee);
        }
        if (llmOk) {
            outcome.source = "llm";
        } else {
            // 没配 Key 或调用失败：用本地规则拼回答，同样流式输出
            MockBrain.stream(MockBrain.compose(hits, tool), tee);
            outcome.source = "mock";
        }

        outcome.text = full.toString();
        if (outcome.text.isEmpty()) {
            outcome.text = "抱歉，我这边出了点问题，请稍后重试或点「转人工」。";
            outcome.source = "mock";
        }

        // 4. 该不该转人工：工具没查到、知识库也没命中，说明超出能力边界
        if (tool == null && hits.isEmpty()) {
            outcome.needHandoff = false; // 由用户自己点按钮决定，这里只做提示
            outcome.reason = "知识库未命中";
        }
        return outcome;
    }
}