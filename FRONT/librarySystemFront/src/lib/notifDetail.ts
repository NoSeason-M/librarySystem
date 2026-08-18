// 通知详情弹窗的共享状态：任何入口（读者通知页 / 顶栏铃铛下拉 / 铃铛全量列表）
// 点击某条通知时，把该条通知写入 selectedNotif 并请求弹窗，由 NotifDetailPopup 统一展示。
import { ref } from 'vue'
import type { NotifItem } from '../api/notifications'
import { requestPopup, closePopup } from './popupCoordinator'

export const selectedNotif = ref<NotifItem | null>(null)

export function openNotifDetail(n: NotifItem) {
  selectedNotif.value = n
  requestPopup('notifDetail')
}

export function closeNotifDetail() {
  selectedNotif.value = null
  closePopup('notifDetail')
}
