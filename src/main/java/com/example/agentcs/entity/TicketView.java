package com.example.agentcs.entity;

/**
 * 工单的页面视图对象（VO）。
 * 工单表只存 user_id / agent_id，页面上要显示姓名，所以用 join 一次查出来。
 */
public class TicketView {

    private Long id;
    private Long sessionId;
    private Long userId;
    private String userName;
    private String reason;
    private String status;
    private Long agentId;
    private String agentName;
    private String createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getAgentId() {
        return agentId;
    }

    public void setAgentId(Long agentId) {
        this.agentId = agentId;
    }

    public String getAgentName() {
        return agentName;
    }

    public void setAgentName(String agentName) {
        this.agentName = agentName;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getStatusText() {
        if ("WAIT".equals(status)) {
            return "待接单";
        }
        if ("DOING".equals(status)) {
            return "处理中";
        }
        return "已完成";
    }
}