package com.example.agentcs.agent;

import com.example.agentcs.dao.ToolLogDao;

/**
 * 工具注册表 —— 智能体"会动手"的部分。
 * <p>
 * 这里用关键词规则判断该调哪个工具，工具本身返回的是模拟数据（作业里没有真实订单系统）。
 * 真实项目里这一层换成大模型的 function calling / MCP 工具描述，下面这些工具方法
 * 可以原样保留，只是"决定调哪个"从 if 判断变成模型输出。
 */
public class ToolRegistry {

    /** 一次工具调用的结果。 */
    public static class ToolResult {
        private String name;
        private String params;
        private String result;
        private long costMs;

        public String getName() {
            return name;
        }

        public String getParams() {
            return params;
        }

        public String getResult() {
            return result;
        }

        public long getCostMs() {
            return costMs;
        }
    }

    private ToolRegistry() {
    }

    /**
     * 根据用户这句话决定调哪个工具，不需要工具时返回 null。
     * 每次真实调用都会写一条 tool_call_log，方便看在板上看到调用量。
     */
    public static ToolResult tryInvoke(long sessionId, String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        long start = System.currentTimeMillis();
        String name;
        String params;
        String result;

        if (has(text, "订单", "物流", "快递", "发货", "到货", "签收", "单号")) {
            name = "query_order";
            params = "{\"orderNo\":\"SN20261103001\"}";
            result = "订单 SN20261103001 已于 11-02 18:20 发出，承运商顺丰，运单号 SF1234567890，"
                    + "当前在【杭州转运中心】，预计明天 18:00 前送达。";
        } else if (has(text, "积分", "会员", "等级", "权益", "升级")) {
            name = "query_member";
            params = "{\"userId\":\"10086\"}";
            result = "你当前是【银卡会员】，可用积分 2860，等级累计消费 3280 元，"
                    + "再消费 1720 元可升级为金卡会员（积分倍率 1.2 倍）。";
        } else if (has(text, "发票", "开票", "税号", "抬头")) {
            name = "query_invoice";
            params = "{\"orderNo\":\"SN20261103001\"}";
            result = "该订单可开具电子普通发票，抬头与税号请在订单详情页填写，"
                    + "发货后 3 个工作日内发送到预留邮箱。";
        } else if (has(text, "退款", "退货", "退钱", "换货")) {
            name = "query_refund";
            params = "{\"orderNo\":\"SN20261103001\"}";
            result = "该订单在 7 天无理由退换期内（剩余 4 天），退货申请已具备条件，"
                    + "可在订单详情页提交，审核通过后会生成退货地址。";
        } else {
            return null;
        }

        ToolResult r = new ToolResult();
        r.name = name;
        r.params = params;
        r.result = result;
        r.costMs = System.currentTimeMillis() - start;

        ToolLogDao.I.insert(sessionId, name, params, result, r.costMs);
        return r;
    }

    private static boolean has(String text, String... keywords) {
        for (String k : keywords) {
            if (text.contains(k)) {
                return true;
            }
        }
        return false;
    }
}