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
 * 大模型客户端，走 OpenAI 兼容的 /chat/completions 接口。
 * <p>
 * 默认接智谱 GLM-4.5-Flash（免费档），换成火山方舟豆包只需改
 * {@code app.ai.base-url / api-key / model} 三个环境变量，代码不用动。
 * <p>
 * 两个针对"免费档模型"的兼容处理：
 * <ul>
 *   <li>关闭思考：GLM-4.5/4.7 Flash 默认先输出几百 token 的思考过程，
 *       不仅慢还吃掉额度，这里主动发 {@code thinking.type=disabled}，让正文直接返回；</li>
 *   <li>限流重试：免费模型有并发限制，返回 429 时退避 1.2 秒重试一次，
 *       仍失败则抛异常由上层降级为规则模板。</li>
 * </ul>
 * 没有配置 api-key 时 {@link #available()} 返回 false，上层直接走规则模板，
 * 保证没有 Key 的机器也能完整演示。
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
     * 遇到限流（HTTP 429）退避后重试一次。
     *
     * @throws BizException 调用失败时抛出，由上层决定是否降级
     */
    public String chat(String system, String user) {
        if (!available()) {
            throw new BizException(503, "未配置大模型 API Key");
        }
        BizException last = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                return requestOnce(system, user);
            } catch (BizException e) {
                last = e;
                // 只有限流值得重试，其它错误（Key 错、模型没开通）重试也没用
                if (e.getCode() != 429) {
                    break;
                }
                try {
                    Thread.sleep(1200L * (attempt + 1));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        throw last;
    }

    private String requestOnce(String system, String user) {
        try {
            ObjectNode body = mapper.createObjectNode();
            body.put("model", props.getAi().getModel());
            body.put("temperature", 0.3);
            body.put("max_tokens", 900);
            if (props.getAi().isDisableThinking()) {
                // 智谱：关闭深度思考，直接返回正文，响应从数秒降到一秒内
                body.putObject("thinking").put("type", "disabled");
            }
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

            int status = response.statusCode();
            if (status == 429) {
                throw new BizException(429, "大模型限流（HTTP 429），稍后重试");
            }
            if (status != 200) {
                throw new BizException(502, "大模型调用失败（HTTP " + status + "）：" + brief(response.body()));
            }
            JsonNode root = mapper.readTree(response.body());
            JsonNode message = root.path("choices").path(0).path("message");
            String text = message.path("content").asText("").trim();
            if (text.isEmpty()) {
                // 兜底：极少数情况下正文为空但思考内容有结论，避免直接判失败
                text = message.path("reasoning_content").asText("").trim();
            }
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

    /** 截取错误响应前 160 字，便于定位"模型未开通/额度不足"这类问题 */
    private String brief(String body) {
        if (body == null) {
            return "";
        }
        String s = body.replaceAll("\\s+", " ").trim();
        return s.length() <= 160 ? s : s.substring(0, 160) + "…";
    }
}
