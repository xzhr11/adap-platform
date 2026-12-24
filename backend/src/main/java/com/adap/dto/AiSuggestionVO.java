package com.adap.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预警的 AI 处置建议
 */
@Data
public class AiSuggestionVO {

    private Long warningId;
    private String suggestion;
    /** llm / rule */
    private String engine;
    private LocalDateTime time;
    /** 命中的模型名，规则兜底时为空 */
    private String model;
}
