package com.library.librarysystem.controller;

import com.library.librarysystem.common.Result;
import com.library.librarysystem.common.annotation.OperationLog;
import com.library.librarysystem.security.UserDetailsImpl;
import com.library.librarysystem.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    /** 读者端：馆方推荐（仅上架图书） */
    @GetMapping
    public Result<List<Map<String, Object>>> list() {
        return Result.success(recommendationService.listForReader());
    }

    /** 管理端：全部推荐（含下架图书） */
    @GetMapping("/admin")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_CATALOGER')")
    public Result<List<Map<String, Object>>> listAdmin() {
        return Result.success(recommendationService.listForAdmin());
    }

    @OperationLog(module = "recommendation", operation = "新增推荐")
    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_CATALOGER')")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> req,
                                              @AuthenticationPrincipal UserDetailsImpl user) {
        return Result.success(Map.of("id", recommendationService.create(req, user.getId())));
    }

    @OperationLog(module = "recommendation", operation = "编辑推荐")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_CATALOGER')")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        recommendationService.update(id, req);
        return Result.success();
    }

    @OperationLog(module = "recommendation", operation = "删除推荐")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_CATALOGER')")
    public Result<Void> delete(@PathVariable Long id) {
        recommendationService.delete(id);
        return Result.success();
    }
}
