import type { Directive } from 'vue'

/**
 * 读取当前登录用户的按钮权限码（登录/刷新时由后端写入 localStorage）。
 * - 返回数组 = 已记录权限（可能是空数组，表示该角色确实无任何按钮权限）。
 * - 返回 null = localStorage 里根本没有 permissions 键（登录早于权限功能的旧会话）。
 */
export function getPermissions(): string[] | null {
  const raw = localStorage.getItem('permissions')
  if (raw === null) return null
  try {
    return JSON.parse(raw) as string[]
  } catch {
    return null
  }
}

/**
 * 判断当前用户是否拥有指定权限码。
 * - 无权限码（undefined/''）视为放行——用于不对应任何按钮权限的元素。
 * - 传入数组表示"拥有其中任意一个"（OR）——用于创建/编辑共用的表单提交按钮。
 * - localStorage 无 permissions 键（旧会话）时放行：正常流程下路由守卫会用
 *   /auth/me 回填真实权限；若后端暂不可达也避免整页按钮消失，后端仍按权限码 403 兜底。
 */
/**
 * 读取当前用户被授权的顶级菜单 ID（登录/刷新时由后端写入 localStorage）。
 * - 返回数组 = 已记录授权（可能是空数组）。
 * - 返回 null = localStorage 里根本没有 menus 键（登录早于本功能的旧会话）。
 */
export function getMenus(): number[] | null {
  const raw = localStorage.getItem('menus')
  if (raw === null) return null
  try {
    return JSON.parse(raw) as number[]
  } catch {
    return null
  }
}

/**
 * 判断某顶级菜单（模块）是否对当前用户可见。
 * - 无 menuId 视为放行。
 * - localStorage 无 menus 键（旧会话）时放行：正常流程下路由守卫会用
 *   /auth/me 回填真实授权；后端接口仍按权限码/角色 403 兜底。
 */
export function hasMenu(id?: number): boolean {
  if (!id) return true
  const owned = getMenus()
  if (owned === null) return true
  return owned.includes(id)
}

export function hasPerm(code?: string | string[]): boolean {
  if (!code || (Array.isArray(code) && code.length === 0)) return true
  const owned = getPermissions()
  if (owned === null) return true
  const codes = Array.isArray(code) ? code : [code]
  return codes.some((c) => owned.includes(c))
}

/**
 * v-perm 指令：元素挂载时若无对应权限码则从 DOM 移除。
 * 用法：`<button v-perm="'book:create'">新增</button>` / `<button v-perm="['publisher:create','publisher:edit']">保存</button>`
 */
export const vPerm: Directive<HTMLElement, string | string[]> = {
  mounted(el, binding) {
    if (!hasPerm(binding.value)) el.remove()
  },
}
