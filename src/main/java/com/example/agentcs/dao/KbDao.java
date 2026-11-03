package com.example.agentcs.dao;

import com.example.agentcs.entity.KbChunk;
import com.example.agentcs.entity.KbDocument;
import com.example.agentcs.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** 知识库 DAO：文档 + 切片。 */
public class KbDao {

    public static final KbDao I = new KbDao();

    public List<KbDocument> listDocs() {
        String sql = "select id, title, category, file_name, content, chunk_count, uploader_id, create_time "
                + "from kb_document order by id desc";
        List<KbDocument> list = new ArrayList<KbDocument>();
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                KbDocument d = new KbDocument();
                d.setId(rs.getLong("id"));
                d.setTitle(rs.getString("title"));
                d.setCategory(rs.getString("category"));
                d.setFileName(rs.getString("file_name"));
                d.setContent(rs.getString("content"));
                d.setChunkCount(rs.getInt("chunk_count"));
                d.setUploaderId(rs.getLong("uploader_id"));
                d.setCreateTime(rs.getString("create_time"));
                list.add(d);
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询知识库文档失败", e);
        }
        return list;
    }

    /**
     * 插入文档并返回主键。
     * 注意：这里接收外部传入的 Connection，是为了让"文档 + 切片"能在同一个事务里提交。
     */
    public long insertDoc(Connection c, KbDocument d) throws SQLException {
        String sql = "insert into kb_document(title, category, file_name, content, chunk_count, uploader_id) "
                + "values(?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, d.getTitle());
            ps.setString(2, d.getCategory());
            ps.setString(3, d.getFileName());
            ps.setString(4, d.getContent());
            ps.setInt(5, d.getChunkCount());
            ps.setObject(6, d.getUploaderId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public void updateChunkCount(Connection c, long docId, int count) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("update kb_document set chunk_count = ? where id = ?")) {
            ps.setInt(1, count);
            ps.setLong(2, docId);
            ps.executeUpdate();
        }
    }

    public void insertChunks(Connection c, long docId, List<String> chunks) throws SQLException {
        String sql = "insert into kb_chunk(doc_id, seq, content) values(?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < chunks.size(); i++) {
                ps.setLong(1, docId);
                ps.setInt(2, i + 1);
                ps.setString(3, chunks.get(i));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void deleteDoc(long docId) {
        try (Connection c = Db.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("delete from kb_chunk where doc_id = ?")) {
                    ps.setLong(1, docId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("delete from kb_document where id = ?")) {
                    ps.setLong(1, docId);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("删除文档失败", e);
        }
    }

    /** 一次性把所有切片读进内存，供检索使用（作业数据量小，够用且好讲原理）。 */
    public List<KbChunk> allChunks() {
        String sql = "select c.id, c.doc_id, c.seq, c.content, d.title "
                + "from kb_chunk c join kb_document d on d.id = c.doc_id order by c.id";
        List<KbChunk> list = new ArrayList<KbChunk>();
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                KbChunk k = new KbChunk();
                k.setId(rs.getLong("id"));
                k.setDocId(rs.getLong("doc_id"));
                k.setSeq(rs.getInt("seq"));
                k.setContent(rs.getString("content"));
                k.setDocTitle(rs.getString("title"));
                list.add(k);
            }
        } catch (SQLException e) {
            throw new RuntimeException("加载知识库切片失败", e);
        }
        return list;
    }
}