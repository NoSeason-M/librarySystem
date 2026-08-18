package com.library.librarysystem.controller;

import com.library.librarysystem.common.Result;
import com.library.librarysystem.common.annotation.OperationLog;
import com.library.librarysystem.security.UserDetailsImpl;
import com.library.librarysystem.service.ReaderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/readers")
@RequiredArgsConstructor
public class ReaderController {
    private final ReaderService readerService;

    @GetMapping
    @PreAuthorize("hasAuthority('reader:list')")
    public Result<Map<String, Object>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long readerTypeId,
            @RequestParam(required = false) Integer cardStatus,
            @RequestParam(required = false) String readerNo,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String registerDateStart,
            @RequestParam(required = false) String registerDateEnd,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(readerService.listReaders(keyword, readerTypeId, cardStatus, readerNo, email, registerDateStart, registerDateEnd, page, size));
    }

    @GetMapping("/types") public Result<List<Map<String, Object>>> types() {
        return Result.success(readerService.getReaderTypes());
    }
    @GetMapping("/{id}") @PreAuthorize("hasAuthority('reader:list')")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(readerService.getReaderDetail(id));
    }
    @OperationLog(module = "reader", operation = "新增读者")
    @PostMapping @PreAuthorize("hasAuthority('reader:create')")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> req) {
        return Result.success(readerService.createReader(req));
    }
    @OperationLog(module = "reader", operation = "编辑读者")
    @PutMapping("/{id}") @PreAuthorize("hasAuthority('reader:edit')")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        readerService.updateReader(id, req); return Result.success();
    }
    @OperationLog(module = "reader", operation = "读者卡片操作")
    @PutMapping("/{id}/card") @PreAuthorize("hasAuthority('reader:card')")
    public Result<Void> cardAction(@PathVariable Long id, @RequestBody Map<String, String> req) {
        readerService.updateCardStatus(id, req.get("action")); return Result.success();
    }

    // ==================== Reader Self-Service ====================

    @GetMapping("/my-profile")
    public Result<Map<String, Object>> myProfile(@AuthenticationPrincipal UserDetailsImpl userDetails) {
        return Result.success(readerService.getMyProfile(userDetails.getId()));
    }

    @OperationLog(module = "reader", operation = "修改个人信息")
    @PutMapping("/my-profile")
    public Result<Void> updateMyProfile(@AuthenticationPrincipal UserDetailsImpl userDetails,
            @RequestBody Map<String, Object> req) {
        readerService.updateMyProfile(userDetails.getId(), req);
        return Result.success();
    }
}
