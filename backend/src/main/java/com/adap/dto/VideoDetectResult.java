package com.adap.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Python 检测服务 /api/detect-video 的返回结构：
 * 视频元信息 + 每个抽样帧的目标列表 + 该帧缩略图（base64 JPEG）
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VideoDetectResult {

    private Double fps;

    @JsonProperty("total_frames")
    private Integer totalFrames;

    @JsonProperty("duration_ms")
    private Integer durationMs;

    private Integer width;
    private Integer height;

    @JsonProperty("interval_s")
    private Double intervalS;

    private Integer step;
    private Integer sampled;

    @JsonProperty("elapsed_ms")
    private Integer elapsedMs;

    private List<Frame> frames = new ArrayList<>();

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Frame {
        private Integer index;

        @JsonProperty("time_ms")
        private Integer timeMs;

        private Integer width;
        private Integer height;

        private List<DetectResult.Item> objects = new ArrayList<>();

        /** 抽帧缩略图（base64 JPEG，不含 data: 前缀） */
        private String image;
    }
}
