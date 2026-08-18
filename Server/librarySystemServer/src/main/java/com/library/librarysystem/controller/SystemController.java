package com.library.librarysystem.controller;

import com.library.librarysystem.common.Result;
import com.library.librarysystem.common.annotation.OperationLog;
import com.library.librarysystem.security.UserDetailsImpl;
import com.library.librarysystem.service.SystemService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemController {

    private final SystemService systemService;

    // ==================== Users (仅 ADMIN) ====================

    @GetMapping("/users") @PreAuthorize("hasAuthority('system:user:list')")
    public Result<Map<String, Object>> listUsers(@RequestParam(required = false) String keyword, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        return Result.success(systemService.listUsers(keyword, page, size));
    }
    @OperationLog(module = "system", operation = "新增用户")
    @PostMapping("/users") @PreAuthorize("hasAuthority('system:user:create')")
    public Result<Map<String, Object>> createUser(@RequestBody Map<String, Object> req) {
        return Result.success(Map.of("userId", systemService.createUser(req)));
    }
    @OperationLog(module = "system", operation = "编辑用户")
    @PutMapping("/users/{id}") @PreAuthorize("hasAuthority('system:user:edit')")
    public Result<Void> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        systemService.updateUser(id, req); return Result.success();
    }
    @OperationLog(module = "system", operation = "重置用户密码")
    @PutMapping("/users/{id}/reset-pwd") @PreAuthorize("hasAuthority('system:user:reset-pwd')")
    public Result<Void> resetPassword(@PathVariable Long id) {
        systemService.resetPassword(id); return Result.success();
    }
    @OperationLog(module = "system", operation = "修改用户状态")
    @PutMapping("/users/{id}/status") @PreAuthorize("hasAuthority('system:user:edit')")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Object> req,
                                         @AuthenticationPrincipal UserDetailsImpl operator) {
        Object status = req.get("status");
        systemService.updateUserStatus(id, status != null ? ((Number) status).intValue() : null, operator.getId());
        return Result.success();
    }
    @OperationLog(module = "system", operation = "删除用户")
    @DeleteMapping("/users/{id}") @PreAuthorize("hasAuthority('system:user:delete')")
    public Result<Void> deleteUser(@PathVariable Long id, @AuthenticationPrincipal UserDetailsImpl operator) {
        systemService.deleteUser(id, operator.getId());
        return Result.success();
    }

    // ==================== Roles (仅 ADMIN) ====================

    @GetMapping("/roles") @PreAuthorize("hasAuthority('system:role:list')")
    public Result<List<Map<String, Object>>> listRoles() {
        return Result.success((List<Map<String, Object>>) (List<?>) systemService.listRoles());
    }
    @OperationLog(module = "system", operation = "新增角色")
    @PostMapping("/roles") @PreAuthorize("hasAuthority('system:role:create')")
    public Result<Map<String, Object>> createRole(@RequestBody Map<String, Object> req) {
        return Result.success(Map.of("roleId", systemService.createRole(req)));
    }
    @OperationLog(module = "system", operation = "编辑角色")
    @PutMapping("/roles/{id}") @PreAuthorize("hasAuthority('system:role:edit')")
    public Result<Void> updateRole(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        systemService.updateRole(id, req); return Result.success();
    }
    @OperationLog(module = "system", operation = "删除角色")
    @DeleteMapping("/roles/{id}") @PreAuthorize("hasAuthority('system:role:delete')")
    public Result<Void> deleteRole(@PathVariable Long id) {
        systemService.deleteRole(id); return Result.success();
    }

    // ==================== Menus (仅 ADMIN) ====================

    @GetMapping("/menus") @PreAuthorize("hasAuthority('system:menu:list')")
    public Result<List<Map<String, Object>>> listMenus() {
        return Result.success((List<Map<String, Object>>) (List<?>) systemService.listMenus());
    }
    @OperationLog(module = "system", operation = "新增菜单")
    @PostMapping("/menus") @PreAuthorize("hasAuthority('system:menu:create')")
    public Result<Map<String, Object>> createMenu(@RequestBody Map<String, Object> req) {
        return Result.success(Map.of("menuId", systemService.createMenu(req)));
    }
    @OperationLog(module = "system", operation = "编辑菜单")
    @PutMapping("/menus/{id}") @PreAuthorize("hasAuthority('system:menu:edit')")
    public Result<Void> updateMenu(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        systemService.updateMenu(id, req); return Result.success();
    }
    @OperationLog(module = "system", operation = "删除菜单")
    @DeleteMapping("/menus/{id}") @PreAuthorize("hasAuthority('system:menu:delete')")
    public Result<Void> deleteMenu(@PathVariable Long id) {
        systemService.deleteMenu(id); return Result.success();
    }

    // ==================== Config (仅 ADMIN) ====================

    @GetMapping("/config") @PreAuthorize("hasAuthority('system:config:list')")
    public Result<Map<String, Object>> listConfigs(@RequestParam(required = false) String keyword, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
        return Result.success(systemService.listConfigs(keyword, page, size));
    }
    @OperationLog(module = "system", operation = "修改系统配置")
    @PutMapping("/config/{id}") @PreAuthorize("hasAuthority('system:config:edit')")
    public Result<Void> updateConfig(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        systemService.updateConfig(id, req); return Result.success();
    }
    @GetMapping("/config/public")
    public Result<List<Map<String, Object>>> publicConfig() {
        return Result.success(systemService.listPublicConfigs());
    }

    // ==================== Dicts (仅 ADMIN) ====================

    @GetMapping("/dicts") @PreAuthorize("hasAuthority('system:dict:list')")
    public Result<List<Map<String, Object>>> listDicts() {
        return Result.success((List<Map<String, Object>>) (List<?>) systemService.listDicts());
    }
    @GetMapping("/dicts/{code}") @PreAuthorize("hasAuthority('system:dict:list')")
    public Result<Map<String, Object>> dictWithItems(@PathVariable String code) {
        return Result.success(systemService.getDictWithItems(code));
    }
    @OperationLog(module = "system", operation = "新增字典项")
    @PostMapping("/dicts/items") @PreAuthorize("hasAuthority('system:dict:create')")
    public Result<Void> createDictItem(@RequestBody Map<String, Object> req) {
        systemService.createDictItem(req); return Result.success();
    }
    @OperationLog(module = "system", operation = "编辑字典项")
    @PutMapping("/dicts/items/{id}") @PreAuthorize("hasAuthority('system:dict:edit')")
    public Result<Void> updateDictItem(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        systemService.updateDictItem(id, req); return Result.success();
    }
    @OperationLog(module = "system", operation = "删除字典项")
    @DeleteMapping("/dicts/items/{id}") @PreAuthorize("hasAuthority('system:dict:delete')")
    public Result<Void> deleteDictItem(@PathVariable Long id) {
        systemService.deleteDictItem(id); return Result.success();
    }

    // ==================== Logs (仅 ADMIN) ====================

    @GetMapping("/logs") @PreAuthorize("hasAuthority('system:log:list')")
    public Result<Map<String, Object>> listLogs(@RequestParam(required = false) String keyword, @RequestParam(required = false) String module, @RequestParam(required = false) String startDate, @RequestParam(required = false) String endDate, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "15") int size) {
        return Result.success(systemService.listLogs(keyword, module, startDate, endDate, page, size));
    }

    // ==================== Announcements (ADMIN / LIBRARIAN / CATALOGER) ====================

    @GetMapping("/announcements") @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_LIBRARIAN', 'ROLE_CATALOGER')")
    public Result<Map<String, Object>> listAnnouncements(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        return Result.success(systemService.listAnnouncements(page, size));
    }
    @OperationLog(module = "system", operation = "新增公告")
    @PostMapping("/announcements") @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_LIBRARIAN', 'ROLE_CATALOGER')")
    public Result<Map<String, Object>> createAnnouncement(@RequestBody Map<String, Object> req) {
        return Result.success(Map.of("id", systemService.createAnnouncement(req)));
    }
    @OperationLog(module = "system", operation = "编辑公告")
    @PutMapping("/announcements/{id}") @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_LIBRARIAN', 'ROLE_CATALOGER')")
    public Result<Void> updateAnnouncement(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        systemService.updateAnnouncement(id, req); return Result.success();
    }
    @OperationLog(module = "system", operation = "删除公告")
    @DeleteMapping("/announcements/{id}") @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_LIBRARIAN', 'ROLE_CATALOGER')")
    public Result<Void> deleteAnnouncement(@PathVariable Long id) {
        systemService.deleteAnnouncement(id); return Result.success();
    }
    @OperationLog(module = "system", operation = "发布公告")
    @PutMapping("/announcements/{id}/publish") @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_LIBRARIAN', 'ROLE_CATALOGER')")
    public Result<Void> publishAnnouncement(@PathVariable Long id) {
        systemService.publishAnnouncement(id); return Result.success();
    }

    // ==================== Backup (仅 ADMIN) ====================

    @GetMapping("/backup") @PreAuthorize("hasAuthority('system:backup:create')")
    public Result<List<Map<String, Object>>> listBackups() {
        return Result.success((List<Map<String, Object>>) (List<?>) systemService.listBackups());
    }
    @OperationLog(module = "system", operation = "创建备份")
    @PostMapping("/backup") @PreAuthorize("hasAuthority('system:backup:create')")
    public Result<Map<String, Object>> createBackup() {
        return Result.success(systemService.createBackup());
    }
    @GetMapping("/backup/{id}/download") @PreAuthorize("hasAuthority('system:backup:download')")
    public void downloadBackup(@PathVariable Long id, HttpServletResponse response) throws IOException {
        systemService.downloadBackup(id, response);
    }
    @OperationLog(module = "system", operation = "恢复备份")
    @PostMapping("/backup/{id}/restore") @PreAuthorize("hasAuthority('system:backup:restore')")
    public Result<Void> restoreBackup(@PathVariable Long id) {
        systemService.restoreBackup(id);
        return Result.success();
    }
    @OperationLog(module = "system", operation = "删除备份")
    @DeleteMapping("/backup/{id}") @PreAuthorize("hasAuthority('system:backup:create')")
    public Result<Void> deleteBackup(@PathVariable Long id) {
        systemService.deleteBackup(id);
        return Result.success();
    }
}
