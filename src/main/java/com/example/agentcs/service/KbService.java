package com.example.agentcs.service;

import com.example.agentcs.agent.RagRetriever;
import com.example.agentcs.dao.KbDao;
import com.example.agentcs.entity.KbDocument;
import com.example.agentcs.util.Db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** 知识库业务：上传 → 切片 → 入库（同一个事务），删完要刷新检索缓存。 */
public class KbService {

    public static long upload(String title, String category, String fileName, String content, long uploaderId) {
        String clean = content == null ? "" : content.trim();
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("文档内容为空");
        }
        List<String> chunks = Db.splitChunks(clean, 120);

        KbDocument d = new KbDocument();
        d.setTitle(title);
        d.setCategory(category);
        d.setFileName(fileName);
        d.setContent(clean);
        d.setChunkCount(chunks.size());
        d.setUploaderId(uploaderId);

        Connection c = null;
        try {
            c = Db.getConnection();
            c.setAutoCommit(false);
            long docId = KbDao.I.insertDoc(c, d);
            KbDao.I.insertChunks(c, docId, chunks);
            KbDao.I.updateChunkCount(c, docId, chunks.size());
            c.commit();
            RagRetriever.refresh();
            return docId;
        } catch (SQLException e) {
            if (c != null) {
                try {
                    c.rollback();
                } catch (SQLException ignore) {
                }
            }
            throw new RuntimeException("保存知识库文档失败", e);
        } finally {
            if (c != null) {
                try {
                    c.setAutoCommit(true);
                    c.close();
                } catch (SQLException ignore) {
                }
            }
        }
    }

    public static void delete(long docId) {
        KbDao.I.deleteDoc(docId);
        RagRetriever.refresh();
    }

    /** 页面展示用的内容摘要。 */
    public static String summary(String content, int max) {
        if (content == null) {
            return "";
        }
        String s = content.replace("\n", " ").trim();
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}