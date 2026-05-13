<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getUserInfo } from '../../../api'
import {
  DEMO_PROFILE_STORAGE_KEY,
  getStoredStudentNumber,
  getStoredToken,
  LIN_ZONGHENG_DEMO_STUDENT_NUMBER,
} from '../../../auth'
import { DEMO_ADMIN_CLASS_NAMES, DEMO_ADMIN_SPOTLIGHT_STUDENTS } from '../../../mock/adminPresentation'
import { PRESENTATION_STUDENTS } from '../../../mock/presentationStudents'
import type { User } from '../../../types/user'
import type { ScoreboardFilters, UserScore } from './types'

type LoginDisplayUser = {
  userName?: string
  userStudentNumber?: string
  userClass?: string
}

const experimentPool = [
  'SQL注入实战',
  'XSS防护分析',
  '文件上传绕过',
  '命令注入绕过训练',
  '逆向基础训练',
  '应急响应演练',
  '权限提升实验',
  '密码学基础训练',
]

const LIN_ZONGHENG_SCORE: UserScore = {
  id: 29,
  studentNumber: LIN_ZONGHENG_DEMO_STUDENT_NUMBER,
  username: '林宗恒',
  totalScore: 917,
  completedTasks: 21,
  class: '网络安全232班',
  rank: 4,
  recentActivity: {
    date: '2026-04-07',
    experimentName: '命令注入绕过训练',
    score: 78,
  },
}

const demoScoreboardUsers: UserScore[] = [
  {
    id: 1,
    studentNumber: '202323200001',
    username: '陈思远',
    totalScore: 968,
    completedTasks: 24,
    class: '网络安全232班',
    rank: 1,
    recentActivity: { date: '2026-04-04', experimentName: 'SQL注入实战', score: 92 },
  },
  {
    id: 2,
    studentNumber: '202323100001',
    username: '周书铭',
    totalScore: 951,
    completedTasks: 23,
    class: '网络安全231班',
    rank: 2,
    recentActivity: { date: '2026-04-05', experimentName: 'XSS防护分析', score: 86 },
  },
  {
    id: 3,
    studentNumber: '202323300001',
    username: '林一鸣',
    totalScore: 934,
    completedTasks: 22,
    class: '信息安全231班',
    rank: 3,
    recentActivity: { date: '2026-04-06', experimentName: '文件上传绕过', score: 88 },
  },
  LIN_ZONGHENG_SCORE,
  {
    id: 5,
    studentNumber: '202323200003',
    username: '王嘉豪',
    totalScore: 900,
    completedTasks: 20,
    class: '网络安全232班',
    rank: 5,
    recentActivity: { date: '2026-04-08', experimentName: '应急响应演练', score: 63 },
  },
  {
    id: 6,
    studentNumber: '202323100002',
    username: '何宇安',
    totalScore: 883,
    completedTasks: 19,
    class: '网络安全231班',
    rank: 6,
    recentActivity: { date: '2026-04-09', experimentName: '权限提升实验', score: 82 },
  },
  {
    id: 7,
    studentNumber: '202323100003',
    username: '许若彤',
    totalScore: 866,
    completedTasks: 18,
    class: '网络安全231班',
    rank: 7,
    recentActivity: { date: '2026-04-10', experimentName: 'SQL注入实战', score: 74 },
  },
  {
    id: 8,
    studentNumber: '202323300002',
    username: '姜嘉宁',
    totalScore: 849,
    completedTasks: 17,
    class: '信息安全231班',
    rank: 8,
    recentActivity: { date: '2026-04-11', experimentName: 'XSS防护分析', score: 79 },
  },
  {
    id: 9,
    studentNumber: '202321048592',
    username: '梁诗涵',
    totalScore: 832,
    completedTasks: 16,
    class: '网络安全232班',
    rank: 9,
    recentActivity: { date: '2026-04-12', experimentName: '文件上传绕过', score: 81 },
  },
  {
    id: 10,
    studentNumber: '202321043519',
    username: '罗一鸣',
    totalScore: 815,
    completedTasks: 15,
    class: '信息安全231班',
    rank: 10,
    recentActivity: { date: '2026-04-13', experimentName: '密码学基础训练', score: 76 },
  },
]

const preferredNames = [
  '陈思远',
  '周书铭',
  '林一鸣',
  '刘子涵',
  '王嘉豪',
  '何宇安',
  '许若彤',
  '姜嘉宁',
]

const experimentTypes = ['全部', ...experimentPool]
const classes = DEMO_ADMIN_CLASS_NAMES

const buildScoreboardUsers = (): UserScore[] => {
  const spotlightMap = new Map(
    DEMO_ADMIN_SPOTLIGHT_STUDENTS.map((item) => [item.userStudentNumber, item]),
  )

  const orderedStudents = [
    ...preferredNames
      .map((name) => PRESENTATION_STUDENTS.find((item) => item.userName === name))
      .filter((item): item is NonNullable<typeof item> => Boolean(item)),
    ...PRESENTATION_STUDENTS.filter((item) => !preferredNames.includes(item.userName)),
  ].slice(0, 20)

  return orderedStudents.map((student, index) => {
    const spotlight = spotlightMap.get(student.userStudentNumber)
    return {
      id: student.userId,
      studentNumber: student.userStudentNumber,
      username: student.userName,
      totalScore: 968 - index * 17,
      completedTasks: Math.max(10, 24 - index),
      class: student.userClass,
      rank: index + 1,
      recentActivity: {
        date: `2026-04-${String(((index + 3) % 28) + 1).padStart(2, '0')}`,
        experimentName: experimentPool[index % experimentPool.length],
        score: spotlight?.progress || Math.max(72, 98 - index),
      },
    }
  })
}

const recalculateRanks = (userList: UserScore[]) =>
  userList.map((user, index) => ({
    ...user,
    rank: index + 1,
  }))

const scores = ref<UserScore[]>(recalculateRanks(buildScoreboardUsers()))
const filters = ref<ScoreboardFilters>({
  timeRange: 'all',
  experimentType: '',
  className: '',
})

const currentUser = ref<UserScore>(
  {
    id: 0,
    studentNumber: '',
    username: '当前用户',
    totalScore: 0,
    completedTasks: 0,
    class: '',
    rank: 0,
    recentActivity: {
      date: '--',
      experimentName: '暂无学习记录',
      score: 0,
    },
  },
)

const isLoaded = ref(false)
const isDemoScoreboardUser = ref(false)

const currentUserLevel = computed(() => (
  isDemoScoreboardUser.value ? 4 : Math.max(1, Math.floor(currentUser.value.totalScore / 100))
))

function isDemoMarkerActive() {
  if (typeof window === 'undefined') return false
  return (
    window.sessionStorage.getItem(DEMO_PROFILE_STORAGE_KEY) === LIN_ZONGHENG_DEMO_STUDENT_NUMBER ||
    window.localStorage.getItem(DEMO_PROFILE_STORAGE_KEY) === LIN_ZONGHENG_DEMO_STUDENT_NUMBER
  )
}

function isDemoStudentNumber(value?: string | null) {
  return String(value || '').trim() === LIN_ZONGHENG_DEMO_STUDENT_NUMBER
}

const readLoginDisplayUser = (): LoginDisplayUser => {
  if (typeof window === 'undefined') {
    return {}
  }

  const candidateKeys = ['userInfo', 'currentUser', 'user', 'loginUser', 'loginData', 'tokenUser', 'studentInfo']
  const storages = [window.localStorage, window.sessionStorage]

  const parseValue = (raw: string) => {
    const text = raw.trim()
    if (!text) return null
    if ((text.startsWith('{') && text.endsWith('}')) || (text.startsWith('[') && text.endsWith(']'))) {
      try {
        return JSON.parse(text)
      } catch {
        return null
      }
    }
    return null
  }

  for (const storage of storages) {
    for (const key of candidateKeys) {
      const raw = storage.getItem(key)
      if (!raw) continue

      const parsed = parseValue(raw)
      const queue = [parsed]

      while (queue.length) {
        const current = queue.shift()
        if (!current || typeof current !== 'object') continue

        const record = current as Record<string, unknown>
        if (record.data) queue.push(record.data)
        if (record.loginData) queue.push(record.loginData)

        const userName = [record.userName, record.username, record.name]
          .map((item) => (item === null || item === undefined ? '' : String(item).trim()))
          .find(Boolean)
        const userStudentNumber = [record.userStudentNumber, record.studentNumber, record.studentNo, record.account]
          .map((item) => (item === null || item === undefined ? '' : String(item).trim()))
          .find(Boolean)
        const userClass = [record.userClass, record.className, record.class]
          .map((item) => (item === null || item === undefined ? '' : String(item).trim()))
          .find(Boolean)

        if (userName || userStudentNumber || userClass) {
          return {
            userName,
            userStudentNumber,
            userClass,
          }
        }
      }
    }
  }

  return {}
}

const filteredScores = computed(() => {
  let result = [...scores.value]

  if (filters.value.experimentType) {
    result = result.filter(
      (score) => score.recentActivity?.experimentName === filters.value.experimentType,
    )
  }

  if (filters.value.className) {
    result = result.filter((score) => score.class === filters.value.className)
  }

  return recalculateRanks(result)
})

const getRankStyle = (rank: number) => {
  const styles = {
    1: 'bg-gradient-to-r from-yellow-500 to-yellow-300',
    2: 'bg-gradient-to-r from-slate-400 to-slate-300',
    3: 'bg-gradient-to-r from-amber-600 to-amber-500',
  }
  return styles[rank as keyof typeof styles]
}

const isCurrentUser = (score: UserScore) => {
  if (currentUser.value.studentNumber && score.studentNumber) {
    return currentUser.value.studentNumber === score.studentNumber
  }
  return currentUser.value.id === score.id || currentUser.value.username === score.username
}

const applyCurrentUserIdentity = (profile: User | null) => {
  const loginDisplayUser = readLoginDisplayUser()
  const storedStudentNumber = profile?.userStudentNumber || loginDisplayUser.userStudentNumber || getStoredStudentNumber() || ''
  const storedName = profile?.userName?.trim() || loginDisplayUser.userName || ''
  const storedClass = profile?.userClass?.trim() || loginDisplayUser.userClass || ''

  if (isDemoMarkerActive() || isDemoStudentNumber(storedStudentNumber)) {
    isDemoScoreboardUser.value = true
    scores.value = recalculateRanks(demoScoreboardUsers)
    currentUser.value = { ...LIN_ZONGHENG_SCORE, rank: 4 }
    return
  }

  isDemoScoreboardUser.value = false
  scores.value = recalculateRanks(buildScoreboardUsers())

  if (!storedStudentNumber && !storedName) {
    currentUser.value = {
      ...currentUser.value,
      username: '当前用户',
      studentNumber: '',
      class: '',
      totalScore: 0,
      completedTasks: 0,
      rank: 0,
      recentActivity: {
        date: '--',
        experimentName: '暂无学习记录',
        score: 0,
      },
    }
    return
  }

  const matchIndex = scores.value.findIndex(
    (item) =>
      (storedStudentNumber && item.studentNumber === storedStudentNumber) ||
      (storedName && item.username === storedName),
  )

  if (matchIndex >= 0) {
    const matched = scores.value[matchIndex]
    const updated = {
      ...matched,
      id: profile?.userId || matched.id,
      studentNumber: storedStudentNumber || matched.studentNumber,
      username: storedName || matched.username,
      class: storedClass || matched.class,
    }
    const nextScores = [...scores.value]
    nextScores.splice(matchIndex, 1, updated)
    scores.value = recalculateRanks(nextScores)
    currentUser.value = scores.value[matchIndex]
    return
  }

  currentUser.value = {
    ...currentUser.value,
    id: profile?.userId || currentUser.value.id || 0,
    studentNumber: storedStudentNumber,
    username: storedName || '当前用户',
    class: storedClass,
    totalScore: 0,
    completedTasks: 0,
    rank: 0,
    recentActivity: {
      date: '--',
      experimentName: '暂无学习记录',
      score: 0,
    },
  }
}

const loadCurrentUser = async () => {
  const token = getStoredToken()
  if (!token) {
    applyCurrentUserIdentity(null)
    return
  }

  try {
    const response = await getUserInfo(token)
    if ((response.isSuccess === 1 || response.status === 200) && response.data) {
      applyCurrentUserIdentity(response.data)
      return
    }
  } catch (error) {
    console.warn('加载排行榜用户信息失败，改用本地会话信息。', error)
  }

  applyCurrentUserIdentity(null)
}

onMounted(async () => {
  await loadCurrentUser()
  setTimeout(() => {
    isLoaded.value = true
  }, 100)
})
</script>

<template>
  <div class="container-fluid overflow-x-hidden px-4 py-6">
    <div
      class="card mb-6 bg-gradient-to-br from-primary/10 to-transparent shadow-xl backdrop-blur-sm transition-all duration-500 hover:shadow-2xl"
      :class="{ 'translate-y-0 opacity-100': isLoaded, 'translate-y-4 opacity-0': !isLoaded }"
    >
      <div class="card-body">
        <div class="flex items-center gap-6">
          <div class="relative">
            <div
              class="flex h-20 w-20 items-center justify-center rounded-3xl bg-primary/12 text-primary shadow-inner"
            >
              <i class="fas fa-trophy text-3xl"></i>
            </div>
            <div class="absolute -bottom-2 -right-2 rounded-full bg-base-100 p-1 shadow-lg">
              <div class="badge badge-primary">Lv.{{ currentUserLevel }}</div>
            </div>
          </div>

          <div class="flex-1">
            <h2 class="card-title mb-1 text-2xl">{{ currentUser.username }}</h2>
            <div class="flex flex-wrap items-center gap-4 text-base-content/70">
              <div class="flex items-center gap-2">
                <i class="fas fa-users text-primary"></i>
                <span>{{ currentUser.class }}</span>
              </div>
              <div v-if="currentUser.studentNumber" class="flex items-center gap-2">
                <i class="fas fa-id-card text-primary"></i>
                <span>{{ currentUser.studentNumber }}</span>
              </div>
              <div class="flex items-center gap-2">
                <i class="fas fa-tasks text-primary"></i>
                <span>完成任务: {{ currentUser.completedTasks }}</span>
              </div>
            </div>
          </div>

          <div class="rounded-xl bg-base-200 px-6 py-3 text-center">
            <div class="mb-1 text-4xl font-bold text-primary">
              {{ currentUser.rank > 0 ? `#${currentUser.rank}` : '--' }}
            </div>
            <div class="text-sm text-base-content/70">当前排名</div>
          </div>

          <div class="rounded-xl bg-base-200 px-6 py-3 text-center">
            <div class="mb-1 text-4xl font-bold text-primary">{{ currentUser.totalScore }}</div>
            <div class="text-sm text-base-content/70">总分</div>
          </div>
        </div>
      </div>
    </div>

    <div
      class="card mb-6 overflow-hidden bg-base-100 shadow-xl transition-all duration-300 hover:shadow-2xl"
      :class="{ 'translate-y-0 opacity-100': isLoaded, 'translate-y-4 opacity-0': !isLoaded }"
    >
      <div class="card-body">
        <div class="grid grid-cols-1 gap-4 md:grid-cols-3">
          <div class="form-control">
            <label class="label cursor-pointer gap-2">
              <i class="fas fa-calendar text-primary"></i>
              <span class="label-text">时间范围</span>
            </label>
            <select
              v-model="filters.timeRange"
              class="select select-bordered w-full bg-base-100/70 transition-colors hover:bg-base-100"
            >
              <option value="week">本周</option>
              <option value="month">本月</option>
              <option value="all">全部</option>
            </select>
          </div>

          <div class="form-control">
            <label class="label cursor-pointer gap-2">
              <i class="fas fa-flask text-primary"></i>
              <span class="label-text">实验类型</span>
            </label>
            <select
              v-model="filters.experimentType"
              class="select select-bordered w-full bg-base-100/70 transition-colors hover:bg-base-100"
            >
              <option value="">全部</option>
              <option
                v-for="type in experimentTypes.slice(1)"
                :key="type"
                :value="type"
              >
                {{ type }}
              </option>
            </select>
          </div>

          <div class="form-control">
            <label class="label cursor-pointer gap-2">
              <i class="fas fa-users text-primary"></i>
              <span class="label-text">班级</span>
            </label>
            <select
              v-model="filters.className"
              class="select select-bordered w-full bg-base-100/70 transition-colors hover:bg-base-100"
            >
              <option value="">全部</option>
              <option v-for="className in classes" :key="className" :value="className">
                {{ className }}
              </option>
            </select>
          </div>
        </div>
      </div>
    </div>

    <div
      class="card overflow-hidden bg-base-100 shadow-xl transition-all duration-300 hover:shadow-2xl"
      :class="{ 'translate-y-0 opacity-100': isLoaded, 'translate-y-4 opacity-0': !isLoaded }"
    >
      <div class="border-b border-base-200 p-6">
        <h2 class="card-title flex items-center gap-3">
          <i class="fas fa-trophy text-primary"></i>
          排行榜
          <span v-if="filters.className" class="badge badge-primary">{{ filters.className }}</span>
          <span v-if="filters.experimentType" class="badge badge-secondary">{{ filters.experimentType }}</span>
        </h2>
      </div>

      <div class="overflow-x-auto">
        <table class="table table-zebra">
          <thead class="bg-base-200/50">
            <tr>
              <th class="text-center">排名</th>
              <th>用户</th>
              <th>班级</th>
              <th class="text-center">总分</th>
              <th class="text-center">完成任务数</th>
              <th>最近活动</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="(score, index) in filteredScores"
              :key="score.id"
              class="transition-colors hover:bg-base-200"
              :class="{
                'animate-slide-in': isLoaded,
                'bg-primary/5': isCurrentUser(score),
              }"
              :style="{
                animationDelay: `${index * 0.1}s`,
                borderLeft: score.rank <= 3 ? '4px solid' : '',
                borderLeftColor:
                  score.rank === 1
                    ? '#fbbf24'
                    : score.rank === 2
                      ? '#94a3b8'
                      : score.rank === 3
                        ? '#d97706'
                        : '',
              }"
            >
              <td class="text-center">
                <div
                  v-if="score.rank <= 3"
                  class="mx-auto flex h-8 w-8 items-center justify-center rounded-full text-white font-bold"
                  :class="getRankStyle(score.rank)"
                >
                  {{ score.rank }}
                </div>
                <div v-else class="font-mono">{{ score.rank }}</div>
              </td>
              <td>
                <div class="flex items-center gap-3">
                  <div
                    class="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-primary/10 text-primary"
                  >
                    <i class="fas fa-user-graduate"></i>
                  </div>
                  <div>
                    <div class="font-bold">{{ score.username }}</div>
                    <div v-if="isCurrentUser(score)" class="text-xs opacity-70">(我)</div>
                  </div>
                </div>
              </td>
              <td>{{ score.class }}</td>
              <td class="text-center font-bold">{{ score.totalScore }}</td>
              <td class="text-center">
                <span class="badge badge-primary badge-lg">{{ score.completedTasks }}</span>
              </td>
              <td>
                <div class="font-medium">{{ score.recentActivity?.experimentName }}</div>
                <div class="text-sm text-base-content/60">
                  <i class="far fa-calendar-alt mr-1"></i>{{ score.recentActivity?.date }}
                  <span class="ml-3 text-warning">
                    <i class="fas fa-star mr-1"></i>{{ score.recentActivity?.score }}
                  </span>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
