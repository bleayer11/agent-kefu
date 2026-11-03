package com.example.agentcs.agent;

import java.util.List;
import java.util.function.Consumer;

/**
 * 没有配置大模型时的本地"大脑"。
 * <p>
 * 它不是大模型，只是按"工具结果 > 知识库片段 > 兜底话术"的优先级拼一段回答，
 * 但输出方式和真模型一样是流式的，所以前端 SSE 代码完全不用改。
 * 这样断网、没 API Key、答辩现场网络不稳都能演示完整流程。
 */
public class MockBrain {

    private MockBrain() {
    }

    public static String compose(List<RagRetriever.Hit> hits, ToolRegistry.ToolResult tool) {
        if (tool != null) {
            return "我帮你查了一下：" + tool.getResult() + "\n还需要我帮你做什么吗？";
        }
        if (hits != null && !hits.isEmpty()) {
            RagRetriever.Hit top = hits.get(0);
            StringBuilder sb = new StringBuilder();
            sb.append("根据知识库《").append(top.getChunk().getDocTitle()).append("》里的说明：\n");
            sb.append(trim(top.getChunk().getContent(), 220));
            if (hits.size() > 1) {
                sb.append("\n另外《").append(hits.get(1).getChunk().getDocTitle()).append("》里也有相关条款，");
                sb.append("如果你问的不是这个场景，可以补充一下订单号，我再帮你确认。");
            }
            sb.append("\n\n如果还有疑问，点右下角「转人工」可以叫人工客服。");
            return sb.toString();
        }
        return "这个问题我暂时没在知识库里找到依据，怕给你错误信息。"
                + "你可以换个说法再问一次，或者点「转人工」，我帮你叫人工客服。";
    }

    /** 模拟逐字输出，前端看到的效果和接真模型一致。 */
    public static void stream(String text, Consumer<String> sink) {
        if (text == null || text.isEmpty()) {
            return;
        }
        int i = 0;
        while (i < text.length()) {
            int step = 3 + (int) (Math.random() * 4);
            int end = Math.min(text.length(), i + step);
            sink.accept(text.substring(i, end));
            i = end;
            try {
                Thread.sleep(18);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private static String trim(String s, int max) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        return t.length() > max ? t.substring(0, max) + "…" : t;
    }
}