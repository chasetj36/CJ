package com.chasetj36.gradekeeper.common;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 口令哈希与校验。
 *
 * <p>存储格式固定为四段，用美元符分隔：
 * <pre>pbkdf2_sha256$迭代次数$盐(Base64)$摘要(Base64)</pre>
 * 把迭代次数写进哈希串，是为了将来提高强度时不必让所有旧口令同时失效——
 * 老串继续按它自己记录的轮数校验，用户下次改密时自动升级到新轮数。
 *
 * <p>为什么不用 MD5 或 SHA256 单次摘要：这两者算得太快，显卡一秒能试上亿次，
 * 口令库一旦泄露等于明文。PBKDF2 反复迭代，把单次尝试的成本抬到毫秒级，
 * 暴力枚举的性价比就崩了。31 万轮是 OWASP 对 PBKDF2-HMAC-SHA256 的现行建议下限。
 */
public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2_sha256";
    private static final int ITERATIONS = 310_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;

    /** 用于口令策略的最小长度（BR16） */
    public static final int MIN_LENGTH = 8;

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    /**
     * 生成随机盐并哈希。每次调用盐都不同，同一口令两次哈希结果也不一样。
     */
    public static String hash(String raw) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] digest = derive(raw, salt, ITERATIONS, KEY_BITS);
        Base64.Encoder encoder = Base64.getEncoder();
        return PREFIX + "$" + ITERATIONS + "$"
                + encoder.encodeToString(salt) + "$"
                + encoder.encodeToString(digest);
    }

    /**
     * 校验明文口令是否匹配存储的哈希串。
     *
     * <p>串格式不对、算法前缀不认识、Base64 解不开，一律按不匹配处理，
     * 不抛异常——数据库里出现脏数据时应当拒绝登录，而不是让整个请求 500。
     */
    public static boolean matches(String raw, String stored) {
        if (raw == null || stored == null) {
            return false;
        }
        String[] parts = stored.split("\\$");
        if (parts.length != 4 || !PREFIX.equals(parts[0])) {
            return false;
        }

        int iterations;
        byte[] salt;
        byte[] expected;
        try {
            iterations = Integer.parseInt(parts[1]);
            salt = Base64.getDecoder().decode(parts[2]);
            expected = Base64.getDecoder().decode(parts[3]);
        } catch (IllegalArgumentException e) {
            return false;
        }
        if (iterations <= 0 || salt.length == 0 || expected.length == 0) {
            return false;
        }

        byte[] actual = derive(raw, salt, iterations, expected.length * 8);
        // 定长比较，不因为第一个字节就短路返回
        return MessageDigest.isEqual(expected, actual);
    }

    /**
     * 校验新口令是否满足 BR16 的强度要求。
     *
     * @return 不满足时返回给用户看的说明；满足时返回 null
     */
    public static String checkPolicy(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "新口令不能为空";
        }
        if (raw.length() < MIN_LENGTH) {
            return "新口令至少 " + MIN_LENGTH + " 位";
        }
        if (raw.length() > 64) {
            return "新口令不能超过 64 位";
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z') {
                hasLetter = true;
            } else if (c >= '0' && c <= '9') {
                hasDigit = true;
            }
        }
        if (!hasLetter || !hasDigit) {
            return "新口令须同时包含字母和数字";
        }
        return null;
    }

    private static byte[] derive(String raw, byte[] salt, int iterations, int keyBits) {
        char[] chars = raw.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(chars, salt, iterations, keyBits);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (Exception e) {
            // 算法名写错或密钥长度非法属于编码错误，不是用户输入问题，直接抛出去
            throw new IllegalStateException("口令哈希失败：" + ALGORITHM, e);
        } finally {
            // 及时清空内部持有明文的副本
            spec.clearPassword();
        }
    }
}
