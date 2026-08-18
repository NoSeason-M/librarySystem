// 全局弹窗协调器：保证同一时刻只有一个全局弹窗（系统公告 / 预约到书提醒 / 通知详情）展示，
// 其余进入队列，当前弹窗关闭后再依次展示。优先级：预约到书提醒 > 通知详情 > 公告。
import { ref } from 'vue'

export type PopupName = 'announcement' | 'reservationReady' | 'notifDetail'

export const activePopup = ref<PopupName | null>(null)
const queue: PopupName[] = []

export function requestPopup(name: PopupName) {
  if (activePopup.value === null) {
    activePopup.value = name
  } else if (activePopup.value !== name && !queue.includes(name)) {
    queue.push(name)
  }
}

export function closePopup(name: PopupName) {
  if (activePopup.value === name) {
    activePopup.value = next()
  }
}

// 出队时预约到书提醒优先，其次通知详情
function next(): PopupName | null {
  const resIdx = queue.indexOf('reservationReady')
  if (resIdx >= 0) return queue.splice(resIdx, 1)[0]
  const ndIdx = queue.indexOf('notifDetail')
  if (ndIdx >= 0) return queue.splice(ndIdx, 1)[0]
  return queue.shift() ?? null
}
