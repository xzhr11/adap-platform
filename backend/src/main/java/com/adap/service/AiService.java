package com.adap.service;

import com.adap.common.LoginUser;
import com.adap.dto.AiAskReply;
import com.adap.dto.AiRecommendVO;
import com.adap.dto.AiSuggestionVO;
import com.adap.dto.ForecastVO;

/**
 * 智能能力入口：预警处置建议、自然语言问数、个性化推荐、趋势预测。
 * 所有能力都挂在既有业务流里，不单独做一个聊天对象。
 */
public interface AiService {

    /** 为指定预警生成处置建议，并落库到 warning_record.ai_suggestion */
    AiSuggestionVO suggest(Long warningId, LoginUser user);

    /** 自然语言问数：先把问题解析成指标，再查库统计，最后组织成一句话 */
    AiAskReply ask(String question, LoginUser user);

    /** 按当前登录人的最近行为给出推荐 */
    AiRecommendVO recommend(LoginUser user);

    /** 未来若干天的预警量预测 */
    ForecastVO forecast(int days, LoginUser user);
}
