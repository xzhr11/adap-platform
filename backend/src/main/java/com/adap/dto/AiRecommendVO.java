package com.adap.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 个性化推荐：按当前登录人最近的行为给出几条可直接点进去的提示
 */
@Data
public class AiRecommendVO {

    private String title;
    private List<Item> items = new ArrayList<>();
    /** llm / rule */
    private String engine;
    /** 实际使用的模型名，前端展示用；规则兜底时为 null */
    private String model;

    @Data
    public static class Item {
        private String text;
        /** 点击后跳转的前端路由名，可为空 */
        private String route;

        public Item() {
        }

        public Item(String text, String route) {
            this.text = text;
            this.route = route;
        }
    }
}
