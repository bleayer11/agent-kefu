package com.example.agentcs.agent;

import com.example.agentcs.entity.ChatMessage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 提示词组装：system 里放角色设定 + 知识库片段 + 工具结果，后面跟最近几轮对话。
 * 这是"上下文工程"最直观的一块，答辩时可以直接把拼出来的 messages 打印给人看。
 */
public class PromptBuilder {

    private static final String SYSTEM = "你是「智选商城」的在线智能客服，说话简洁、礼貌，用中文回答。"
            + "回答时优先使用下面给出的知识库内容和工具查询结果，不要编造订单、物流、价格等事实。"
            + "如果知识库和工具结果都不足以回答，就说明暂时查不到，并建议用户点击「转人工」。";

    private PromptBuilder() {
    }

    public static List<Map<String, String>> build(List<ChatMessage> history,
                                                  List<RagRetriever.Hit> hits,
                                                  ToolRegistry.ToolResult tool) {
        List<Map<String, String>> messages = new ArrayList<Map<String, String>>();

        StringBuilder sys = new StringBuilder(SYSTEM);
        if (hits != null && !hits.isEmpty()) {
            sys.append("\n\n【知识库检索结果】\n");
            int i = 1;
            for (RagRetriever.Hit h : hits) {
                sys.append(i++).append(". 《").append(h.getChunk().getDocTitle()).append("》")
                        .append(h.getChunk().getContent()).append("\n");
            }
        }
        if (tool != null) {
            sys.append("\n【工具调用结果】").append(tool.getName()).append("：").append(tool.getResult()).append("\n");
        }
        messages.add(msg("system", sys.toString()));

        if (history != null) {
            for (ChatMessage m : history) {
                // 人工客服说过的话，对模型来说也属于 assistant 一侧
                String role = "user".equals(m.getRole()) ? "user" : "assistant";
                messages.add(msg(role, m.getContent()));
            }
        }
        return messages;
    }

    private static Map<String, String> msg(String role, String content) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        m.put("role", role);
        m.put("content", content == null ? "" : content);
        return m;
    }
}