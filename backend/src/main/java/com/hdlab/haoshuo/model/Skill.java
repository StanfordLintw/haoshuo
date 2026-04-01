package com.hdlab.haoshuo.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Skills 市集 — 單一 Skill 資料模型
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Skill {

    private String id;
    private String name;
    private String description;
    private String category;         // "搜尋" / "自動化" / "教育" / "行銷" / "商業" 等
    private List<String> tags;
    private String author;
    private int installCount;
    private double rating;           // 0.0 - 5.0
    private boolean installed;
    private String iconEmoji;        // 用 emoji 代替 icon
}
