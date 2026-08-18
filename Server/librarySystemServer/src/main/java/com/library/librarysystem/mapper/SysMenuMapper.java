package com.library.librarysystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.library.librarysystem.entity.SysMenu;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 查询某用户拥有的全部按钮权限码 (sys_role_menu → sys_menu.permission)
     * 管理员拥有全部菜单，因此拥有全部权限码。
     */
    @Select("SELECT DISTINCT m.permission FROM sys_menu m " +
            "JOIN sys_role_menu rm ON rm.menu_id = m.id " +
            "JOIN sys_user_role ur ON ur.role_id = rm.role_id " +
            "WHERE ur.user_id = #{userId} AND m.permission IS NOT NULL AND m.permission != ''")
    List<String> selectPermissionCodesByUserId(@Param("userId") Long userId);

    /**
     * 查询某用户被授权的全部顶级菜单 ID（任意层级授权都归并到顶级祖先）。
     * 仅返回 visible=1 的顶级菜单 —— visible=0 的模块从侧边栏隐藏（路由仍可达）。
     */
    @Select("SELECT DISTINCT t.top_id FROM ( " +
            "  SELECT m.id, " +
            "    CASE WHEN m.parent_id = 0 THEN m.id " +
            "         WHEN p.parent_id = 0 THEN p.id " +
            "         ELSE gp.id END AS top_id " +
            "  FROM sys_menu m " +
            "  LEFT JOIN sys_menu p  ON p.id  = m.parent_id " +
            "  LEFT JOIN sys_menu gp ON gp.id = p.parent_id " +
            ") t " +
            "JOIN sys_role_menu rm ON rm.menu_id = t.id " +
            "JOIN sys_user_role ur  ON ur.role_id = rm.role_id " +
            "JOIN sys_menu top ON top.id = t.top_id " +
            "WHERE ur.user_id = #{userId} AND t.top_id IS NOT NULL AND top.visible = 1")
    List<Long> selectTopMenuIdsByUserId(@Param("userId") Long userId);
}
