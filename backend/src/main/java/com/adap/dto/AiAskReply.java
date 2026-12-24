package com.adap.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 问数回答：answer 是给用户看的一句话，basis 是这次回答用到的真实数据，便于核对。
 */
@Data
public class AiAskReply {

    private String question;
    private String answer;
    /** 生成方式：llm（大模型）/ rule（规则兜底） */
    private String engine;
    /** 实际使用的模型名，前端展示用；规则兜底时为 null */
    private String model;
    /** 数据依据，全部来自数据库统计，不由模型编造 */
    private List<StatItem> basis = new ArrayList<>();
}
