package com.hdlab.haoshuo.service;

import com.hdlab.haoshuo.model.Skill;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Skills 市集服務 — in-memory 實作。
 * 預載 10 個示範 Skills，支援查詢、篩選與安裝切換。
 */
@Service
public class SkillsService {

    private final List<Skill> skills = new ArrayList<>(List.of(

        Skill.builder()
            .id("arinova-search")
            .name("Arinova Search")
            .description("搜尋文章、訊息、對話記錄，跨頻道全文搜尋。")
            .category("搜尋")
            .tags(List.of("搜尋", "productivity"))
            .author("HDLAB")
            .installCount(1240)
            .rating(4.8)
            .installed(true)
            .iconEmoji("🔍")
            .build(),

        Skill.builder()
            .id("arinova-automation")
            .name("Arinova 自動化")
            .description("設定觸發條件，自動執行重複性任務，解放雙手。")
            .category("自動化")
            .tags(List.of("自動化", "workflow"))
            .author("HDLAB")
            .installCount(980)
            .rating(4.6)
            .installed(true)
            .iconEmoji("🤖")
            .build(),

        Skill.builder()
            .id("arinova-care")
            .name("Arinova 貼心")
            .description("記住你的偏好與習慣，提供個人化的貼心提醒與建議。")
            .category("個人助理")
            .tags(List.of("個人化", "提醒", "助理"))
            .author("HDLAB")
            .installCount(756)
            .rating(4.5)
            .installed(false)
            .iconEmoji("💝")
            .build(),

        Skill.builder()
            .id("seo-basics")
            .name("SEO 基礎")
            .description("分析文章 SEO 評分，提供關鍵字建議與內容優化方向。")
            .category("行銷")
            .tags(List.of("SEO", "行銷", "內容"))
            .author("HDLAB")
            .installCount(620)
            .rating(4.3)
            .installed(false)
            .iconEmoji("📈")
            .build(),

        Skill.builder()
            .id("learning-teaching")
            .name("學習教學")
            .description("將複雜概念拆解成易懂步驟，適合自學或教學備課使用。")
            .category("教育")
            .tags(List.of("學習", "教學", "教育"))
            .author("HDLAB")
            .installCount(540)
            .rating(4.7)
            .installed(false)
            .iconEmoji("📚")
            .build(),

        Skill.builder()
            .id("target-math")
            .name("標靶位置數學")
            .description("精準計算目標位置與距離，適用於射擊運動與空間規劃。")
            .category("數學工具")
            .tags(List.of("數學", "計算", "空間"))
            .author("HDLAB")
            .installCount(312)
            .rating(4.1)
            .installed(false)
            .iconEmoji("🎯")
            .build(),

        Skill.builder()
            .id("decision-assistant")
            .name("決策助手")
            .description("透過結構化框架協助分析選項、評估風險，做出更好的決策。")
            .category("商業")
            .tags(List.of("決策", "分析", "商業"))
            .author("HDLAB")
            .installCount(489)
            .rating(4.4)
            .installed(false)
            .iconEmoji("🧠")
            .build(),

        Skill.builder()
            .id("home-finance")
            .name("家庭家計")
            .description("記錄家庭收支、分析消費習慣，輕鬆掌握每月家計狀況。")
            .category("理財")
            .tags(List.of("理財", "家庭", "記帳"))
            .author("HDLAB")
            .installCount(405)
            .rating(4.2)
            .installed(false)
            .iconEmoji("🏠")
            .build(),

        Skill.builder()
            .id("hr-service")
            .name("HR 服務")
            .description("協助處理人資常見問題，包含招募、考勤、薪資計算與員工關係。")
            .category("人資")
            .tags(List.of("HR", "人資", "管理"))
            .author("HDLAB")
            .installCount(378)
            .rating(4.3)
            .installed(false)
            .iconEmoji("👥")
            .build(),

        Skill.builder()
            .id("research-agent")
            .name("學習研究員")
            .description("深度搜尋指定主題，彙整多方資料並產出結構化研究報告。")
            .category("研究")
            .tags(List.of("研究", "學習", "報告"))
            .author("HDLAB")
            .installCount(290)
            .rating(4.6)
            .installed(false)
            .iconEmoji("🔬")
            .build()
    ));

    /** 取得全部 Skills（唯讀） */
    public List<Skill> getAll() {
        return Collections.unmodifiableList(skills);
    }

    /** 依 category 篩選 */
    public List<Skill> getByCategory(String category) {
        return skills.stream()
            .filter(s -> s.getCategory().equalsIgnoreCase(category))
            .collect(Collectors.toList());
    }

    /** 依 id 查詢單一 Skill */
    public Optional<Skill> getById(String id) {
        return skills.stream()
            .filter(s -> s.getId().equals(id))
            .findFirst();
    }

    /**
     * 安裝 / 移除切換（toggle）。
     * 找不到 id 時丟出 IllegalArgumentException。
     */
    public Skill toggleInstall(String id) {
        Skill skill = skills.stream()
            .filter(s -> s.getId().equals(id))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Skill not found: " + id));
        skill.setInstalled(!skill.isInstalled());
        if (skill.isInstalled()) {
            skill.setInstallCount(skill.getInstallCount() + 1);
        }
        return skill;
    }
}
