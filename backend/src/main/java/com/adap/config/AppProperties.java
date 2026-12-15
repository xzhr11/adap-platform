package com.adap.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 平台可配置参数（对应 application.yml 中 app.* 节点）
 */
@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** JWT 签名密钥 */
    private String jwtSecret = "adap-platform-secret";
    /** 令牌有效期（小时） */
    private long jwtExpireHours = 12;
    /** 图片上传目录 */
    private String uploadDir = "./uploads";

    private Detect detect = new Detect();
    private Camera camera = new Camera();

    @Data
    public static class Detect {
        /** Python 检测服务地址 */
        private String url = "http://127.0.0.1:5001/api/detect";
        private int timeoutMs = 30000;
    }

    /**
     * 单目测距标定参数：
     * distance = focal * cameraHeight / (y_bottom - horizonY)
     */
    @Data
    public static class Camera {
        /** 车载摄像头离地高度（米） */
        private double heightM = 1.35;
        /** 标定焦距（像素，基于 refWidth 宽度下的图像） */
        private double focalPx = 900;
        /** 标定时的图像宽度 */
        private int refWidth = 1280;
        /** 地平线在图像高度中的占比 */
        private double horizonRatio = 0.42;
    }
}
