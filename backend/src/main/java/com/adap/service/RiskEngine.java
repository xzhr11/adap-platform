package com.adap.service;

import com.adap.config.AppProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 风险分析引擎（规则 + 单目几何测距）
 *
 * 1）测距：假设路面平整，利用小孔成像模型的简化形式
 *    distance = focal * cameraHeight / (y_bottom - horizonY)
 *    其中 y_bottom 为目标检测框底边像素纵坐标，horizonY 为地平线像素纵坐标。
 *    该模型对近距离、目标底边可见的场景较准确，远距离与遮挡场景误差较大，
 *    因此结果仅用于风险分级参考，而非精确测距。
 *
 * 2）分级：按“弱势交通参与者 / 机动车 / 交通标志”三类分别设定阈值。
 *    对有本车速度输入的场景，用 TTC（碰撞时间）分级，更贴近实际预警逻辑。
 */
@Slf4j
@Component
public class RiskEngine {

    /** 高风险、中风险、低风险等级常量 */
    public static final String HIGH = "HIGH";
    public static final String MEDIUM = "MEDIUM";
    public static final String LOW = "LOW";

    private final AppProperties properties;

    public RiskEngine(AppProperties properties) {
        this.properties = properties;
    }

    @Data
    @AllArgsConstructor
    public static class Assessment {
        /** 估算距离（米），无法估算时为 null */
        private BigDecimal distanceM;
        /** 风险等级，无风险时为 null */
        private String level;
        /** 风险分 0-100 */
        private BigDecimal score;
        /** 判定说明，用于预警详情与答辩讲解 */
        private String reason;
    }

    /** 类别中文名映射 */
    public static String toChinese(String label) {
        switch (label) {
            case "person":
                return "行人";
            case "bicycle":
                return "非机动车";
            case "motorcycle":
                return "摩托车";
            case "car":
                return "小汽车";
            case "bus":
                return "公交车";
            case "truck":
                return "货车";
            case "traffic light":
                return "交通信号灯";
            case "stop sign":
                return "停止标志";
            default:
                return "其他目标";
        }
    }

    private boolean isVulnerable(String label) {
        return "person".equals(label) || "bicycle".equals(label) || "motorcycle".equals(label);
    }

    private boolean isVehicle(String label) {
        return "car".equals(label) || "bus".equals(label) || "truck".equals(label);
    }

    /**
     * 计算目标距离（米）
     */
    public BigDecimal estimateDistance(int bboxY, int bboxH, int imageWidth, int imageHeight) {
        AppProperties.Camera camera = properties.getCamera();
        double focal = camera.getFocalPx() * imageWidth / (double) camera.getRefWidth();
        double horizonY = imageHeight * camera.getHorizonRatio();
        double yBottom = bboxY + bboxH;
        double denominator = yBottom - horizonY;
        if (denominator <= 2) {
            return null;
        }
        double distance = focal * camera.getHeightM() / denominator;
        if (distance < 0.3 || distance > 200) {
            return null;
        }
        return BigDecimal.valueOf(distance).setScale(1, RoundingMode.HALF_UP);
    }

    /**
     * 对单个目标做风险评估
     *
     * @param label        模型类别英文名
     * @param confidence   置信度
     * @param bboxY        检测框左上角 y
     * @param bboxH        检测框高度
     * @param imageWidth   图像宽
     * @param imageHeight  图像高
     * @param ownSpeedKmh  本车速度 km/h
     */
    public Assessment assess(String label, double confidence, int bboxY, int bboxH,
                             int imageWidth, int imageHeight, double ownSpeedKmh) {
        BigDecimal distance = estimateDistance(bboxY, bboxH, imageWidth, imageHeight);
        if (distance == null) {
            return new Assessment(null, null, BigDecimal.ZERO, "目标底边接近地平线，距离超出可估算范围");
        }
        double d = distance.doubleValue();
        double speedMs = Math.max(ownSpeedKmh, 0) / 3.6;

        String level = null;
        String reason = "";

        if (isVulnerable(label)) {
            // 弱势交通参与者：以绝对距离为主，安全阈值更保守
            if (d <= 10) {
                level = HIGH;
                reason = String.format("%s距本车约 %.1fm，已进入 10m 高风险区", toChinese(label), d);
            } else if (d <= 20) {
                level = MEDIUM;
                reason = String.format("%s距本车约 %.1fm，处于 10-20m 需关注区间", toChinese(label), d);
            } else if (d <= 35) {
                level = LOW;
                reason = String.format("%s距本车约 %.1fm，35m 内保持观察", toChinese(label), d);
            } else {
                reason = String.format("%s距本车约 %.1fm，超出预警范围", toChinese(label), d);
            }
        } else if (isVehicle(label)) {
            if (speedMs >= 1.0) {
                double ttc = d / speedMs;
                if (ttc < 1.5) {
                    level = HIGH;
                    reason = String.format("与前车距离约 %.1fm，按 %.0fkm/h 行驶 TTC≈%.1fs，存在碰撞风险",
                            d, ownSpeedKmh, ttc);
                } else if (ttc < 3.0) {
                    level = MEDIUM;
                    reason = String.format("与前车距离约 %.1fm，TTC≈%.1fs，建议减速", d, ttc);
                } else if (ttc < 6.0) {
                    level = LOW;
                    reason = String.format("与前车距离约 %.1fm，TTC≈%.1fs，保持车距", d, ttc);
                } else {
                    reason = String.format("与前车距离约 %.1fm，TTC≈%.1fs，处于安全范围", d, ttc);
                }
            } else {
                if (d < 5) {
                    level = HIGH;
                    reason = String.format("低速状态下与前车距离仅 %.1fm", d);
                } else if (d < 12) {
                    level = MEDIUM;
                    reason = String.format("低速状态下与前车距离 %.1fm", d);
                } else if (d < 25) {
                    level = LOW;
                    reason = String.format("与前车距离 %.1fm，保持观察", d);
                } else {
                    reason = String.format("与前车距离 %.1fm，处于安全范围", d);
                }
            }
        } else if ("traffic light".equals(label) || "stop sign".equals(label)) {
            if (d <= 25) {
                level = LOW;
                reason = String.format("前方 %.1fm 处检测到%s，注意观察通行状态", d, toChinese(label));
            } else {
                reason = String.format("前方 %.1fm 处检测到%s", d, toChinese(label));
            }
        } else {
            reason = String.format("其他目标，距离约 %.1fm", d);
        }

        BigDecimal score = level == null ? BigDecimal.ZERO : score(level, confidence, d);
        return new Assessment(distance, level, score, reason);
    }

    private BigDecimal score(String level, double confidence, double distance) {
        double base;
        switch (level) {
            case HIGH:
                base = 85;
                break;
            case MEDIUM:
                base = 60;
                break;
            default:
                base = 30;
        }
        // 置信度越高、距离越近，风险分越高
        double score = base + Math.min(confidence * 10, 10) + (distance < 5 ? 5 : 0);
        if (HIGH.equals(level)) {
            score = Math.min(score, 100);
        } else if (MEDIUM.equals(level)) {
            score = Math.min(score, 84);
        } else {
            score = Math.min(score, 59);
        }
        return BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP);
    }

    /** 风险等级排序权重，用于取最高等级 */
    public static int rank(String level) {
        if (HIGH.equals(level)) {
            return 3;
        }
        if (MEDIUM.equals(level)) {
            return 2;
        }
        if (LOW.equals(level)) {
            return 1;
        }
        return 0;
    }
}
