package com.example.agentcs.dao;

import com.example.agentcs.entity.HandoffTicket;
import com.example.agentcs.entity.TicketView;
import com.example.agentcs.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** 转人工工单 DAO。 */
public class HandoffDao {

    public static final HandoffDao I = new HandoffDao();

    public long insert(long sessionId, long userId, String reason) {
        String sql = "insert into handoff_ticket(session_id, user_id, reason, status) values(?,?,?,'WAIT')";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, sessionId);
            ps.setLong(2, userId);
            ps.setString(3, reason);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("创建工单失败", e);
        }
    }

    public HandoffTicket find(long id) {
        String sql = "select * from handoff_ticket where id = ?";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                HandoffTicket t = new HandoffTicket();
                t.setId(rs.getLong("id"));
                t.setSessionId(rs.getLong("session_id"));
                t.setUserId(rs.getLong("user_id"));
                t.setReason(rs.getString("reason"));
                t.setStatus(rs.getString("status"));
                t.setAgentId((Long) rs.getObject("agent_id"));
                t.setCreateTime(rs.getString("create_time"));
                t.setAcceptTime(rs.getString("accept_time"));
                t.setCloseTime(rs.getString("close_time"));
                return t;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询工单失败", e);
        }
    }

    public void accept(long id, long agentId) {
        String sql = "update handoff_ticket set status = 'DOING', agent_id = ?, accept_time = now() where id = ?";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, agentId);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("接单失败", e);
        }
    }

    public void close(long id) {
        String sql = "update handoff_ticket set status = 'DONE', close_time = now() where id = ?";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("关闭工单失败", e);
        }
    }

    /** 工单列表（带用户姓名、客服姓名），status 传 null 表示全部。 */
    public List<TicketView> listViews(String status) {
        String sql = "select t.id, t.session_id, t.user_id, t.reason, t.status, t.agent_id, t.create_time, "
                + "u.real_name as user_name, a.real_name as agent_name "
                + "from handoff_ticket t "
                + "left join sys_user u on u.id = t.user_id "
                + "left join sys_user a on a.id = t.agent_id "
                + (status == null ? "" : "where t.status = ? ")
                + "order by t.id desc limit 100";
        List<TicketView> list = new ArrayList<TicketView>();
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (status != null) {
                ps.setString(1, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TicketView v = new TicketView();
                    v.setId(rs.getLong("id"));
                    v.setSessionId(rs.getLong("session_id"));
                    v.setUserId(rs.getLong("user_id"));
                    v.setReason(rs.getString("reason"));
                    v.setStatus(rs.getString("status"));
                    v.setAgentId((Long) rs.getObject("agent_id"));
                    v.setCreateTime(rs.getString("create_time"));
                    v.setUserName(rs.getString("user_name"));
                    v.setAgentName(rs.getString("agent_name"));
                    list.add(v);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询工单列表失败", e);
        }
        return list;
    }

    /** 该会话是否已有未关闭的工单，避免用户狂点"转人工"生成一堆重复工单。 */
    public HandoffTicket findOpenBySession(long sessionId) {
        String sql = "select * from handoff_ticket where session_id = ? and status <> 'DONE' "
                + "order by id desc limit 1";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                HandoffTicket t = new HandoffTicket();
                t.setId(rs.getLong("id"));
                t.setSessionId(rs.getLong("session_id"));
                t.setStatus(rs.getString("status"));
                return t;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询工单失败", e);
        }
    }
}