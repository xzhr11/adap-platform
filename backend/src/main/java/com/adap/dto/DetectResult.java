package com.adap.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Python 检测服务返回结构
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DetectResult {

    private Integer width;
    private Integer height;

    @JsonProperty("elapsed_ms")
    private Integer elapsedMs;

    private List<Item> objects = new ArrayList<>();

    /** 检测服务自报的模型名称，便于排查问题 */
    private String model;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Item {
        private String label;

        @JsonProperty("label_cn")
        private String labelCn;

        @JsonProperty("class_id")
        private Integer classId;

        private Double confidence;

        /** [x, y, w, h] */
        private List<Double> bbox;
    }
}
