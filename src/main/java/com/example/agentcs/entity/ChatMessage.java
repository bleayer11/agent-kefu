package com.example.agentcs.entity;

/** 消息：对应 chat_message 表。role 决定页面气泡的左右和头像。 */
public class ChatMessage {

    private Long id;
    private Long sessionId;
    private String role;
    private String content;
    private String source;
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

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getRoleText() {
        if ("user".equals(role)) {
            return "用户";
        }
        if ("agent".equals(role)) {
            return "人工客服";
        }
        return "AI 客服";
    }
}