// 品牌入场动画的播放判定（模块级内存状态）。
//
// 需求：
//   刷新登录页             → 播放
//   注册页返回登录页       → 不播放
//   退出登录回到登录页     → 不播放
//
// 关键区分「整页刷新」与「SPA 路由跳转」：
//   整页刷新 = 所有 JS 模块重新求值，本模块状态清零 → 重新允许播放；
//   SPA 跳转 = 模块在浏览器缓存中保留，状态延续 → 不再播放。
// 配合 router 首次导航记录「首个路由是否为 /login」，避免从注册页/已登录页等入口
// 首次进入登录页时误播。

let firstNavHandled = false
let entranceAllowed = false
let entrancePlayed = false

/** router 首次导航时调用：仅当本页会话第一个路由就是登录页（或根入口），才允许入场动画 */
export function noteFirstNav(path: string): void {
  if (firstNavHandled) return
  firstNavHandled = true
  entranceAllowed = path === '/login' || path === '/'
}

/** Login 挂载时调用：本次是否应播放；播放后本会话内不再重复 */
export function shouldPlayBrandEntrance(): boolean {
  if (!entranceAllowed || entrancePlayed) return false
  entrancePlayed = true
  return true
}
