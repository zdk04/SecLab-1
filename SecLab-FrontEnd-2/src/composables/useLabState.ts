/**
 * useLabState - 全局靶机运行状态（跨组件共享）
 *
 * 用于 Module 页面 → FloatingChatButton / FloatingChat 的状态传递：
 *   - currentLabContainer : 当前运行的靶机容器名（空字符串=未启动）
 *   - labStartTime        : 靶机启动时刻
 *   - setLabRunning(name) : 靶机启动时调用
 *   - clearLab()          : 靶机关闭时调用
 */
import { ref } from 'vue'

// 容器名 → 对人类友好的标签
export const CONTAINER_NAMES: Record<number, string> = {
  1: 'sqli-lab-web-1',
  2: 'xss-lab-web-1',
  3: 'csrf-lab-web-1',
  4: 'cmd-inject-web-1',
  5: 'upload-lab-web-1',
  6: 'dir-lab-web-1',
}

/** 当前靶机容器名，空字符串表示未启动 */
export const currentLabContainer = ref<string>('')

/** 靶机启动时刻 */
export const labStartTime = ref<Date | null>(null)

/** 靶机启动 */
export function setLabRunning(containerName: string) {
  currentLabContainer.value = containerName
  labStartTime.value = new Date()
}

/** 靶机关闭 */
export function clearLab() {
  currentLabContainer.value = ''
  labStartTime.value = null
}

