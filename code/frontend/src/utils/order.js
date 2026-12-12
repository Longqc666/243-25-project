export const orderStates = { VALID: '有效', CANCELLED: '已取消', COMPLETED: '已完成' }

export function displayTime(value) {
  return value ? value.replace('T', ' ').slice(0, 19) : '—'
}

export function money(value) {
  return value == null ? '—' : '¥' + Number(value).toFixed(2)
}
