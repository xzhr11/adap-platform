package com.adap.controller;

import com.adap.common.Result;
import com.adap.common.UserContext;
import com.adap.dto.AiAskForm;
import com.adap.dto.AiAskReply;
import com.adap.dto.AiRecommendVO;
import com.adap.dto.AiSuggestionVO;
import com.adap.dto.ForecastVO;
import com.adap.service.AiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 智能能力接口：预警处置建议、自然语言问数、个性化推荐、趋势预测
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    /** 为一条预警生成处置建议 */
    @PostMapping("/warnings/{id}/suggest")
    public Result<AiSuggestionVO> suggest(@PathVariable Long id) {
        return Result.ok(aiService.suggest(id, UserContext.require()));
    }

    /** 自然语言问数 */
    @PostMapping("/ask")
    public Result<AiAskReply> ask(@RequestBody AiAskForm form) {
        return Result.ok(aiService.ask(form == null ? null : form.getQuestion(), UserContext.require()));
    }

    /** 个性化推荐 */
    @GetMapping("/recommend")
    public Result<AiRecommendVO> recommend() {
        return Result.ok(aiService.recommend(UserContext.require()));
    }

    /** 预警量趋势预测 */
    @GetMapping("/forecast")
    public Result<ForecastVO> forecast(@RequestParam(defaultValue = "7") int days) {
        return Result.ok(aiService.forecast(days, UserContext.require()));
    }
}
