package com.example.agentcs.entity;

/** 知识库文档：对应 kb_document 表。 */
public class KbDocument {

    private Long id;
    private String title;
    private String category;
    private String fileName;
    private String content;
    private int chunkCount;
    private Long uploaderId;
    private String createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public void setChunkCount(int chunkCount) {
        this.chunkCount = chunkCount;
    }

    public Long getUploaderId() {
        return uploaderId;
    }

    public void setUploaderId(Long uploaderId) {
        this.uploaderId = uploaderId;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    /** 列表页只显示摘要，完整内容太长。 */
    public String getSummary() {
        if (content == null) {
            return "";
        }
        String s = content.replace("\n", " ");
        return s.length() > 60 ? s.substring(0, 60) + "…" : s;
    }
}