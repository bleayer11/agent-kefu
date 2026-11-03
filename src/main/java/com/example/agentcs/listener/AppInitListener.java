package com.example.agentcs.listener;

import com.example.agentcs.util.Db;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

/**
 * 应用启动/停止监听器。
 * 连接池和建表放在这里，等价于 Spring Boot 里的"启动自动配置"，
 * 但这里每一步都要自己写 —— 这就是"原生 JavaEE"最真实的样子。
 */
@WebListener
public class AppInitListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            Db.init();
            sce.getServletContext().log("[AppInit] 智能客服系统初始化完成");
        } catch (Throwable t) {
            // 不让整个应用起不来：把错误存进 ServletContext，登录页会显示出来
            String msg = t.getMessage();
            Throwable cause = t.getCause();
            if (cause != null && cause.getMessage() != null) {
                msg = msg + " → " + cause.getMessage();
            }
            sce.getServletContext().setAttribute("dbError", msg);
            sce.getServletContext().log("[AppInit] 初始化失败", t);
            System.err.println("[AppInit] 初始化失败: " + msg);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        Db.close();
    }
}