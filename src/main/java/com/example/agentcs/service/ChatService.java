package com.example.agentcs.service;

import com.example.agentcs.dao.ChatDao;
import com.example.agentcs.entity.ChatMessage;
import com.example.agentcs.entity.ChatSession;

import java.util.List;

/** 会话业务：保证"一个用户同一时间只有一条进行中的会话"。 */
public class ChatService {

    /** 取当前会话，没有就新建。 */
    public static ChatSession ensureSession(long userId) {
        ChatSession s = ChatDao.I.findOpen(userId);
        if (s == null) {
            ChatDao.I.createSession(userId, "在线咨询");
            s = ChatDao.I.findOpen(userId);
        }
        return s;
    }

    /** 结束当前会话并开一条新的。 */
    public static ChatSession reset(long userId) {
        ChatSession s = ChatDao.I.findOpen(userId);
        if (s != null) {
            ChatDao.I.updateStatus(s.getId(), ChatSession.CLOSED);
        }
        ChatDao.I.createSession(userId, "在线咨询");
        return ChatDao.I.findOpen(userId);
    }

    public static long save(long sessionId, String role, String content, String source) {
        long id = ChatDao.I.insertMessage(sessionId, role, content, source);
        ChatDao.I.touch(sessionId);
        return id;
    }

    public static List<ChatMessage> history(long sessionId) {
        return ChatDao.I.listMessages(sessionId);
    }
}