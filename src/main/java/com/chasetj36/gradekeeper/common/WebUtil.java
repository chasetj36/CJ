package com.chasetj36.gradekeeper.common;

import com.google.gson.JsonSyntaxException;

import javax.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.io.IOException;

/**
 * 请求侧的通用小工具。
 */
public final class WebUtil {

    /** 请求体上限，防止有人拿超大 JSON 把内存撑爆 */
    private static final int MAX_BODY_CHARS = 64 * 1024;

    private WebUtil() {
    }

    /**
     * 把请求体按 JSON 反序列化成指定类型。
     *
     * @return 请求体为空时返回 null，由调用方决定是否算参数缺失
     * @throws ApiException 请求体不是合法 JSON 时抛 400
     */
    public static <T> T readJson(HttpServletRequest req, Class<T> type) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            char[] buf = new char[1024];
            int n;
            while ((n = reader.read(buf)) != -1) {
                sb.append(buf, 0, n);
                if (sb.length() > MAX_BODY_CHARS) {
                    throw ApiException.badRequest("请求体过大");
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("读取请求体失败", e);
        }
        if (sb.length() == 0) {
            return null;
        }
        try {
            return JsonUtil.fromJson(sb.toString(), type);
        } catch (JsonSyntaxException e) {
            throw ApiException.badRequest("请求格式不正确");
        }
    }

    /**
     * 去掉首尾空白，空串一律当作 null。
     */
    public static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
