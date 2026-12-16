package com.chasetj36.gradekeeper.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * 数据库连接工具。
 *
 * <p>连接池采用懒加载：第一次调用 {@link #getConnection()} 时才真正建池。
 * 这样做的好处是，数据库没启动时不会导致整个应用在部署阶段就崩掉，
 * 而是由具体请求捕获异常并向上返回可读的错误信息。
 */
public final class DBUtil {

    private static volatile HikariDataSource dataSource;

    private DBUtil() {
    }

    /**
     * 取一条连接。必须由调用方关闭（建议 try-with-resources）。
     */
    public static Connection getConnection() throws SQLException {
        return dataSource().getConnection();
    }

    private static HikariDataSource dataSource() {
        HikariDataSource ds = dataSource;
        if (ds == null) {
            synchronized (DBUtil.class) {
                ds = dataSource;
                if (ds == null) {
                    ds = createDataSource();
                    dataSource = ds;
                }
            }
        }
        return ds;
    }

    /** MySQL 驱动类名，集中一处便于将来换库 */
    private static final String DRIVER_CLASS = "com.mysql.cj.jdbc.Driver";

    private static HikariDataSource createDataSource() {
        // 必须显式加载驱动。
        // 原因：DriverManager 的静态初始化发生在容器启动早期，由系统类加载器完成，
        // 那个时刻 WEB-INF/lib 下的 mysql-connector-j 还没有被加载，
        // 于是 java.sql.Driver 的 SPI 自动扫描扫不到它。
        // 手动 Class.forName 会触发驱动类自身的静态块执行 registerDriver，
        // 之后再取连接才能匹配到驱动。这是 Tomcat 下最容易被忽略的一步。
        try {
            Class.forName(DRIVER_CLASS);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("找不到 MySQL 驱动 " + DRIVER_CLASS
                    + "，请确认 mysql-connector-j 已打进 WEB-INF/lib", e);
        }

        Properties props = new Properties();
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new IllegalStateException("类路径下找不到 db.properties");
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("读取 db.properties 失败", e);
        }

        Path localConfig = Path.of(System.getProperty("user.home"), ".gradekeeper", "db.properties");
        try (InputStream in = Files.newInputStream(localConfig)) {
            props.load(in);
        } catch (NoSuchFileException ignored) {
            // The bundled defaults are enough for environments without an override.
        } catch (IOException e) {
            throw new IllegalStateException("读取本机数据库配置失败：" + localConfig, e);
        }

        HikariConfig config = new HikariConfig();
        config.setDriverClassName(DRIVER_CLASS);
        config.setJdbcUrl(required(props, "db.url"));
        config.setUsername(required(props, "db.username"));
        config.setPassword(props.getProperty("db.password", ""));
        config.setMaximumPoolSize(intOf(props, "db.pool.maximumPoolSize", 10));
        config.setMinimumIdle(intOf(props, "db.pool.minimumIdle", 2));
        config.setConnectionTimeout(intOf(props, "db.pool.connectionTimeoutMs", 10_000));
        config.setPoolName("grade-keeper-pool");

        // 池建好后立刻取一条连接试连，配置写错当场抛异常，
        // 而不是等第一个业务请求时才暴露。
        config.setInitializationFailTimeout(1);

        return new HikariDataSource(config);
    }

    private static String required(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("db.properties 缺少必填项：" + key);
        }
        return value;
    }

    private static int intOf(Properties props, String key, int fallback) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("db.properties 中 " + key + " 不是整数：" + value, e);
        }
    }

    /**
     * 关闭连接池。由应用生命周期监听器在容器销毁时调用。
     */
    public static void shutdown() {
        HikariDataSource ds = dataSource;
        if (ds != null && !ds.isClosed()) {
            ds.close();
        }
        dataSource = null;
    }

    /**
     * 静默关闭 ResultSet / Statement / Connection，
     * 供 DAO 的 finally 块使用，避免三行样板代码到处复制。
     */
    public static void closeQuietly(AutoCloseable... resources) {
        if (resources == null) {
            return;
        }
        for (AutoCloseable r : resources) {
            if (r == null) {
                continue;
            }
            try {
                if (r instanceof ResultSet rs) {
                    rs.close();
                } else if (r instanceof Statement st) {
                    st.close();
                } else if (r instanceof Connection c) {
                    c.close();
                } else {
                    r.close();
                }
            } catch (Exception ignored) {
                // 关闭阶段的异常不应覆盖业务异常，直接吞掉
            }
        }
    }
}
