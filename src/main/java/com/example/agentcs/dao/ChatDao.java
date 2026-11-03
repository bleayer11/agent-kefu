package com.example.agentcs.dao;

import com.example.agentcs.entity.ChatMessage;
import com.example.agentcs.entity.ChatSession;
import com.example.agentcs.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 会话与消息 DAO。 */
public class ChatDao {

    public static final ChatDao I = new ChatDao();

    // ---------------- 会话 ----------------

    public ChatSession findOpen(long userId) {
        String sql = "select * from chat_session where user_id = ? and status <> 'CLOSED' order by id desc limit 1";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapSession(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询会话失败", e);
        }
    }

    public ChatSession findSession(long id) {
        String sql = "select s.*, u.real_name from chat_session s left join sys_user u on u.id = s.user_id "
                + "where s.id = ?";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapSession(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询会话失败", e);
        }
    }

    public long createSession(long userId, String title) {
        String sql = "insert into chat_session(user_id, title, status) values(?,?,'AI')";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, title);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("创建会话失败", e);
        }
    }

    public void updateStatus(long sessionId, String status) {
        String sql = "update chat_session set status = ?, update_time = now() where id = ?";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新会话状态失败", e);
        }
    }

    public void touch(long sessionId) {
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement("update chat_session set update_time = now() where id = ?")) {
            ps.setLong(1, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("更新会话时间失败", e);
        }
    }

    public List<ChatSession> listByUser(long userId) {
        String sql = "select s.*, u.real_name from chat_session s left join sys_user u on u.id = s.user_id "
                + "where s.user_id = ? order by s.id desc limit 50";
        return querySessions(sql, userId);
    }

    public List<ChatSession> listAll() {
        String sql = "select s.*, u.real_name from chat_session s left join sys_user u on u.id = s.user_id "
                + "order by s.id desc limit 100";
        return querySessions(sql, null);
    }

    private List<ChatSession> querySessions(String sql, Long userId) {
        List<ChatSession> list = new ArrayList<ChatSession>();
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId != null) {
                ps.setLong(1, userId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapSession(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询会话列表失败", e);
        }
        return list;
    }

    private ChatSession mapSession(ResultSet rs) throws SQLException {
        ChatSession s = new ChatSession();
        s.setId(rs.getLong("id"));
        s.setUserId(rs.getLong("user_id"));
        s.setTitle(rs.getString("title"));
        s.setStatus(rs.getString("status"));
        s.setCreateTime(rs.getString("create_time"));
        s.setUpdateTime(rs.getString("update_time"));
        try {
            s.setUserName(rs.getString("real_name"));
        } catch (SQLException ignore) {
            // 没 join 用户表时没有这一列
        }
        return s;
    }

    // ---------------- 消息 ----------------

    public long insertMessage(long sessionId, String role, String content, String source) {
        String sql = "insert into chat_message(session_id, role, content, source) values(?,?,?,?)";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, sessionId);
            ps.setString(2, role);
            ps.setString(3, content);
            ps.setString(4, source);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("保存消息失败", e);
        }
    }

    public ChatMessage findMessage(long id) {
        String sql = "select * from chat_message where id = ?";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapMessage(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询消息失败", e);
        }
    }

    public List<ChatMessage> listMessages(long sessionId) {
        String sql = "select * from chat_message where session_id = ? order by id asc";
        return queryMessages(sql, sessionId, 0);
    }

    /** 取最近 N 条，作为大模型的上下文窗口。 */
    public List<ChatMessage> recentMessages(long sessionId, int limit) {
        String sql = "select * from (select * from chat_message where session_id = ? order by id desc limit ?) t "
                + "order by t.id asc";
        List<ChatMessage> list = queryMessages(sql, sessionId, limit);
        return list;
    }

    private List<ChatMessage> queryMessages(String sql, long sessionId, int limit) {
        List<ChatMessage> list = new ArrayList<ChatMessage>();
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            if (limit > 0) {
                ps.setInt(2, limit);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapMessage(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询消息失败", e);
        }
        return list;
    }

    private ChatMessage mapMessage(ResultSet rs) throws SQLException {
        ChatMessage m = new ChatMessage();
        m.setId(rs.getLong("id"));
        m.setSessionId(rs.getLong("session_id"));
        m.setRole(rs.getString("role"));
        m.setContent(rs.getString("content"));
        m.setSource(rs.getString("source"));
        m.setCreateTime(rs.getString("create_time"));
        return m;
    }

    // ---------------- 统计 ----------------

    public Map<String, Object> stats() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        String sql = "select "
                + "(select count(*) from chat_session) as sessions, "
                + "(select count(*) from chat_message) as messages, "
                + "(select count(*) from chat_message where role = 'user') as user_messages, "
                + "(select count(*) from handoff_ticket) as tickets, "
                + "(select count(*) from handoff_ticket where status = 'WAIT') as waiting, "
                + "(select count(*) from kb_document) as docs, "
                + "(select count(*) from kb_chunk) as chunks, "
                + "(select count(*) from tool_call_log) as tools";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                m.put("sessions", rs.getInt("sessions"));
                m.put("messages", rs.getInt("messages"));
                m.put("userMessages", rs.getInt("user_messages"));
                m.put("tickets", rs.getInt("tickets"));
                m.put("waiting", rs.getInt("waiting"));
                m.put("docs", rs.getInt("docs"));
                m.put("chunks", rs.getInt("chunks"));
                m.put("tools", rs.getInt("tools"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计失败", e);
        }
        // 转人工率：有过工单的会话 / 会话总数
        int sessions = ((Number) m.get("sessions")).intValue();
        int tickets = ((Number) m.get("tickets")).intValue();
        m.put("handoffRate", sessions == 0 ? "0%" : (Math.round(tickets * 1000.0 / sessions) / 10.0) + "%");
        return m;
    }

    /** 最近的工具调用记录，看板里展示，证明"工具调用"这条链路真的跑通了。 */
    public List<Map<String, Object>> recentTools(int limit) {
        String sql = "select id, session_id, tool_name, params, cost_ms, create_time from tool_call_log "
                + "order by id desc limit ?";
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<String, Object>();
                    m.put("id", rs.getLong("id"));
                    m.put("sessionId", rs.getLong("session_id"));
                    m.put("toolName", rs.getString("tool_name"));
                    m.put("params", rs.getString("params"));
                    m.put("costMs", rs.getLong("cost_ms"));
                    m.put("createTime", rs.getString("create_time"));
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询工具日志失败", e);
        }
        return list;
    }

    public List<ChatMessage> emptyList() {
        return Collections.emptyList();
    }
}