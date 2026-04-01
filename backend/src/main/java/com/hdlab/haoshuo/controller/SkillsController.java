package com.hdlab.haoshuo.controller;

import com.hdlab.haoshuo.model.Skill;
import com.hdlab.haoshuo.service.SkillsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Skills 市集 REST API
 *
 * GET  /api/skills              → 取得全部 Skills
 * GET  /api/skills?category=xxx → 依分類篩選
 * GET  /api/skills/{id}         → 取得單一 Skill
 * POST /api/skills/{id}/install → 安裝 / 移除切換
 */
@RestController
@RequestMapping("/api/skills")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@Slf4j
public class SkillsController {

    private final SkillsService skillsService;

    /**
     * 取得全部 Skills，可選 category 篩選
     * GET /api/skills
     * GET /api/skills?category=教育
     */
    @GetMapping
    public ResponseEntity<List<Skill>> getSkills(
            @RequestParam(required = false) String category) {
        if (category != null && !category.isBlank()) {
            log.debug("Skills query by category: {}", category);
            return ResponseEntity.ok(skillsService.getByCategory(category));
        }
        return ResponseEntity.ok(skillsService.getAll());
    }

    /**
     * 取得單一 Skill
     * GET /api/skills/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getSkill(@PathVariable String id) {
        return skillsService.getById(id)
            .<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElse(ResponseEntity.status(404)
                .body(Map.of("error", "Skill not found: " + id)));
    }

    /**
     * 安裝 / 移除切換
     * POST /api/skills/{id}/install
     */
    @PostMapping("/{id}/install")
    public ResponseEntity<?> toggleInstall(@PathVariable String id) {
        try {
            Skill updated = skillsService.toggleInstall(id);
            log.info("Skill install toggled: {} -> installed={}", id, updated.isInstalled());
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404)
                .body(Map.of("error", e.getMessage()));
        }
    }
}
