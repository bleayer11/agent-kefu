package com.example.agentcs.entity;

import java.io.Serializable;

/** 用户：对应 sys_user 表，登录后整个对象会放进 HttpSession。 */
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String username;
    private String password;
    private String realName;
    private String role;
    private String createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    /** 页面显示用的中文角色名。 */
    public String getRoleText() {
        if ("ADMIN".equals(role)) {
            return "管理员";
        }
        if ("AGENT".equals(role)) {
            return "人工客服";
        }
        return "普通用户";
    }
}