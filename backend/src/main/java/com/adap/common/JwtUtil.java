package com.adap.common;

import com.fasterxml.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * 轻量 JWT 工具（HS256），不额外引入第三方依赖。
 * 结构：base64Url(header).base64Url(payload).base64Url(signature)
 */
public class JwtUtil {

    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private JwtUtil() {
    }

    public static String sign(Long userId, String username, String role, String secret, long expireSeconds) {
        long exp = System.currentTimeMillis() / 1000 + expireSeconds;
        Map<String, Object> payload = new HashMap<>();
        payload.put("uid", userId);
        payload.put("username", username);
        payload.put("role", role);
        payload.put("exp", exp);
        try {
            String head = ENCODER.encodeToString(HEADER.getBytes(StandardCharsets.UTF_8));
            String body = ENCODER.encodeToString(MAPPER.writeValueAsBytes(payload));
            String content = head + "." + body;
            String sign = hmac(content, secret);
            return content + "." + sign;
        } catch (Exception e) {
            throw new BizException(500, "令牌生成失败");
        }
    }

    /**
     * 校验令牌并返回 payload；校验失败返回 null
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parse(String token, String secret) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        String content = parts[0] + "." + parts[1];
        if (!hmac(content, secret).equals(parts[2])) {
            return null;
        }
        try {
            Map<String, Object> payload = MAPPER.readValue(DECODER.decode(parts[1]), Map.class);
            long exp = ((Number) payload.getOrDefault("exp", 0)).longValue();
            if (exp * 1000 < System.currentTimeMillis()) {
                return null;
            }
            return payload;
        } catch (Exception e) {
            return null;
        }
    }

    private static String hmac(String content, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return ENCODER.encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new BizException(500, "签名计算失败");
        }
    }
}
