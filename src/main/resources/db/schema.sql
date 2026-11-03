-- ============================================================
-- 15A Agent 智能客服 Web 系统 —— 建表脚本（MySQL 8 / 5.7 通用）
-- 首次启动会由 Db.init() 自动执行，一般不需要手工导入
-- ============================================================

-- 用户表：三种角色 USER（普通用户）/ AGENT（人工客服）/ ADMIN（管理员）
CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL,
    password    VARCHAR(200) NOT NULL COMMENT 'PBKDF2 加盐哈希后的密码',
    real_name   VARCHAR(50),
    role        VARCHAR(20)  NOT NULL DEFAULT 'USER',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '用户';

-- 知识库文档
CREATE TABLE IF NOT EXISTS kb_document (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    title       VARCHAR(200) NOT NULL,
    category    VARCHAR(50),
    file_name   VARCHAR(200),
    content     MEDIUMTEXT,
    chunk_count INT          NOT NULL DEFAULT 0,
    uploader_id BIGINT,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '知识库文档';

-- 知识库切片：RAG 检索的最小单位
CREATE TABLE IF NOT EXISTS kb_chunk (
    id      BIGINT PRIMARY KEY AUTO_INCREMENT,
    doc_id  BIGINT NOT NULL,
    seq     INT    NOT NULL,
    content TEXT   NOT NULL,
    KEY idx_doc (doc_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '知识库切片';

-- 会话：一个用户一条会话，status 表示会话处在哪个阶段
CREATE TABLE IF NOT EXISTS chat_session (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT      NOT NULL,
    title       VARCHAR(200),
    status      VARCHAR(20) NOT NULL DEFAULT 'AI' COMMENT 'AI / WAIT_HUMAN / HUMAN / CLOSED',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user (user_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '会话';

-- 消息：role 取 user / assistant / agent
CREATE TABLE IF NOT EXISTS chat_message (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id  BIGINT      NOT NULL,
    role        VARCHAR(20) NOT NULL COMMENT 'user / assistant / agent',
    content     MEDIUMTEXT  NOT NULL,
    source      VARCHAR(20) DEFAULT 'mock' COMMENT 'mock / llm / human',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_session (session_id, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '消息';

-- 转人工工单
CREATE TABLE IF NOT EXISTS handoff_ticket (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id  BIGINT       NOT NULL,
    user_id     BIGINT       NOT NULL,
    reason      VARCHAR(200),
    status      VARCHAR(20)  NOT NULL DEFAULT 'WAIT' COMMENT 'WAIT / DOING / DONE',
    agent_id    BIGINT,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accept_time DATETIME,
    close_time  DATETIME,
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '转人工工单';

-- 工具调用日志：答辩时演示"智能体真的调了工具"的证据
CREATE TABLE IF NOT EXISTS tool_call_log (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id  BIGINT,
    tool_name   VARCHAR(50),
    params      VARCHAR(500),
    result      VARCHAR(1000),
    cost_ms     BIGINT,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_session (session_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '工具调用日志';