package com.library.librarysystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.librarysystem.common.exception.BusinessException;
import com.library.librarysystem.entity.*;
import com.library.librarysystem.mapper.*;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SystemService {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysMenuMapper menuMapper;
    private final SysConfigMapper configMapper;
    private final SysDictMapper dictMapper;
    private final SysDictItemMapper dictItemMapper;
    private final SysOperationLogMapper operationLogMapper;
    private final AnnouncementMapper announcementMapper;
    private final SysBackupMapper backupMapper;
    private final ReaderMapper readerMapper;
    private final NotificationMapper notificationMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.backup-dir}")
    private String backupDir;
    @Value("${app.mysql-dump-path}")
    private String mysqlDumpPath;
    @Value("${app.mysql-client-path}")
    private String mysqlClientPath;
    @Value("${app.mysql-host}")
    private String mysqlHost;
    @Value("${app.mysql-port}")
    private String mysqlPort;
    @Value("${app.mysql-user}")
    private String mysqlUser;
    @Value("${app.mysql-password}")
    private String mysqlPassword;
    @Value("${app.mysql-db}")
    private String mysqlDb;

    // ==================== Users ====================

    public Map<String, Object> listUsers(String keyword, int page, int size) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            qw.like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword);
        }
        qw.orderByDesc(SysUser::getCreateTime);
        IPage<SysUser> p = userMapper.selectPage(new Page<>(page, size), qw);
        List<Map<String, Object>> records = p.getRecords().stream().map(u -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", u.getId());
            item.put("username", u.getUsername());
            item.put("realName", u.getRealName());
            item.put("email", u.getEmail());
            item.put("phone", u.getPhone());
            item.put("status", u.getStatus());
            item.put("createTime", u.getCreateTime() != null ? u.getCreateTime().toString() : null);
            List<SysUserRole> urs = userRoleMapper.selectList(
                    new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, u.getId()));
            List<Long> roleIds = urs.stream().map(SysUserRole::getRoleId).collect(Collectors.toList());
            List<String> roleNames = roleIds.stream().map(id -> {
                SysRole r = roleMapper.selectById(id);
                return r != null ? r.getName() : null;
            }).filter(Objects::nonNull).collect(Collectors.toList());
            item.put("roleIds", roleIds);
            item.put("roleNames", roleNames);
            return item;
        }).collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", p.getTotal());
        result.put("size", p.getSize());
        result.put("current", p.getCurrent());
        result.put("pages", p.getPages());
        return result;
    }

    @Transactional
    public Long createUser(Map<String, Object> req) {
        SysUser user = new SysUser();
        user.setUsername((String) req.get("username"));
        user.setPassword(passwordEncoder.encode((String) req.getOrDefault("password", "123456")));
        user.setRealName((String) req.get("realName"));
        user.setEmail((String) req.get("email"));
        user.setPhone((String) req.get("phone"));
        user.setStatus(1);
        userMapper.insert(user);

        List<Integer> roleIds = (List<Integer>) req.get("roleIds");
        if (roleIds != null) {
            for (Integer rid : roleIds) {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(user.getId());
                ur.setRoleId(rid.longValue());
                userRoleMapper.insert(ur);
            }
        }
        return user.getId();
    }

    public void updateUser(Long id, Map<String, Object> req) {
        SysUser user = userMapper.selectById(id);
        if (user == null) throw new BusinessException("User not found");
        if (req.containsKey("realName")) user.setRealName((String) req.get("realName"));
        if (req.containsKey("email")) user.setEmail((String) req.get("email"));
        if (req.containsKey("phone")) user.setPhone((String) req.get("phone"));
        if (req.containsKey("status")) user.setStatus((Integer) req.get("status"));
        userMapper.updateById(user);

        if (req.containsKey("roleIds")) {
            userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
            List<Integer> roleIds = (List<Integer>) req.get("roleIds");
            if (roleIds != null) {
                for (Integer rid : roleIds) {
                    SysUserRole ur = new SysUserRole();
                    ur.setUserId(id);
                    ur.setRoleId(rid.longValue());
                    userRoleMapper.insert(ur);
                }
            }
        }
    }

    public void resetPassword(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) throw new BusinessException("User not found");
        user.setPassword(passwordEncoder.encode("123456"));
        userMapper.updateById(user);
    }

    /** 启用/停用系统用户（status 0=停用 / 1=启用），不允许停用当前登录账号 */
    public void updateUserStatus(Long id, Integer status, Long operatorId) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("Invalid status: must be 0 (disabled) or 1 (enabled)");
        }
        SysUser user = userMapper.selectById(id);
        if (user == null) throw new BusinessException("User not found");
        if (id.equals(operatorId)) throw new BusinessException("不能停用当前登录账号");
        user.setStatus(status);
        userMapper.updateById(user);
    }

    /** 删除系统用户（逻辑删除，释放用户名），不允许删除当前登录账号 */
    @Transactional
    public void deleteUser(Long id, Long operatorId) {
        SysUser user = userMapper.selectById(id);
        if (user == null) throw new BusinessException("User not found");
        if (id.equals(operatorId)) throw new BusinessException("不能删除当前登录账号");
        // 清理角色关联
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        // 释放 uk_username 唯一索引：删除后同名可重建
        user.setUsername(user.getUsername() + "_del_" + id);
        userMapper.updateById(user);
        // @TableLogic -> 逻辑删除（deleted=1），不影响 reader/borrow_record 外键
        userMapper.deleteById(id);
    }

    // ==================== Roles ====================

    public List<Map<String, Object>> listRoles() {
        return roleMapper.selectList(null).stream().map(r -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", r.getId());
            item.put("name", r.getName());
            item.put("code", r.getCode());
            item.put("description", r.getDescription());
            item.put("sort", r.getSort());
            item.put("status", r.getStatus());
            // Get assigned menu IDs
            List<SysRoleMenu> rms = roleMenuMapper.selectList(
                    new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, r.getId()));
            item.put("menuIds", rms.stream().map(SysRoleMenu::getMenuId).collect(Collectors.toList()));
            return item;
        }).collect(Collectors.toList());
    }

    @Transactional
    public Long createRole(Map<String, Object> req) {
        SysRole role = new SysRole();
        role.setName((String) req.get("name"));
        role.setCode((String) req.get("code"));
        role.setDescription((String) req.getOrDefault("description", ""));
        role.setSort(req.get("sort") != null ? ((Number) req.get("sort")).intValue() : 0);
        role.setStatus(1);
        roleMapper.insert(role);
        saveRoleMenus(role.getId(), req);
        return role.getId();
    }

    public void updateRole(Long id, Map<String, Object> req) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) throw new BusinessException("Role not found");
        if (req.containsKey("name")) role.setName((String) req.get("name"));
        if (req.containsKey("code")) role.setCode((String) req.get("code"));
        if (req.containsKey("description")) role.setDescription((String) req.get("description"));
        roleMapper.updateById(role);
        saveRoleMenus(id, req);
    }

    public void deleteRole(Long id) {
        roleMapper.deleteById(id);
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
    }

    private void saveRoleMenus(Long roleId, Map<String, Object> req) {
        if (req.containsKey("menuIds")) {
            roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
            List<Integer> menuIds = (List<Integer>) req.get("menuIds");
            if (menuIds != null) {
                for (Integer mid : menuIds) {
                    SysRoleMenu rm = new SysRoleMenu();
                    rm.setRoleId(roleId);
                    rm.setMenuId(mid.longValue());
                    roleMenuMapper.insert(rm);
                }
            }
        }
    }

    // ==================== Menus ====================

    public List<Map<String, Object>> listMenus() {
        List<SysMenu> all = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSort));
        // menu_id -> 授权它的角色集合（distinct），用于展示"被几个角色勾选"及删除影响面
        Map<Long, Set<Long>> roleSetByMenu = roleMenuMapper.selectList(null).stream()
                .collect(Collectors.groupingBy(SysRoleMenu::getMenuId,
                        Collectors.mapping(SysRoleMenu::getRoleId, Collectors.toSet())));
        return buildMenuTree(all, 0L, roleSetByMenu);
    }

    private List<Map<String, Object>> buildMenuTree(List<SysMenu> all, Long parentId,
            Map<Long, Set<Long>> roleSetByMenu) {
        return all.stream().filter(m -> m.getParentId() != null && m.getParentId().equals(parentId)).map(m -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", m.getId());
            item.put("name", m.getName());
            item.put("permission", m.getPermission());
            item.put("path", m.getPath());
            item.put("icon", m.getIcon());
            item.put("type", m.getType());
            item.put("sort", m.getSort());
            item.put("parentId", m.getParentId());
            item.put("visible", m.getVisible());
            item.put("component", m.getComponent());
            item.put("query", m.getQuery());
            item.put("status", m.getStatus());
            Set<Long> direct = roleSetByMenu.getOrDefault(m.getId(), Collections.emptySet());
            item.put("roleCount", direct.size());                                        // 被几个角色直接勾选
            item.put("subtreeRoles", collectSubtreeRoles(m.getId(), all, roleSetByMenu).size()); // 含子孙去重，删除影响角色数
            item.put("children", buildMenuTree(all, m.getId(), roleSetByMenu));
            return item;
        }).collect(Collectors.toList());
    }

    /** 收集某节点及其全部子孙被授权的角色集合（distinct） */
    private Set<Long> collectSubtreeRoles(Long nodeId, List<SysMenu> all, Map<Long, Set<Long>> roleSetByMenu) {
        Set<Long> acc = new HashSet<>(roleSetByMenu.getOrDefault(nodeId, Collections.emptySet()));
        for (SysMenu c : all) {
            if (c.getParentId() != null && c.getParentId().equals(nodeId)) {
                acc.addAll(collectSubtreeRoles(c.getId(), all, roleSetByMenu));
            }
        }
        return acc;
    }

    @Transactional
    public Long createMenu(Map<String, Object> req) {
        SysMenu menu = new SysMenu();
        applyMenuFields(menu, req);
        menuMapper.insert(menu);
        return menu.getId();
    }

    public void updateMenu(Long id, Map<String, Object> req) {
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) throw new BusinessException("Menu not found");
        applyMenuFields(menu, req);
        menuMapper.updateById(menu);
    }

    public void deleteMenu(Long id) {
        // 级联删除：递归收集该节点全部子孙 id，一并删除，并清理 sys_role_menu 引用，
        // 避免孤儿按钮仍经权限码查询授出权限。
        List<Long> ids = new ArrayList<>();
        ids.add(id);
        collectSubtreeIds(id, ids);
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getMenuId, ids));
        menuMapper.deleteBatchIds(ids);
    }

    private void collectSubtreeIds(Long parentId, List<Long> out) {
        List<SysMenu> children = menuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, parentId));
        for (SysMenu c : children) {
            out.add(c.getId());
            collectSubtreeIds(c.getId(), out);
        }
    }

    private void applyMenuFields(SysMenu menu, Map<String, Object> req) {
        if (req.containsKey("name")) menu.setName((String) req.get("name"));
        if (req.containsKey("permission")) menu.setPermission((String) req.get("permission"));
        if (req.containsKey("path")) menu.setPath((String) req.get("path"));
        if (req.containsKey("component")) menu.setComponent((String) req.get("component"));
        if (req.containsKey("query")) menu.setQuery((String) req.get("query"));
        if (req.containsKey("icon")) menu.setIcon((String) req.get("icon"));
        if (req.containsKey("type")) menu.setType(((Number) req.get("type")).intValue());
        if (req.containsKey("sort")) menu.setSort(((Number) req.get("sort")).intValue());
        if (req.containsKey("parentId")) menu.setParentId(req.get("parentId") != null ? ((Number) req.get("parentId")).longValue() : 0L);
        if (req.containsKey("visible")) menu.setVisible(((Number) req.get("visible")).intValue());
        if (req.containsKey("status")) menu.setStatus(((Number) req.get("status")).intValue());
    }

    // ==================== Config ====================

    public Map<String, Object> listConfigs(String keyword, int page, int size) {
        LambdaQueryWrapper<SysConfig> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            qw.like(SysConfig::getConfigKey, keyword);
        }
        qw.orderByAsc(SysConfig::getConfigKey);
        IPage<SysConfig> p = configMapper.selectPage(new Page<>(page, size), qw);
        List<Map<String, Object>> records = p.getRecords().stream().map(c -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("configKey", c.getConfigKey());
            item.put("configValue", c.getConfigValue());
            item.put("remark", c.getRemark());
            return item;
        }).collect(Collectors.toList());
        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", p.getTotal());
        result.put("size", p.getSize());
        result.put("current", p.getCurrent());
        result.put("pages", p.getPages());
        return result;
    }

    public void updateConfig(Long id, Map<String, Object> req) {
        SysConfig config = configMapper.selectById(id);
        if (config == null) throw new BusinessException("Config not found");
        if (req.containsKey("configValue")) config.setConfigValue((String) req.get("configValue"));
        configMapper.updateById(config);
    }

    public List<Map<String, Object>> listPublicConfigs() {
        // 只暴露用于展示的公开配置，避免泄露初始密码等敏感项
        List<String> publicKeys = List.of("system.name", "system.icp", "system.contact_email");
        return configMapper.selectList(null).stream()
                .filter(c -> publicKeys.contains(c.getConfigKey()))
                .map(c -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("configKey", c.getConfigKey());
                    item.put("configValue", c.getConfigValue());
                    return item;
                }).collect(Collectors.toList());
    }

    // ==================== Dictionary ====================

    public List<Map<String, Object>> listDicts() {
        return dictMapper.selectList(null).stream().map(d -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", d.getId());
            item.put("dictCode", d.getDictCode());
            item.put("dictName", d.getDictName());
            item.put("description", d.getDescription());
            item.put("status", d.getStatus());
            return item;
        }).collect(Collectors.toList());
    }

    public Map<String, Object> getDictWithItems(String code) {
        SysDict dict = dictMapper.selectOne(new LambdaQueryWrapper<SysDict>().eq(SysDict::getDictCode, code));
        Map<String, Object> result = new HashMap<>();
        if (dict != null) {
            result.put("id", dict.getId());
            result.put("dictCode", dict.getDictCode());
            result.put("dictName", dict.getDictName());
        }
        List<Map<String, Object>> items = dictItemMapper.selectList(
                new LambdaQueryWrapper<SysDictItem>().eq(SysDictItem::getDictCode, code)
                        .orderByAsc(SysDictItem::getSort)).stream().map(i -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", i.getId());
            item.put("itemLabel", i.getItemLabel());
            item.put("itemValue", i.getItemValue());
            item.put("sort", i.getSort());
            item.put("defaultFlag", i.getDefaultFlag());
            return item;
        }).collect(Collectors.toList());
        result.put("items", items);
        return result;
    }

    public void createDictItem(Map<String, Object> req) {
        SysDictItem item = new SysDictItem();
        item.setDictCode((String) req.get("dictCode"));
        item.setItemLabel((String) req.get("itemLabel"));
        item.setItemValue((String) req.get("itemValue"));
        item.setSort(req.get("sort") != null ? ((Number) req.get("sort")).intValue() : 0);
        item.setStatus(1);
        dictItemMapper.insert(item);
    }

    public void updateDictItem(Long id, Map<String, Object> req) {
        SysDictItem item = dictItemMapper.selectById(id);
        if (item == null) throw new BusinessException("Dict item not found");
        if (req.containsKey("itemLabel")) item.setItemLabel((String) req.get("itemLabel"));
        if (req.containsKey("itemValue")) item.setItemValue((String) req.get("itemValue"));
        if (req.containsKey("sort")) item.setSort(((Number) req.get("sort")).intValue());
        dictItemMapper.updateById(item);
    }

    public void deleteDictItem(Long id) { dictItemMapper.deleteById(id); }

    // ==================== Operation Logs ====================

    public Map<String, Object> listLogs(String keyword, String module, String startDate, String endDate, int page, int size) {
        LambdaQueryWrapper<SysOperationLog> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            qw.like(SysOperationLog::getUsername, keyword);
        }
        if (module != null && !module.isEmpty()) {
            qw.eq(SysOperationLog::getModule, module);
        }
        if (startDate != null && !startDate.isEmpty()) {
            qw.ge(SysOperationLog::getCreateTime, startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            qw.le(SysOperationLog::getCreateTime, endDate + " 23:59:59");
        }
        qw.orderByDesc(SysOperationLog::getCreateTime);
        IPage<SysOperationLog> p = operationLogMapper.selectPage(new Page<>(page, size), qw);
        List<Map<String, Object>> records = p.getRecords().stream().map(log -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", log.getId());
            item.put("username", log.getUsername());
            item.put("operation", log.getOperation());
            item.put("module", log.getModule());
            item.put("requestIp", log.getRequestIp());
            item.put("requestMethod", log.getRequestMethod());
            item.put("requestUrl", log.getRequestUrl());
            item.put("requestParams", log.getRequestParams());
            item.put("result", log.getResult());
            item.put("duration", log.getDuration());
            item.put("createTime", log.getCreateTime() != null ? log.getCreateTime().toString() : null);
            return item;
        }).collect(Collectors.toList());
        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", p.getTotal());
        result.put("size", p.getSize());
        result.put("current", p.getCurrent());
        result.put("pages", p.getPages());
        return result;
    }

    // ==================== Announcements ====================

    public Map<String, Object> listAnnouncements(int page, int size) {
        IPage<Announcement> p = announcementMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Announcement>().orderByDesc(Announcement::getCreateTime));
        List<Map<String, Object>> records = p.getRecords().stream().map(a -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", a.getId());
            item.put("title", a.getTitle());
            item.put("content", a.getContent());
            item.put("type", a.getType());
            item.put("targetRoles", a.getTargetRoles());
            item.put("topFlag", a.getTopFlag());
            item.put("status", a.getStatus());
            item.put("publishTime", a.getPublishTime() != null ? a.getPublishTime().toString() : null);
            item.put("createTime", a.getCreateTime() != null ? a.getCreateTime().toString() : null);
            return item;
        }).collect(Collectors.toList());
        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", p.getTotal());
        result.put("size", p.getSize());
        result.put("current", p.getCurrent());
        result.put("pages", p.getPages());
        return result;
    }

    @Transactional
    public Long createAnnouncement(Map<String, Object> req) {
        Announcement a = new Announcement();
        String content = (String) req.get("content");
        // 公告不再单独填写标题 — 由内容自动生成，满足数据库 NOT NULL 约束
        String title = (String) req.get("title");
        a.setTitle(title != null && !title.trim().isEmpty() ? title.trim() : deriveTitle(content));
        a.setContent(content);
        a.setType((String) req.getOrDefault("type", "general"));
        a.setTargetRoles((String) req.getOrDefault("targetRoles", "all"));
        // Handle topFlag: may come as Integer, BigDecimal, or other Number type
        Object topFlag = req.get("topFlag");
        if (topFlag instanceof Number) {
            a.setTopFlag(((Number) topFlag).intValue());
        } else {
            a.setTopFlag(0);
        }
        a.setStatus(0);
        if (req.containsKey("publishTime") && req.get("publishTime") != null) {
            String pt = (String) req.get("publishTime");
            if (!pt.isEmpty()) {
                try { a.setPublishTime(LocalDateTime.parse(pt)); } catch (Exception ignored) {}
            }
        }
        // createBy is optional, let FK handle it (ON DELETE SET NULL)
        a.setCreateBy(null);
        announcementMapper.insert(a);
        return a.getId();
    }

    /** 由公告正文自动生成标题（取前 30 个有效字符） */
    private String deriveTitle(String content) {
        if (content == null) return "系统公告";
        String clean = content.replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) return "系统公告";
        return clean.length() > 30 ? clean.substring(0, 30) + "…" : clean;
    }

    public void updateAnnouncement(Long id, Map<String, Object> req) {
        Announcement a = announcementMapper.selectById(id);
        if (a == null) throw new BusinessException("Announcement not found");
        if (req.containsKey("title")) a.setTitle((String) req.get("title"));
        if (req.containsKey("content")) a.setContent((String) req.get("content"));
        if (req.containsKey("type")) a.setType((String) req.get("type"));
        if (req.containsKey("targetRoles")) a.setTargetRoles((String) req.get("targetRoles"));
        if (req.containsKey("topFlag")) {
            Object tf = req.get("topFlag");
            a.setTopFlag(tf instanceof Number ? ((Number) tf).intValue() : 0);
        }
        if (req.containsKey("status")) a.setStatus((Integer) req.get("status"));
        announcementMapper.updateById(a);
    }

    public void deleteAnnouncement(Long id) { announcementMapper.deleteById(id); }

    @Transactional
    public void publishAnnouncement(Long id) {
        Announcement a = announcementMapper.selectById(id);
        if (a == null) throw new BusinessException("Announcement not found");
        a.setStatus(1);
        a.setPublishTime(LocalDateTime.now());
        announcementMapper.updateById(a);

        // Send notification to all readers
        List<Reader> allReaders = readerMapper.selectList(null);
        for (Reader reader : allReaders) {
            Notification n = new Notification();
            n.setReaderId(reader.getId());
            n.setTitle("系统公告");
            String c = a.getContent();
            n.setContent(c.length() > 80 ? c.substring(0, 80) + "…" : c);
            n.setType("system");
            n.setRelatedId(id);
            n.setReadFlag(0);
            notificationMapper.insert(n);
        }
    }

    // ==================== Backup ====================

    public List<Map<String, Object>> listBackups() {
        return backupMapper.selectList(new LambdaQueryWrapper<SysBackup>()
                .orderByDesc(SysBackup::getCreateTime)).stream().map(b -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", b.getId());
            item.put("fileName", b.getFileName());
            item.put("fileSize", b.getFileSize());
            item.put("fileSizeDisplay", b.getFileSize() != null ?
                    String.format("%.2f MB", b.getFileSize() / 1048576.0) : "0 MB");
            item.put("backupType", b.getBackupType());
            item.put("backupStatus", b.getBackupStatus());
            item.put("createTime", b.getCreateTime() != null ? b.getCreateTime().toString() : null);
            return item;
        }).collect(Collectors.toList());
    }

    /** 手动备份：调用 mysqldump 导出整库到 backup-dir */
    public Map<String, Object> createBackup() {
        Path dir = Paths.get(backupDir);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new BusinessException("无法创建备份目录: " + e.getMessage());
        }
        String fileName = "library_backup_" + DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").format(LocalDateTime.now()) + ".sql";
        Path target = dir.resolve(fileName);
        // 失败时抛 BusinessException，不落库
        runMysqldump(target);

        SysBackup backup = new SysBackup();
        backup.setFileName(fileName);
        backup.setFilePath(target.toAbsolutePath().toString());
        backup.setFileSize(safeSize(target));
        backup.setBackupType("manual");
        backup.setBackupStatus(1);
        backupMapper.insert(backup);

        Map<String, Object> result = new HashMap<>();
        result.put("id", backup.getId());
        result.put("fileName", fileName);
        result.put("fileSize", backup.getFileSize());
        result.put("fileSizeDisplay", String.format("%.2f MB", backup.getFileSize() / 1048576.0));
        result.put("backupType", backup.getBackupType());
        result.put("backupStatus", backup.getBackupStatus());
        result.put("createTime", backup.getCreateTime() != null ? backup.getCreateTime().toString() : null);
        return result;
    }

    /** 下载备份文件（流式输出到响应） */
    public void downloadBackup(Long id, HttpServletResponse response) throws IOException {
        SysBackup backup = backupMapper.selectById(id);
        if (backup == null) throw new BusinessException("备份记录不存在");
        Path file = Paths.get(backup.getFilePath());
        if (!Files.exists(file)) throw new BusinessException("备份文件不存在，可能已被清理");
        response.setContentType("application/sql;charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename*=UTF-8''" + URLEncoder.encode(backup.getFileName(), StandardCharsets.UTF_8).replace("+", "%20"));
        response.setContentLengthLong(Files.size(file));
        Files.copy(file, response.getOutputStream());
        response.getOutputStream().flush();
    }

    /** 恢复备份：用 mysql 客户端导入 sql 文件（覆盖当前库） */
    public void restoreBackup(Long id) {
        SysBackup backup = backupMapper.selectById(id);
        if (backup == null) throw new BusinessException("备份记录不存在");
        if (backup.getBackupStatus() == null || backup.getBackupStatus() != 1) {
            throw new BusinessException("仅可恢复成功的备份");
        }
        Path file = Paths.get(backup.getFilePath());
        if (!Files.exists(file)) throw new BusinessException("备份文件不存在");

        ProcessBuilder pb = new ProcessBuilder(
                mysqlClientPath,
                "--host=" + mysqlHost,
                "--port=" + mysqlPort,
                "--user=" + mysqlUser,
                "--password=" + mysqlPassword,
                "--default-character-set=utf8mb4",
                mysqlDb);
        pb.redirectErrorStream(true);
        pb.redirectInput(file.toFile());
        try {
            Process process = pb.start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (process.waitFor() != 0) {
                throw new BusinessException("数据库恢复失败: " + truncate(output));
            }
        } catch (IOException e) {
            throw new BusinessException("无法启动 mysql 客户端: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("数据库恢复被中断");
        }
    }

    /** 删除备份：删物理文件 + 记录 */
    public void deleteBackup(Long id) {
        SysBackup backup = backupMapper.selectById(id);
        if (backup == null) throw new BusinessException("备份记录不存在");
        try {
            Files.deleteIfExists(Paths.get(backup.getFilePath()));
        } catch (IOException ignored) {
            // 物理文件已不存在时忽略
        }
        backupMapper.deleteById(id);
    }

    /**
     * 执行 mysqldump：stdout 重定向到备份文件（避免把 stderr 的警告混入 SQL），
     * stderr 单独捕获，失败时随异常返回。
     */
    private void runMysqldump(Path target) {
        Path errFile = target.resolveSibling(target.getFileName().toString() + ".err");
        ProcessBuilder pb = new ProcessBuilder(
                mysqlDumpPath,
                "--host=" + mysqlHost,
                "--port=" + mysqlPort,
                "--user=" + mysqlUser,
                "--password=" + mysqlPassword,
                "--single-transaction",
                "--default-character-set=utf8mb4",
                "--routines",
                "--databases",
                mysqlDb);
        pb.redirectOutput(target.toFile());
        pb.redirectError(errFile.toFile());
        try {
            Process process = pb.start();
            if (process.waitFor() != 0) {
                throw new BusinessException("mysqldump 执行失败: " + truncate(readText(errFile)));
            }
        } catch (IOException e) {
            throw new BusinessException("无法启动 mysqldump: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("备份被中断");
        } finally {
            try { Files.deleteIfExists(errFile); } catch (IOException ignored) { }
        }
    }

    private long safeSize(Path p) {
        try { return Files.size(p); } catch (IOException e) { return 0L; }
    }

    private String readText(Path p) {
        try { return new String(Files.readAllBytes(p), StandardCharsets.UTF_8); }
        catch (IOException e) { return ""; }
    }

    private String truncate(String s) {
        if (s == null) return "";
        return s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }
}
