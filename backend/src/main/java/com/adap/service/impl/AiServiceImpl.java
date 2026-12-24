package com.adap.service.impl;

import com.adap.common.ArkClient;
import com.adap.common.BizException;
import com.adap.common.DateUtil;
import com.adap.common.LoginUser;
import com.adap.dto.AiAskReply;
import com.adap.dto.AiRecommendVO;
import com.adap.dto.AiSuggestionVO;
import com.adap.dto.ForecastVO;
import com.adap.dto.StatItem;
import com.adap.entity.DetectionTask;
import com.adap.entity.WarningRecord;
import com.adap.mapper.DetectionTaskMapper;
import com.adap.mapper.WarningMapper;
import com.adap.service.AiService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 智能能力实现。
 * <p>
 * 设计上把「模型负责理解与表达、数据只从数据库来」作为硬约束：
 * 问数时模型只输出一个结构化的指标 JSON，真正取数走 MyBatis，模型不接触 SQL，也不会编造数字；
 * 预警建议与推荐同理，业务事实先算好再交给模型组织语言。没有配置 key 时整体降级为规则模板。
 */
@Service
public class AiServiceImpl implements AiService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MM-dd");

    /** 预警类型枚举到中文，与前端 Warnings/Stats 页保持一致 */
    private static final Map<String, String> TYPE_TEXT = new LinkedHashMap<>();

    static {
        TYPE_TEXT.put("VULNERABLE_USER", "弱势交通参与者");
        TYPE_TEXT.put("SAFE_DISTANCE", "跟车距离不足");
        TYPE_TEXT.put("SIGNAL_AHEAD", "前方交通设施");
        TYPE_TEXT.put("DENSE_SCENE", "多目标聚集");
        TYPE_TEXT.put("OTHER", "其他目标");
    }

    private final ArkClient ark;
    private final WarningMapper warningMapper;
    private final DetectionTaskMapper taskMapper;
    private final ObjectMapper json;

    public AiServiceImpl(ArkClient ark, WarningMapper warningMapper,
                         DetectionTaskMapper taskMapper, ObjectMapper json) {
        this.ark = ark;
        this.warningMapper = warningMapper;
        this.taskMapper = taskMapper;
        this.json = json;
    }

    // ==================== 一、预警处置建议 ====================

    @Override
    public AiSuggestionVO suggest(Long warningId, LoginUser user) {
        WarningRecord w = warningMapper.findById(warningId);
        if (w == null) {
            throw new BizException(404, "预警记录不存在");
        }
        // 数据权限：非管理员只能看自己任务产生的预警
        if (!user.isAdmin() && w.getTaskId() != null) {
            DetectionTask task = taskMapper.findById(w.getTaskId());
            if (task == null || !user.getId().equals(task.getUserId())) {
                throw new BizException(403, "无权查看或处置他人任务产生的预警");
            }
        }

        AiSuggestionVO vo = new AiSuggestionVO();
        vo.setWarningId(warningId);

        String facts = String.format(
                "预警类型：%s%n风险等级：%s%n标题：%s%n系统判据：%s%n触发目标：%s%n触发距离：%s 米%n车牌：%s",
                w.getWarnType(), levelText(w.getLevel()), w.getTitle(),
                w.getDetail() == null ? "无" : w.getDetail(),
                w.getObjectLabel() == null ? "未识别" : w.getObjectLabel(),
                w.getDistanceM() == null ? "未知" : w.getDistanceM().toPlainString(),
                w.getPlateNo() == null ? "未关联车辆" : w.getPlateNo());

        String suggestion;
        String engine;
        try {
            String system = "你是电动车辅助驾驶安全助手。根据系统给出的预警事实，给骑手 3 条立刻可执行的处置动作，"
                    + "每条不超过 20 个字，用「1. 2. 3.」编号，不要解释原理，不要重复预警描述，不要编造数据。";
            suggestion = ark.chat(system, facts);
            engine = "llm";
        } catch (Exception e) {
            suggestion = ruleSuggestion(w);
            engine = "rule";
        }

        // 只有模型真正生成的建议才落库；限流降级的规则文案只本次返回，
        // 避免一次失败把库里已有的模型建议覆盖掉
        if ("llm".equals(engine)) {
            warningMapper.updateSuggestion(warningId, suggestion, LocalDateTime.now());
        }
        vo.setSuggestion(suggestion);
        vo.setEngine(engine);
        vo.setTime(LocalDateTime.now());
        vo.setModel("llm".equals(engine) ? ark.model() : null);
        return vo;
    }

    /** 无模型时的降级建议：按预警类型给固定动作，保证演示可用 */
    private String ruleSuggestion(WarningRecord w) {
        String type = typeText(w.getWarnType());
        if (type.contains("碰撞") || type.contains("TTC")) {
            return "1. 立即松电门，轻捏前后刹\n2. 与前方车辆拉开车距至 5 米以上\n3. 观察后视镜再决定是否变道";
        }
        if (type.contains("距离") || type.contains("车距")) {
            return "1. 减速，把与前车距离拉到 5 米以上\n2. 保持当前车道，暂不变道\n3. 注意前方车辆刹车灯";
        }
        if (type.contains("行人") || type.contains("盲区") || type.contains("弱势")) {
            return "1. 立即减速至 15km/h 以下\n2. 鸣笛提示并准备停车\n3. 确认行人动向后缓慢通过";
        }
        if (type.contains("多目标") || type.contains("聚集")) {
            return "1. 减速慢行，提高警惕\n2. 逐一确认左右两侧目标\n3. 保持直线，避免急打方向";
        }
        if (type.contains("信号灯") || type.contains("红灯") || type.contains("交通设施")) {
            return "1. 提前减速，准备停车\n2. 确认信号灯状态\n3. 停稳后再观察路口";
        }
        return "1. 降低车速，保持安全车距\n2. 目视确认前方目标\n3. 必要时停车复核";
    }

    // ==================== 二、自然语言问数 ====================

    @Override
    public AiAskReply ask(String question, LoginUser user) {
        String q = question == null ? "" : question.trim();
        if (q.isEmpty()) {
            throw new BizException("请输入要问的问题");
        }
        AiAskReply reply = new AiAskReply();
        reply.setQuestion(q);

        Intent intent = null;
        String engine = "rule";
        if (ark.available()) {
            try {
                intent = llmIntent(q);
                engine = "llm";
            } catch (Exception ignore) {
                intent = null;
            }
        }
        if (intent == null) {
            intent = ruleIntent(q);
            engine = "rule";
        }

        // 取数一律走数据库，模型只负责理解问题与表达结果
        Long scope = user.isAdmin() ? null : user.getId();
        int days = Math.min(Math.max(intent.days, 1), 90);
        String start = DateUtil.daysAgoStart(days);
        List<WarningRecord> warnings = warningMapper.listSince(start, scope);

        List<StatItem> basis = new ArrayList<>();
        String fact = computeFact(intent, warnings, scope, days, basis);
        reply.setBasis(basis);
        reply.setEngine(engine);
        reply.setModel("llm".equals(engine) ? ark.model() : null);

        if ("llm".equals(engine)) {
            try {
                String system = "你是数据助手。只能使用用户提供的统计结果回答，不得编造任何数字，"
                        + "回答不超过 60 字，直接给结论，不要罗列过程。";
                String answer = ark.chat(system, "问题：" + q + "\n统计结果：" + fact);
                reply.setAnswer(answer.replaceAll("\\s+", " ").trim());
                return reply;
            } catch (Exception ignore) {
                // 模型失败退回模板句，不阻断用户
            }
        }
        reply.setAnswer(fact);
        return reply;
    }

    /** 模型把自然语言解析成结构化指标，禁止模型直接查询数据库 */
    private Intent llmIntent(String question) throws Exception {
        String system = "你是查询解析器。把用户问题解析成 JSON，只输出 JSON，不要解释。"
                + "字段：metric（取值 warning_count/high_count/handled_count/handle_rate/task_count/"
                + "top_type/top_plate/top_object/label_share 之一）、days（整数，默认 7，最大 90）、"
                + "level（HIGH/MEDIUM/LOW，可不填）。";
        String raw = ark.chat(system, question);
        int start = raw.indexOf('{');
        int end = raw.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new BizException("模型未返回可解析的指标");
        }
        JsonNode node = json.readTree(raw.substring(start, end + 1));
        Intent intent = new Intent();
        intent.metric = node.path("metric").asText("warning_count");
        intent.days = node.path("days").asInt(7);
        intent.level = node.path("level").asText("");
        return intent;
    }

    /** 无模型时的关键词解析，覆盖课堂上最常问的几种说法 */
    private Intent ruleIntent(String q) {
        Intent intent = new Intent();
        intent.days = 7;
        if (q.matches(".*(近|最近|这)\\s*30\\s*天.*") || q.contains("一个月")) {
            intent.days = 30;
        } else if (q.matches(".*(近|最近|这)\\s*90\\s*天.*") || q.contains("三个月")) {
            intent.days = 90;
        } else if (q.matches(".*(近|最近|这)\\s*\\d+\\s*天.*")) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\s*天").matcher(q);
            if (m.find()) {
                intent.days = Integer.parseInt(m.group(1));
            }
        } else if (q.contains("今天") || q.contains("今日")) {
            intent.days = 1;
        }

        if (q.contains("高风险")) {
            intent.metric = "high_count";
            intent.level = "HIGH";
        } else if (q.contains("处置率")) {
            intent.metric = "handle_rate";
        } else if (q.contains("已处置") || q.contains("处置了")) {
            intent.metric = "handled_count";
        } else if (q.contains("最多") || q.contains("最高") || q.contains("最集中")
                || q.contains("排行") || q.contains("哪类") || q.contains("哪种")) {
            // 「最多」要结合问的是类型、车牌还是目标来定指标
            if (q.contains("车牌") || q.contains("哪辆车") || q.contains("哪个车")) {
                intent.metric = "top_plate";
            } else if (q.contains("目标") || q.contains("物体") || q.contains("什么东西")) {
                intent.metric = "top_object";
            } else {
                intent.metric = "top_type";
            }
        } else if (q.contains("任务") || q.contains("检测次数") || q.contains("检测了")) {
            intent.metric = "task_count";
        } else if (q.contains("车牌") || q.contains("哪辆车")) {
            intent.metric = "top_plate";
        } else if (q.contains("目标") || q.contains("什么物体")) {
            intent.metric = "top_object";
        } else if (q.contains("类型")) {
            intent.metric = "top_type";
        } else {
            intent.metric = "warning_count";
        }
        return intent;
    }

    /** 真正的取数逻辑：返回一句可读的事实，同时把依据填进 basis */
    private String computeFact(Intent intent, List<WarningRecord> warnings, Long scope,
                               int days, List<StatItem> basis) {
        String range = days == 1 ? "今天" : "最近 " + days + " 天";
        switch (intent.metric) {
            case "task_count": {
                List<DetectionTask> tasks = taskMapper.listSince(DateUtil.daysAgoStart(days), scope);
                basis.add(new StatItem(range + "检测任务", tasks.size()));
                return range + "共提交检测任务 " + tasks.size() + " 次。";
            }
            case "high_count": {
                long high = warnings.stream().filter(w -> "HIGH".equals(w.getLevel())).count();
                long medium = warnings.stream().filter(w -> "MEDIUM".equals(w.getLevel())).count();
                basis.add(new StatItem(range + "高风险预警", high));
                basis.add(new StatItem(range + "中风险预警", medium));
                return range + "高风险预警 " + high + " 条，中风险 " + medium + " 条。";
            }
            case "handled_count":
            case "handle_rate": {
                long handled = warnings.stream().filter(w -> w.getHandled() != null && w.getHandled() == 1).count();
                double rate = warnings.isEmpty() ? 0
                        : Math.round(handled * 1000.0 / warnings.size()) / 10.0;
                basis.add(new StatItem(range + "预警总数", warnings.size()));
                basis.add(new StatItem(range + "已处置", handled));
                if ("handled_count".equals(intent.metric)) {
                    return range + "已处置预警 " + handled + " 条，共 " + warnings.size() + " 条。";
                }
                return range + "预警处置率 " + rate + "%，已处置 " + handled + " 条。";
            }
            case "top_type": {
                Map.Entry<String, Long> top = topOf(warnings, WarningRecord::getWarnType);
                basis.add(new StatItem(range + "预警总数", warnings.size()));
                if (top == null) {
                    return range + "还没有预警记录。";
                }
                basis.add(new StatItem("最多类型：" + typeText(top.getKey()), top.getValue()));
                return range + "出现最多的是「" + typeText(top.getKey()) + "」，共 " + top.getValue() + " 条。";
            }
            case "top_plate": {
                Map.Entry<String, Long> top = topOf(warnings, w -> w.getPlateNo() == null ? "未关联" : w.getPlateNo());
                if (top == null) {
                    return range + "还没有预警记录。";
                }
                basis.add(new StatItem("预警最多车牌：" + top.getKey(), top.getValue()));
                return range + "预警最集中的车牌是 " + top.getKey() + "，共 " + top.getValue() + " 条。";
            }
            case "top_object": {
                Map.Entry<String, Long> top = topOf(warnings, w -> w.getObjectLabel() == null ? "未识别" : w.getObjectLabel());
                if (top == null) {
                    return range + "还没有预警记录。";
                }
                basis.add(new StatItem("最多触发目标：" + top.getKey(), top.getValue()));
                return range + "最主要的触发目标是「" + top.getKey() + "」，共 " + top.getValue() + " 次。";
            }
            default: {
                long high = warnings.stream().filter(w -> "HIGH".equals(w.getLevel())).count();
                long unhandled = warnings.stream()
                        .filter(w -> w.getHandled() == null || w.getHandled() == 0).count();
                basis.add(new StatItem(range + "预警总数", warnings.size()));
                basis.add(new StatItem(range + "未处置", unhandled));
                return range + "共产生预警 " + warnings.size() + " 条，其中高风险 " + high
                        + " 条，未处置 " + unhandled + " 条。";
            }
        }
    }

    private Map.Entry<String, Long> topOf(List<WarningRecord> list,
                                          java.util.function.Function<WarningRecord, String> key) {
        Map<String, Long> counter = new LinkedHashMap<>();
        for (WarningRecord w : list) {
            counter.merge(key.apply(w), 1L, Long::sum);
        }
        return counter.entrySet().stream()
                .max(Comparator.comparingLong(Map.Entry::getValue))
                .orElse(null);
    }

    // ==================== 三、个性化推荐 ====================

    @Override
    public AiRecommendVO recommend(LoginUser user) {
        AiRecommendVO vo = new AiRecommendVO();
        Long scope = user.isAdmin() ? null : user.getId();
        boolean aiOn = ark.available();
        vo.setEngine(aiOn ? "llm" : "rule");
        vo.setModel(aiOn ? ark.model() : null);

        List<DetectionTask> recent = taskMapper.recent(3, scope);
        List<WarningRecord> month = warningMapper.listSince(DateUtil.daysAgoStart(30), scope);

        long high = month.stream().filter(w -> "HIGH".equals(w.getLevel())).count();
        long unhandled = month.stream()
                .filter(w -> w.getHandled() == null || w.getHandled() == 0).count();
        Map.Entry<String, Long> top = topOf(month,
                w -> w.getObjectLabel() == null ? "未识别目标" : w.getObjectLabel());

        vo.setTitle(user.isAdmin() ? "给你的管理建议" : "按你最近的使用给的提示");

        if (unhandled > 0) {
            vo.getItems().add(new AiRecommendVO.Item(
                    "还有 " + unhandled + " 条预警未处置，其中高风险 " + high + " 条", "warnings"));
        }
        if (!recent.isEmpty()) {
            DetectionTask t = recent.get(0);
            String plate = t.getPlateNo() == null ? "未关联车辆" : t.getPlateNo();
            vo.getItems().add(new AiRecommendVO.Item(
                    "最近一次检测是 " + plate + "（" + t.getSourceName() + "），可以接着复核同一场景", "detect"));
        }
        if (top != null) {
            vo.getItems().add(new AiRecommendVO.Item(
                    "近 30 天「" + top.getKey() + "」触发预警最多，共 " + top.getValue() + " 次", "stats"));
        }
        if (month.isEmpty()) {
            vo.getItems().add(new AiRecommendVO.Item("还没有检测数据，先上传一张前方道路图片试试", "detect"));
        }
        if (vo.getItems().size() > 3) {
            vo.setItems(new ArrayList<>(vo.getItems().subList(0, 3)));
        }

        if (ark.available() && !vo.getItems().isEmpty()) {
            try {
                StringBuilder facts = new StringBuilder();
                for (AiRecommendVO.Item it : vo.getItems()) {
                    facts.append("- ").append(it.getText()).append('\n');
                }
                String system = "你是平台助手，把下面的提示改写成一句自然、口语化的推荐语，"
                        + "不超过 60 字，不要编造新数据，不要加表情。";
                vo.setTitle(ark.chat(system, facts.toString()).replaceAll("\\s+", " ").trim());
            } catch (Exception ignore) {
                // 保留规则标题
            }
        }
        return vo;
    }

    // ==================== 四、趋势预测 ====================

    @Override
    public ForecastVO forecast(int days, LoginUser user) {
        int horizon = Math.min(Math.max(days, 1), 14);
        int historyDays = 21;
        String start = DateUtil.daysAgoStart(historyDays);
        Long scope = user.isAdmin() ? null : user.getId();
        List<WarningRecord> records = warningMapper.listSince(start, scope);

        // 按天聚合成连续序列
        Map<String, Long> counter = new TreeMap<>();
        LocalDate today = LocalDate.now();
        for (int i = historyDays - 1; i >= 0; i--) {
            counter.put(today.minusDays(i).toString(), 0L);
        }
        for (WarningRecord r : records) {
            if (r.getCreateTime() == null) {
                continue;
            }
            counter.computeIfPresent(r.getCreateTime().toLocalDate().toString(), (k, v) -> v + 1);
        }

        ForecastVO vo = new ForecastVO();
        List<Double> series = new ArrayList<>();
        for (Map.Entry<String, Long> e : counter.entrySet()) {
            vo.getHistory().add(new StatItem(
                    LocalDate.parse(e.getKey()).format(DAY), e.getValue()));
            series.add(e.getValue().doubleValue());
        }

        // 线性趋势 + 残差标准差给出预测区间；数据量小也稳定，适合课程演示
        double[] fit = linearFit(series);
        double base = fit[0];
        double slope = fit[1];
        double sigma = fit[2];
        for (int i = 1; i <= horizon; i++) {
            ForecastVO.Point p = new ForecastVO.Point();
            p.setDate(today.plusDays(i).format(DAY));
            double v = Math.max(0, base + slope * (series.size() - 1 + i));
            p.setValue(Math.round(v * 10) / 10.0);
            double band = Math.max(0.8, sigma);
            p.setLower(Math.max(0, Math.round((v - 1.96 * band) * 10) / 10.0));
            p.setUpper(Math.round((v + 1.96 * band) * 10) / 10.0);
            vo.getPredict().add(p);
        }
        vo.setMethod("最小二乘线性趋势 + 95% 残差区间（基于最近 " + historyDays + " 天预警序列）");
        return vo;
    }

    /** 返回 {截距(末点基线), 每日斜率, 残差标准差} */
    private double[] linearFit(List<Double> y) {
        int n = y.size();
        if (n == 0) {
            return new double[]{0, 0, 0.8};
        }
        double sx = 0, sy = 0, sxx = 0, sxy = 0;
        for (int i = 0; i < n; i++) {
            sx += i;
            sy += y.get(i);
            sxx += (double) i * i;
            sxy += i * y.get(i);
        }
        double denom = n * sxx - sx * sx;
        double slope = denom == 0 ? 0 : (n * sxy - sx * sy) / denom;
        double intercept = (sy - slope * sx) / n;
        double ss = 0;
        for (int i = 0; i < n; i++) {
            double pred = intercept + slope * i;
            ss += Math.pow(y.get(i) - pred, 2);
        }
        double sigma = n > 2 ? Math.sqrt(ss / (n - 2)) : 0.8;
        return new double[]{intercept, slope, sigma};
    }

    private String typeText(String type) {
        if (type == null || type.isEmpty()) {
            return "未分类";
        }
        return TYPE_TEXT.getOrDefault(type, type);
    }

    private String levelText(String level) {
        if ("HIGH".equals(level)) {
            return "高风险";
        }
        if ("MEDIUM".equals(level)) {
            return "中风险";
        }
        return "低风险";
    }

    /** 问数意图 */
    private static class Intent {
        String metric = "warning_count";
        int days = 7;
        String level = "";
    }
}
