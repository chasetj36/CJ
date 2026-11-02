package com.chasetj36.gradekeeper.listener;

import com.chasetj36.gradekeeper.db.DBUtil;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

/**
 * 应用生命周期钩子。
 *
 * <p>只在销毁时做事：容器卸载应用（停止 Tomcat、热部署替换 war）时关掉连接池，
 * 否则 MySQL 侧会残留一批状态为 Sleep 的连接，反复部署几天后可能顶满
 * max_connections。
 */
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        sce.getServletContext().log("掌上成绩管家已启动，连接池将在首次访问时建立");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        DBUtil.shutdown();
        sce.getServletContext().log("连接池已关闭");
    }
}
