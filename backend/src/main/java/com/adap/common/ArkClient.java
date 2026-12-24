package com.adap.common;

import com.adap.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 豆包大模型客户端（火山方舟 Ark，OpenAI 兼容的 /chat/completions 接口）。
 * <p>
 * 没有配置 api-key 时 {@link #available()} 返回 false，上层改用规则模板，
 * 保证课程演示环境即使拿不到 key 也能跑通。
 */
@Component
public class ArkClient {

    private final AppProperties props;
    private final ObjectMapper mapper;
    private final HttpClient http;

    public ArkClient(AppProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /** 是否具备调用条件（填了 key 才算） */
    public boolean available() {
        String key = props.getAi().getApiKey();
        return key != null && !key.trim().isEmpty();
    }

    /** 当前使用的模型名，便于前端展示 */
    public String model() {
        return props.getAi().getModel();
    }

    /**
     * 单轮对话：system 定角色与约束，user 给业务数据，返回纯文本回答。
     *
     * @throws BizException 调用失败时抛出，由上层决定是否降级
     */
    public String chat(String system, String user) {
        if (!available()) {
            throw new BizException(503, "未配置豆包 API Key");
        }
        try {
            ObjectNode body = mapper.createObjectNode();
            body.put("model", props.getAi().getModel());
            body.put("temperature", 0.3);
            body.put("max_tokens", 900);
            ArrayNode messages = body.putArray("messages");
            messages.addObject().put("role", "system").put("content", system);
            messages.addObject().put("role", "user").put("content", user);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(props.getAi().getBaseUrl()))
                    .timeout(Duration.ofMillis(props.getAi().getTimeoutMs()))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + props.getAi().getApiKey().trim())
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = http.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() != 200) {
                throw new BizException(502, "大模型调用失败（HTTP " + response.statusCode() + "）");
            }
            JsonNode root = mapper.readTree(response.body());
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            String text = content.asText("").trim();
            if (text.isEmpty()) {
                throw new BizException(502, "大模型返回为空");
            }
            return text;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(502, "大模型调用异常：" + e.getMessage());
        }
    }
}
