package com.example.agentcs.entity;

/** 会话：对应 chat_session 表。status 是整条业务链的状态机。 */
public class ChatSession {

    public static final String AI = "AI";
    public static final String WAIT_HUMAN = "WAIT_HUMAN";
    public static final String HUMAN = "HUMAN";
    public static final String CLOSED = "CLOSED";

    private Long id;
    private Long userId;
    private String userName;
    private String title;
    private String status;
    private String createTime;
    private String updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }

    public String getStatusText() {
        if (WAIT_HUMAN.equals(status)) {
            return "等待人工";
        }
        if (HUMAN.equals(status)) {
            return "人工处理中";
        }
        if (CLOSED.equals(status)) {
            return "已结束";
        }
        return "AI 接待中";
    }
}