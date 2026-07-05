package com.example.volunteer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * DeepSeek AI 客户端服务
 * 封装对 DeepSeek Chat API 的 HTTP 调用，提供文本对话和 JSON 对象返回两种模式。
 * AI 不可用时所有方法返回 Optional.empty()，调用方自行降级处理。
 */
@Service
public class DeepSeekClient {
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${ai.deepseek.enabled:true}")
    private boolean enabled;

    @Value("${ai.deepseek.api-key:}")
    private String apiKey;

    @Value("${ai.deepseek.base-url:https://api.deepseek.com/chat/completions}")
    private String baseUrl;

    @Value("${ai.deepseek.model:deepseek-chat}")
    private String model;

    /**
     * 检查 AI 服务是否可用（已启用且 API Key 已配置）。
     * @return true 表示可用
     */
    public boolean available() {
        return enabled && StringUtils.hasText(apiKey);
    }

    /**
     * 调用 DeepSeek Chat API 进行文本对话。
     * @param systemPrompt 系统提示词（定义 AI 角色和行为约束）
     * @param userPrompt   用户输入内容
     * @return AI 回复文本，不可用时返回 Optional.empty()
     */
    public Optional<String> chat(String systemPrompt, String userPrompt) {
        if (!available()) return Optional.empty();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", model);
            body.put("temperature", 0.4);
            body.put("stream", false);
            body.put("messages", Arrays.asList(
                    message("system", systemPrompt),
                    message("user", userPrompt)
            ));

            String response = restTemplate.postForObject(baseUrl, new HttpEntity<>(body, headers), String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (content.isMissingNode() || !StringUtils.hasText(content.asText())) return Optional.empty();
            return Optional.of(content.asText().trim());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /**
     * 调用 AI 并解析返回的 JSON 对象（自动提取和反序列化）。
     * @param systemPrompt 系统提示词
     * @param userPrompt   用户输入内容
     * @return 解析后的 Map，不可用或解析失败返回 Optional.empty()
     */
    @SuppressWarnings("unchecked")
    public Optional<Map<String, Object>> chatJsonObject(String systemPrompt, String userPrompt) {
        Optional<String> text = chat(systemPrompt, userPrompt);
        if (!text.isPresent()) return Optional.empty();
        try {
            String json = extractJsonObject(text.get());
            return Optional.of(objectMapper.readValue(json, LinkedHashMap.class));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /**
     * 构建 API 消息格式 {"role":"...", "content":"..."}。
     * @param role    角色（system/user/assistant）
     * @param content 消息内容
     * @return 消息 Map
     */
    private Map<String, String> message(String role, String content) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("role", role);
        m.put("content", content);
        return m;
    }

    /**
     * 从 AI 返回文本中提取 JSON 对象字符串。
     * 处理 markdown 代码块包裹和多余的前后缀文本。
     * @param text AI 原始返回文本
     * @return 纯 JSON 字符串（从 { 到 }）
     */
    private String extractJsonObject(String text) {
        String value = text.trim();
        if (value.startsWith("```")) {
            value = value.replaceFirst("^```(?:json)?", "").replaceFirst("```$", "").trim();
        }
        int start = value.indexOf('{');
        int end = value.lastIndexOf('}');
        if (start >= 0 && end > start) return value.substring(start, end + 1);
        return value;
    }
}
