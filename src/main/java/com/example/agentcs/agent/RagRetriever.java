package com.example.agentcs.agent;

import com.example.agentcs.dao.KbDao;
import com.example.agentcs.entity.KbChunk;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * RAG 检索器：把知识库切片读进内存，用"中文二元组 + 精确子串"打分。
 * <p>
 * 为什么不用向量库？作业环境不要求 GPU 和外部服务，这版检索靠字面重叠就能跑出效果，
 * 答辩时也更好讲清楚 RAG 的"召回 → 排序 → 拼进提示词"三步。真上生产换成
 * embedding + 向量检索，接口保持不变即可。
 */
public class RagRetriever {

    /** 一条检索命中。 */
    public static class Hit {
        private final KbChunk chunk;
        private final double score;

        public Hit(KbChunk chunk, double score) {
            this.chunk = chunk;
            this.score = score;
        }

        public KbChunk getChunk() {
            return chunk;
        }

        public double getScore() {
            return score;
        }
    }

    /** 简单的进程内缓存，文档增删后调用 refresh() 置空。 */
    private static volatile List<KbChunk> cache;

    private RagRetriever() {
    }

    public static void refresh() {
        cache = null;
    }

    private static List<KbChunk> all() {
        List<KbChunk> c = cache;
        if (c == null) {
            synchronized (RagRetriever.class) {
                c = cache;
                if (c == null) {
                    c = KbDao.I.allChunks();
                    cache = c;
                }
            }
        }
        return c;
    }

    /**
     * 检索 topK 个最相关的切片。
     * 打分规则：查询词切成二元组，命中一个加 1 分；整句被包含再加 3 分；
     * 最后除以 sqrt(切片长度)，避免长切片靠字数多占便宜。
     */
    public static List<Hit> retrieve(String query, int topK) {
        List<Hit> hits = new ArrayList<Hit>();
        if (query == null || query.trim().isEmpty()) {
            return hits;
        }
        Set<String> qgrams = grams(query);
        if (qgrams.isEmpty()) {
            return hits;
        }
        for (KbChunk chunk : all()) {
            String text = chunk.getContent();
            if (text == null || text.isEmpty()) {
                continue;
            }
            double score = 0;
            for (String g : qgrams) {
                if (text.contains(g)) {
                    score += 1;
                }
            }
            String q = query.trim();
            if (q.length() >= 2 && text.contains(q)) {
                score += 3;
            }
            if (score > 0) {
                score = score / Math.sqrt(text.length() + 1.0);
                hits.add(new Hit(chunk, score));
            }
        }
        hits.sort((a, b) -> Double.compare(b.getScore(), a.getScore()));
        return hits.size() > topK ? new ArrayList<Hit>(hits.subList(0, topK)) : hits;
    }

    /** 去掉标点后切成二元组，例如"怎么退货" → [怎么, 么退, 退货]。 */
    public static Set<String> grams(String text) {
        Set<String> set = new LinkedHashSet<String>();
        String t = text.replaceAll("[\\p{Punct}\\s\\u3000-\\u303F\\uFF00-\\uFFEF]", "");
        if (t.length() == 1) {
            set.add(t);
            return set;
        }
        for (int i = 0; i + 2 <= t.length(); i++) {
            set.add(t.substring(i, i + 2));
        }
        return set;
    }
}