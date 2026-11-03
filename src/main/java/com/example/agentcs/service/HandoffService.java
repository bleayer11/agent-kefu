package com.example.agentcs.service;

import com.example.agentcs.dao.ChatDao;
import com.example.agentcs.dao.HandoffDao;
import com.example.agentcs.entity.ChatSession;
import com.example.agentcs.entity.HandoffTicket;

/**
 * 转人工业务（agent 里的 handoff 环节）。
 * 会话状态机：AI → WAIT_HUMAN → HUMAN → CLOSED。
 */
public class HandoffService {

    /**
     * 用户点"转人工"。
     * 如果已经有未关闭的工单就直接返回它，避免用户连点生成一堆重复工单。
     */
    public static long request(long sessionId, long userId, String reason) {
        HandoffTicket open = HandoffDao.I.findOpenBySession(sessionId);
        if (open != null) {
            ChatDao.I.updateStatus(sessionId, ChatSession.WAIT_HUMAN);
            return open.getId();
        }
        long id = HandoffDao.I.insert(sessionId, userId, reason);
        ChatDao.I.updateStatus(sessionId, ChatSession.WAIT_HUMAN);
        return id;
    }

    /** 客服接单：工单进入 DOING，会话进入 HUMAN。 */
    public static void accept(long ticketId, long agentId) {
        HandoffTicket t = HandoffDao.I.find(ticketId);
        if (t == null) {
            throw new IllegalArgumentException("工单不存在");
        }
        HandoffDao.I.accept(ticketId, agentId);
        ChatDao.I.updateStatus(t.getSessionId(), ChatSession.HUMAN);
    }

    /** 客服回复：消息以 role=agent 写进同一个会话，用户下拉历史就能看到。 */
    public static void reply(long ticketId, long agentId, String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("回复内容不能为空");
        }
        HandoffTicket t = HandoffDao.I.find(ticketId);
        if (t == null) {
            throw new IllegalArgumentException("工单不存在");
        }
        if (t.getAgentId() == null) {
            accept(ticketId, agentId);
        }
        ChatDao.I.insertMessage(t.getSessionId(), "agent", content.trim(), "human");
        ChatDao.I.updateStatus(t.getSessionId(), ChatSession.HUMAN);
        ChatDao.I.touch(t.getSessionId());
    }

    /** 关闭工单，会话结束。 */
    public static void close(long ticketId) {
        HandoffTicket t = HandoffDao.I.find(ticketId);
        if (t == null) {
            throw new IllegalArgumentException("工单不存在");
        }
        HandoffDao.I.close(ticketId);
        ChatDao.I.updateStatus(t.getSessionId(), ChatSession.CLOSED);
    }
}