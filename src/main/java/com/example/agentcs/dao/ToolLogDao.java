package com.example.agentcs.dao;

import com.example.agentcs.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** 工具调用日志 DAO。 */
public class ToolLogDao {

    public static final ToolLogDao I = new ToolLogDao();

    public void insert(long sessionId, String toolName, String params, String result, long costMs) {
        String sql = "insert into tool_call_log(session_id, tool_name, params, result, cost_ms) values(?,?,?,?,?)";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            ps.setString(2, toolName);
            ps.setString(3, params);
            ps.setString(4, result);
            ps.setLong(5, costMs);
            ps.executeUpdate();
        } catch (SQLException e) {
            // 日志写失败不应影响主流程，这里只打印
            System.err.println("[ToolLog] 写入失败: " + e.getMessage());
        }
    }
}