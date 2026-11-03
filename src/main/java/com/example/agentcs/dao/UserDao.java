package com.example.agentcs.dao;

import com.example.agentcs.entity.User;
import com.example.agentcs.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** 用户 DAO：纯 JDBC + PreparedStatement，防止 SQL 注入。 */
public class UserDao {

    public static final UserDao I = new UserDao();

    public User findByUsername(String username) {
        String sql = "select id, username, password, real_name, role, create_time from sys_user where username = ?";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询用户失败", e);
        }
    }

    public User findById(long id) {
        String sql = "select id, username, password, real_name, role, create_time from sys_user where id = ?";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询用户失败", e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setPassword(rs.getString("password"));
        u.setRealName(rs.getString("real_name"));
        u.setRole(rs.getString("role"));
        u.setCreateTime(rs.getString("create_time"));
        return u;
    }
}