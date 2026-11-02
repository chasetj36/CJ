package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.db.DBUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 骨架自检接口：GET /api/ping
 *
 * <p>一次请求同时验证五件事，任何一件不通都能立刻看出来：
 * <ol>
 *   <li>Servlet 容器工作正常（能进到本方法）</li>
 *   <li>Gson 序列化正常（有 JSON 返回）</li>
 *   <li>UTF-8 响应编码正常（message 中文字段不乱码）</li>
 *   <li>连接池能连上 MySQL（返回版本号）</li>
 *   <li>连的是正确的库（返回库名与表数量）</li>
 * </ol>
 */
@WebServlet(name = "pingServlet", urlPatterns = "/api/ping")
public class PingServlet extends HttpServlet {

    private static final String SQL_INFO =
            "SELECT VERSION() AS server_version, DATABASE() AS db_name, "
                    + "@@character_set_server AS server_charset, @@time_zone AS server_time_zone";

    private static final String SQL_TABLE_COUNT =
            "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long startedAt = System.currentTimeMillis();
        Map<String, Object> data = new LinkedHashMap<>();

        try (Connection conn = DBUtil.getConnection()) {

            data.put("jdbcUrl", conn.getMetaData().getURL());
            data.put("driver", conn.getMetaData().getDriverName() + " "
                    + conn.getMetaData().getDriverVersion());

            try (PreparedStatement ps = conn.prepareStatement(SQL_INFO);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    data.put("serverVersion", rs.getString("server_version"));
                    data.put("database", rs.getString("db_name"));
                    data.put("serverCharset", rs.getString("server_charset"));
                    data.put("serverTimeZone", rs.getString("server_time_zone"));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(SQL_TABLE_COUNT);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    data.put("tableCount", rs.getInt(1));
                }
            }

            data.put("charsetProbe", "中文编码正常");
            data.put("serverTime", LocalDateTime.now());
            data.put("elapsedMs", System.currentTimeMillis() - startedAt);

            JsonUtil.write(resp, ApiResult.ok("骨架自检通过", data));

        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            JsonUtil.write(resp, ApiResult.fail("数据库连接失败：" + e.getMessage()));
            getServletContext().log("ping 失败", e);
        }
    }
}
