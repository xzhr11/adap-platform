package com.adap.dto;

import lombok.Data;

/**
 * 自然语言问数请求
 */
@Data
public class AiAskForm {

    /** 用户问题，例如「最近 7 天高风险预警有多少条」 */
    private String question;
}
