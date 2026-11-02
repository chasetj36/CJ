package com.chasetj36.gradekeeper.common;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * JSON 序列化与响应输出。
 *
 * <p>Gson 默认不认识 {@code java.time} 系列，直接序列化会在 Java 17 上
 * 因模块访问限制抛 InaccessibleObjectException。这里统一注册适配器，
 * 时间一律输出成 {@code yyyy-MM-dd HH:mm:ss}，与数据库 DATETIME 的观感一致。
 */
public final class JsonUtil {

    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static final Gson GSON = new GsonBuilder()
            // null 也要输出，前端才能明确区分「字段没有」和「字段为 null」
            .serializeNulls()
            // 不把中文和斜杠转义成 Unicode 码点，日志和调试更直观
            .disableHtmlEscaping()
            // 开发期缩进输出，浏览器直接看即可；生产可关闭以减小体积
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, new JsonSerializer<LocalDateTime>() {
                @Override
                public JsonElement serialize(LocalDateTime src, Type type, JsonSerializationContext ctx) {
                    return src == null ? JsonNull.INSTANCE : new JsonPrimitive(src.format(DATE_TIME));
                }
            })
            .registerTypeAdapter(LocalDate.class, new JsonSerializer<LocalDate>() {
                @Override
                public JsonElement serialize(LocalDate src, Type type, JsonSerializationContext ctx) {
                    return src == null ? JsonNull.INSTANCE : new JsonPrimitive(src.format(DATE));
                }
            })
            .registerTypeAdapter(LocalTime.class, new JsonSerializer<LocalTime>() {
                @Override
                public JsonElement serialize(LocalTime src, Type type, JsonSerializationContext ctx) {
                    return src == null ? JsonNull.INSTANCE : new JsonPrimitive(src.format(TIME));
                }
            })
            .create();

    private JsonUtil() {
    }

    public static String toJson(Object value) {
        return GSON.toJson(value);
    }

    public static <T> T fromJson(String json, Class<T> type) {
        return GSON.fromJson(json, type);
    }

    /**
     * 以 200 输出一个统一响应。
     */
    public static void write(HttpServletResponse resp, ApiResult<?> body) throws IOException {
        write(resp, HttpServletResponse.SC_OK, body);
    }

    /**
     * 指定状态码输出。
     */
    public static void write(HttpServletResponse resp, int status, ApiResult<?> body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        try (PrintWriter out = resp.getWriter()) {
            out.print(GSON.toJson(body));
        }
    }

    /**
     * 序列化单个对象并直接写入，供将来返回列表等非包装场景使用。
     */
    public static void writeRaw(HttpServletResponse resp, Object value) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        try (PrintWriter out = resp.getWriter()) {
            out.print(GSON.toJson(value));
        }
    }
}
