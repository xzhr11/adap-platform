import { reactive } from 'vue'

// 极简全局提示，替代第三方组件库，保持界面风格统一
export const toastState = reactive({ list: [] })

let seed = 0

export function toast(message, type = 'error') {
  const id = ++seed
  toastState.list.push({ id, message, type })
  setTimeout(() => {
    const index = toastState.list.findIndex((item) => item.id === id)
    if (index > -1) toastState.list.splice(index, 1)
  }, 3200)
}

export function toastSuccess(message) {
  toast(message, 'success')
}
