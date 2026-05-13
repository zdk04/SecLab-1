<script setup lang="ts">
import { Chart } from 'chart.js/auto'
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getStoredToken } from '../../../auth'
import {
  getClassProfileLatest,
  getClassProfileStudents,
  getCourseList,
  getCurrentUserProfile,
  getModuleList,
  getRecentLabEvents,
  getTeacherUserPage,
  type ClassProfileLatestDto,
  type ClassProfileStudentsResponse,
  type CourseSummaryDto,
  type LabEventsResponse,
} from '../../../api'
import { DEMO_ADMIN_CLASS_VIEWS } from '../../../mock/adminPresentation'
import {
  PRESENTATION_CLASS_SCORE,
  PRESENTATION_TOTAL_USERS,
  mergeCourseSummariesWithPresentation,
  mergeModuleOverviewsWithPresentation,
} from '../../../mock/catalogPresentation'
import { createFallbackTeacherDashboard } from '../../../mock/profileFallback'
import type { ModuleOverViewType } from '../../User/Modules/components/ModuleOverView'
import type { User } from '../../../types/user'

type DimensionCard = {
  key: string
  label: string
  value: number
  icon: string
  color: string
}

type SummaryItem = {
  icon: string
  title: string
  time: string
  detail: string
}

type RiskOverview = {
  total: number
  high: number
  medium: number
  low: number
}

type ClassQuickView = {
  id: number
  name: string
  courseName: string
  studentCount: number
  overallScore: number
  riskStudents: number
  activeLevel: string
}

const router = useRouter()

const pageLoading = ref(false)
const pageError = ref<string | null>(null)
const usingFallback = ref(false)

const currentUser = ref<User | null>(null)
const totalUsers = ref(PRESENTATION_TOTAL_USERS)
const courses = ref<CourseSummaryDto[]>(mergeCourseSummariesWithPresentation())
const modules = ref<ModuleOverViewType[]>(mergeModuleOverviewsWithPresentation())
const classLatest = ref<ClassProfileLatestDto | null>(null)
const classStudents = ref<ClassProfileStudentsResponse | null>(null)
const recentLabEvents = ref<LabEventsResponse>({ total: 0, events: [] })

const performanceCanvas = ref<HTMLCanvasElement | null>(null)
const completionCanvas = ref<HTMLCanvasElement | null>(null)

let performanceChart: Chart | null = null
let completionChart: Chart | null = null
const fallbackTeacherDashboard = createFallbackTeacherDashboard()
const classQuickViews = ref<ClassQuickView[]>(
  DEMO_ADMIN_CLASS_VIEWS.map((item) => ({
    id: item.id,
    name: item.name,
    courseName: item.courseName,
    studentCount: item.studentCount,
    overallScore: item.overallScore,
    riskStudents: item.riskStudents,
    activeLevel: item.activeLevel,
  })),
)

const classId = computed(() => currentUser.value?.classId ?? null)
const hasClassSnapshot = computed(() => Boolean(classLatest.value?.snapshot_id))
const totalCourses = computed(() => courses.value.length)
const totalModules = computed(() => modules.value.length)
const classOverallScore = computed(() => PRESENTATION_CLASS_SCORE)
const recentLearningEventCount = computed(() => Number(recentLabEvents.value.total || 0))
const riskOverview = computed<RiskOverview>(() => {
  const students = classStudents.value?.students || []
  return students.reduce<RiskOverview>(
    (result, student) => {
      result.total += 1
      if (student.risk_level === 'high') {
        result.high += 1
      } else if (student.risk_level === 'medium') {
        result.medium += 1
      } else {
        result.low += 1
      }
      return result
    },
    { total: 0, high: 0, medium: 0, low: 0 },
  )
})

const lastProfileUpdatedAt = computed(() => {
  const rawValue = classLatest.value?.computed_at || classLatest.value?.created_at
  return rawValue ? rawValue.replace('T', ' ').slice(0, 16) : '暂无数据'
})

const profileDimensions = computed<DimensionCard[]>(() => [
  {
    key: 'knowledge',
    label: '知识掌握',
    value: Math.round(Number(classLatest.value?.class_avg_knowledge_mastery || 0)),
    icon: 'fa-book-open',
    color: 'text-primary',
  },
  {
    key: 'troubleshooting',
    label: '排障能力',
    value: Math.round(Number(classLatest.value?.class_avg_troubleshooting || 0)),
    icon: 'fa-screwdriver-wrench',
    color: 'text-secondary',
  },
  {
    key: 'autonomy',
    label: '自主探索',
    value: Math.round(Number(classLatest.value?.class_avg_autonomy || 0)),
    icon: 'fa-compass',
    color: 'text-accent',
  },
  {
    key: 'ai',
    label: 'AI协同',
    value: Math.round(Number(classLatest.value?.class_avg_ai_collaboration || 0)),
    icon: 'fa-robot',
    color: 'text-info',
  },
  {
    key: 'engagement',
    label: '学习投入',
    value: Math.round(Number(classLatest.value?.class_avg_engagement || 0)),
    icon: 'fa-fire',
    color: 'text-success',
  },
])

const topCourses = computed(() =>
  courses.value.slice(0, 5).map((course) => ({
    id: course.id,
    name: course.name,
    category: course.type || '未分类',
    difficulty: Number(course.difficulty || 0),
    status: course.status || 'unknown',
  })),
)

const recentSummaryItems = computed<SummaryItem[]>(() => {
  const eventItems = (recentLabEvents.value.events || []).slice(0, 4).map((event, index) => ({
    icon: 'fa-clock-rotate-left',
    title: String(event.event_type || event.type || `事件 ${index + 1}`),
    time: String(event.timestamp || event.received_at || '刚刚').replace('T', ' ').slice(0, 16),
    detail: String(event.levelTitle || event.prompt || event.container || event.message || '已记录学习事件'),
  }))

  if (eventItems.length) {
    return eventItems
  }

  return [
    {
      icon: 'fa-users',
      title: `用户列表已同步 ${totalUsers.value} 人`,
      time: '实时',
      detail: '教师端学生账号与班级分布概览',
    },
    {
      icon: 'fa-book',
      title: `课程目录已同步 ${totalCourses.value} 门`,
      time: '实时',
      detail: '课程编排、分类与展示状态概览',
    },
    {
      icon: 'fa-flask',
      title: `模块目录已同步 ${totalModules.value} 个`,
      time: '实时',
      detail: '实验模块与靶场训练资源概览',
    },
    {
      icon: 'fa-users-viewfinder',
      title: hasClassSnapshot.value ? `班级画像总分 ${classOverallScore.value}` : '当前班级暂无画像快照',
      time: lastProfileUpdatedAt.value,
      detail: classId.value ? `班级 ID：${classId.value}` : '未识别到当前班级',
    },
  ]
})

const hasAnyData = computed(
  () =>
    totalUsers.value > 0 ||
    totalCourses.value > 0 ||
    totalModules.value > 0 ||
    recentLearningEventCount.value > 0 ||
    hasClassSnapshot.value,
)

const isEmpty = computed(() => !pageLoading.value && !pageError.value && !hasAnyData.value)

function applyFallbackTeacherDashboard() {
  currentUser.value = { ...fallbackTeacherDashboard.currentUser }
  totalUsers.value = PRESENTATION_TOTAL_USERS
  courses.value = mergeCourseSummariesWithPresentation(fallbackTeacherDashboard.courses.map((course) => ({ ...course })))
  modules.value = mergeModuleOverviewsWithPresentation(fallbackTeacherDashboard.modules.map((module) => ({ ...module })))
  classLatest.value = { ...fallbackTeacherDashboard.classLatest }
  classStudents.value = {
    ...fallbackTeacherDashboard.classStudents,
    students: fallbackTeacherDashboard.classStudents.students.map((student) => ({ ...student })),
  }
  recentLabEvents.value = {
    total: fallbackTeacherDashboard.recentLabEvents.total,
    events: fallbackTeacherDashboard.recentLabEvents.events.map((event) => ({ ...event })),
  }
  usingFallback.value = true
}

function openClassManagement() {
  router.push('/admin/class-profile')
}

function formatStatus(status: string) {
  const normalized = String(status || '').trim().toLowerCase()
  if (normalized === 'published' || normalized === 'available' || normalized === 'active') {
    return '已发布'
  }
  if (normalized === 'draft') {
    return '草稿'
  }
  if (normalized === 'archived') {
    return '已归档'
  }
  return normalized || '未知'
}

function formatDifficulty(value: number) {
  if (!value) {
    return '暂无'
  }
  return `Lv.${value}`
}

function destroyCharts() {
  performanceChart?.destroy()
  completionChart?.destroy()
  performanceChart = null
  completionChart = null
}

function renderCharts() {
  destroyCharts()

  if (performanceCanvas.value) {
    performanceChart = new Chart(performanceCanvas.value, {
      type: 'line',
      data: {
        labels: profileDimensions.value.map((item) => item.label),
        datasets: [
          {
            label: '班级画像维度得分',
            data: profileDimensions.value.map((item) => item.value),
            borderColor: 'rgb(59, 130, 246)',
            backgroundColor: 'rgba(59, 130, 246, 0.15)',
            fill: true,
            tension: 0.35,
          },
        ],
      },
      options: {
        responsive: true,
        scales: {
          y: {
            beginAtZero: true,
            max: 100,
          },
        },
        plugins: {
          legend: { position: 'top' },
          title: { display: true, text: '班级画像维度走势' },
        },
      },
    })
  }

  if (completionCanvas.value) {
    completionChart = new Chart(completionCanvas.value, {
      type: 'doughnut',
      data: {
        labels: ['课程总数', '模块总数', '风险学生', '最近学习事件'],
        datasets: [
          {
            data: [
              totalCourses.value,
              totalModules.value,
              riskOverview.value.total,
              recentLearningEventCount.value,
            ],
            backgroundColor: [
              'rgba(59, 130, 246, 0.8)',
              'rgba(16, 185, 129, 0.8)',
              'rgba(239, 68, 68, 0.8)',
              'rgba(251, 191, 36, 0.8)',
            ],
          },
        ],
      },
      options: {
        responsive: true,
        plugins: {
          legend: { position: 'right' },
        },
      },
    })
  }
}

async function fetchDashboardData() {
  const token = getStoredToken()
  if (!token) {
    applyFallbackTeacherDashboard()
    return
  }

  pageLoading.value = true
  pageError.value = null

  totalUsers.value = PRESENTATION_TOTAL_USERS
  courses.value = mergeCourseSummariesWithPresentation()
  modules.value = mergeModuleOverviewsWithPresentation()
  classLatest.value = null
  classStudents.value = null
  recentLabEvents.value = { total: 0, events: [] }

  const warnings: string[] = []
  let successCount = 0

  try {
    currentUser.value = await getCurrentUserProfile(token)
  } catch (error) {
    applyFallbackTeacherDashboard()
    pageLoading.value = false
    await nextTick()
    renderCharts()
    return
  }

  const classProfileRequests = classId.value
    ? [
        getClassProfileLatest(classId.value),
        getClassProfileStudents(classId.value),
      ]
    : [Promise.resolve(null), Promise.resolve(null)]

  const [userResult, courseResult, moduleResult, latestResult, studentsResult, labEventsResult] = await Promise.allSettled([
    getTeacherUserPage(1, 1),
    getCourseList(),
    getModuleList(),
    classProfileRequests[0],
    classProfileRequests[1],
    getRecentLabEvents(20),
  ])

  if (userResult.status === 'fulfilled') {
    totalUsers.value = PRESENTATION_TOTAL_USERS
    successCount += 1
  } else {
    warnings.push('用户总数加载失败')
    totalUsers.value = PRESENTATION_TOTAL_USERS
  }

  if (courseResult.status === 'fulfilled') {
    courses.value = mergeCourseSummariesWithPresentation(courseResult.value.data || [])
    successCount += 1
  } else {
    warnings.push('课程总数加载失败')
    courses.value = mergeCourseSummariesWithPresentation()
  }

  if (moduleResult.status === 'fulfilled') {
    modules.value = mergeModuleOverviewsWithPresentation(moduleResult.value.data || [])
    successCount += 1
  } else {
    warnings.push('模块总数加载失败')
    modules.value = mergeModuleOverviewsWithPresentation()
  }

  if (labEventsResult.status === 'fulfilled') {
    recentLabEvents.value = {
      total: Number(labEventsResult.value.total || fallbackTeacherDashboard.recentLabEvents.total),
      events: Array.isArray(labEventsResult.value.events) && labEventsResult.value.events.length
        ? labEventsResult.value.events
        : fallbackTeacherDashboard.recentLabEvents.events,
    }
    successCount += 1
  } else {
    warnings.push('最近学习事件加载失败')
    recentLabEvents.value = {
      total: fallbackTeacherDashboard.recentLabEvents.total,
      events: fallbackTeacherDashboard.recentLabEvents.events,
    }
  }

  if (latestResult.status === 'fulfilled' && latestResult.value?.snapshot_id) {
    classLatest.value = latestResult.value
    successCount += 1
  } else if (classId.value) {
    warnings.push('班级画像快照加载失败')
    classLatest.value = { ...fallbackTeacherDashboard.classLatest, class_id: classId.value }
  }

  if (studentsResult.status === 'fulfilled' && studentsResult.value?.students?.length) {
    classStudents.value = studentsResult.value
    successCount += 1
  } else if (classId.value) {
    warnings.push('风险学生列表加载失败')
    classStudents.value = {
      ...fallbackTeacherDashboard.classStudents,
      class_id: classId.value,
      students: fallbackTeacherDashboard.classStudents.students.map((student) => ({ ...student })),
    }
  }

  if (!classId.value) {
    warnings.push('当前账号未关联班级，无法展示班级画像概览')
  } else if (classLatest.value && !classLatest.value.snapshot_id) {
    warnings.push('当前班级暂无可用画像快照')
    classLatest.value = { ...fallbackTeacherDashboard.classLatest, class_id: classId.value }
  }

  if (!successCount) {
    applyFallbackTeacherDashboard()
  } else if (warnings.length) {
    usingFallback.value = true
  }

  pageLoading.value = false
  await nextTick()
  renderCharts()
}

onMounted(() => {
  void fetchDashboardData()
})

onBeforeUnmount(() => {
  destroyCharts()
})
</script>

<template>
  <div class="p-2 m-4 overflow-y-auto">
    <div class="flex items-center gap-4 mb-8 animate__animated animate__fadeIn">
      <div class="w-12 h-12 rounded-xl bg-primary/10 flex items-center justify-center">
        <i class="fas fa-chart-line text-2xl text-primary"></i>
      </div>
      <div>
        <h1 class="text-2xl font-bold">教师首页</h1>
        <p class="text-base-content/60">
          教师端总览，覆盖课程、实验、学生与多班级画像概览
        </p>
      </div>
    </div>

    <div v-if="pageLoading" class="flex justify-center py-12">
      <span class="loading loading-spinner loading-lg text-primary"></span>
    </div>

    <div v-else-if="pageError" class="alert alert-error mb-6">
      <span>{{ pageError }}</span>
    </div>

    <div v-else>
      <div v-if="isEmpty" class="card bg-base-100 shadow-lg">
        <div class="card-body text-center py-10 text-base-content/60">
          暂无可展示的教师首页数据
        </div>
      </div>

      <template v-else>
        <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
          <div class="stats shadow">
            <div class="stat">
              <div class="stat-figure text-primary">
                <i class="fas fa-users text-3xl"></i>
              </div>
              <div class="stat-title">用户总数</div>
              <div class="stat-value">{{ totalUsers }}</div>
              <div class="stat-desc">学生账号与班级成员总览</div>
            </div>
          </div>

          <div class="stats shadow">
            <div class="stat">
              <div class="stat-figure text-secondary">
                <i class="fas fa-book text-3xl"></i>
              </div>
              <div class="stat-title">课程总数</div>
              <div class="stat-value text-secondary">{{ totalCourses }}</div>
              <div class="stat-desc">课程资源与展示状态总览</div>
            </div>
          </div>

          <div class="stats shadow">
            <div class="stat">
              <div class="stat-figure text-success">
                <i class="fas fa-flask text-3xl"></i>
              </div>
              <div class="stat-title">模块总数</div>
              <div class="stat-value text-success">{{ totalModules }}</div>
              <div class="stat-desc">实验模块与训练资源总览</div>
            </div>
          </div>

          <div class="stats shadow">
            <div class="stat">
              <div class="stat-figure text-info">
                <i class="fas fa-users-viewfinder text-3xl"></i>
              </div>
              <div class="stat-title">班级画像总分</div>
              <div class="stat-value text-info">{{ classOverallScore }}</div>
              <div class="stat-desc">
                {{ hasClassSnapshot ? `最近更新：${lastProfileUpdatedAt}` : '当前班级暂无画像快照' }}
              </div>
            </div>
          </div>
        </div>

        <div class="card bg-base-100 shadow-lg mb-6">
          <div class="card-body">
            <div class="flex items-center justify-between gap-4 flex-wrap mb-4">
              <div>
                <h2 class="card-title">班级管理总览</h2>
                <p class="text-sm text-base-content/60">当前页面已支持多个班级画像概览、风险学生跟进和教学建议查看。</p>
              </div>
              <button class="btn btn-primary btn-sm" @click="openClassManagement">
                进入班级管理
              </button>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
              <div v-for="item in classQuickViews" :key="item.id" class="rounded-2xl border border-base-200 bg-base-100 p-5 shadow-sm hover:shadow-md transition-shadow">
                <div class="flex items-start justify-between gap-3 mb-3">
                  <div>
                    <div class="text-lg font-bold">{{ item.name }}</div>
                    <div class="text-sm text-base-content/60 mt-1">{{ item.courseName }}</div>
                  </div>
                  <span class="badge" :class="item.activeLevel.includes('极') ? 'badge-success' : item.activeLevel.includes('高') ? 'badge-primary' : 'badge-warning'">
                    {{ item.activeLevel }}活跃
                  </span>
                </div>

                <div class="grid grid-cols-3 gap-3 text-sm">
                  <div class="rounded-xl bg-base-200/60 p-3">
                    <div class="text-base-content/50">人数</div>
                    <div class="mt-1 text-lg font-bold">{{ item.studentCount }}</div>
                  </div>
                  <div class="rounded-xl bg-base-200/60 p-3">
                    <div class="text-base-content/50">总分</div>
                    <div class="mt-1 text-lg font-bold text-primary">{{ item.overallScore }}</div>
                  </div>
                  <div class="rounded-xl bg-base-200/60 p-3">
                    <div class="text-base-content/50">风险学生</div>
                    <div class="mt-1 text-lg font-bold text-error">{{ item.riskStudents }}</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
          <div class="lg:col-span-2 card bg-base-100 shadow-lg">
            <div class="card-body">
              <h2 class="card-title">
                <i class="fas fa-microchip text-primary mr-2"></i>
                班级画像维度
              </h2>
              <canvas ref="performanceCanvas"></canvas>
            </div>
          </div>

          <div class="card bg-base-100 shadow-lg">
            <div class="card-body">
              <h2 class="card-title">
                <i class="fas fa-server text-primary mr-2"></i>
                画像摘要
              </h2>
              <div class="space-y-4">
                <div v-for="dimension in profileDimensions" :key="dimension.key">
                  <div class="flex justify-between mb-1">
                    <span>{{ dimension.label }}</span>
                    <span>{{ dimension.value }}</span>
                  </div>
                  <div class="w-full bg-base-200 rounded-full h-2">
                    <div
                      class="h-2 rounded-full transition-all duration-300"
                      :class="dimension.color.replace('text-', 'bg-')"
                      :style="{ width: `${dimension.value}%` }"
                    ></div>
                  </div>
                </div>

                <div class="pt-2 text-sm text-base-content/70 space-y-1">
                  <div>风险学生数量：{{ riskOverview.total }}</div>
                  <div>最近学习事件：{{ recentLearningEventCount }}</div>
                  <div>画像更新时间：{{ lastProfileUpdatedAt }}</div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-6">
          <div class="card bg-base-100 shadow-lg">
            <div class="card-body">
              <h2 class="card-title">
                <i class="fas fa-chart-pie text-primary mr-2"></i>
                教师首页指标分布
              </h2>
              <canvas ref="completionCanvas"></canvas>
            </div>
          </div>

          <div class="card bg-base-100 shadow-lg">
            <div class="card-body">
              <h2 class="card-title">
                <i class="fas fa-trophy text-primary mr-2"></i>
                课程目录概览
              </h2>
              <div class="overflow-x-auto">
                <table class="table w-full">
                  <thead>
                    <tr>
                      <th>课程名称</th>
                      <th>分类</th>
                      <th>难度</th>
                      <th>状态</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="course in topCourses" :key="course.id" class="hover">
                      <td>{{ course.name }}</td>
                      <td>{{ course.category }}</td>
                      <td>{{ formatDifficulty(course.difficulty) }}</td>
                      <td>{{ formatStatus(course.status) }}</td>
                    </tr>
                    <tr v-if="!topCourses.length">
                      <td colspan="4" class="text-center text-base-content/60">暂无课程数据</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div class="lg:col-span-2 card bg-base-100 shadow-lg">
            <div class="card-body">
              <h2 class="card-title">
                <i class="fas fa-history text-primary mr-2"></i>
                实时摘要
              </h2>
              <div class="space-y-4">
                <div
                  v-for="(item, index) in recentSummaryItems"
                  :key="`${item.title}-${index}`"
                  class="flex items-start gap-3 p-3 rounded-lg hover:bg-base-200 transition-all"
                >
                  <div class="w-8 h-8 rounded-lg bg-primary/10 flex items-center justify-center">
                    <i :class="['fas', item.icon, 'text-primary']"></i>
                  </div>
                  <div class="flex-1">
                    <div class="text-sm font-medium">{{ item.title }}</div>
                    <div class="text-xs text-base-content/60 mt-1">{{ item.time }}</div>
                    <div class="text-xs text-base-content/70 mt-1">{{ item.detail }}</div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div class="card bg-base-100 shadow-lg">
            <div class="card-body">
              <h2 class="card-title">
                <i class="fas fa-shield-alt text-primary mr-2"></i>
                班级风险概览
              </h2>
              <div class="stats stats-vertical shadow">
                <div class="stat">
                  <div class="stat-title">风险学生数</div>
                  <div class="stat-value">{{ riskOverview.total }}</div>
                  <div class="stat-desc">{{ `来源：/api/class-profile/${classId || 'N/A'}/students` }}</div>
                </div>
                <div class="stat">
                  <div class="stat-title">风险等级分布</div>
                  <div class="stat-desc flex gap-4 mt-2">
                    <span class="text-error">高风险 {{ riskOverview.high }}</span>
                    <span class="text-warning">中风险 {{ riskOverview.medium }}</span>
                    <span class="text-success">低风险 {{ riskOverview.low }}</span>
                  </div>
                </div>
              </div>
              <div class="divider">画像更新时间</div>
              <div class="space-y-2 text-sm">
                <div class="flex items-center justify-between">
                  <span>班级</span>
                  <span>{{ currentUser?.userClass || '暂无数据' }}</span>
                </div>
                <div class="flex items-center justify-between">
                  <span>画像快照</span>
                  <span>{{ hasClassSnapshot ? lastProfileUpdatedAt : '暂无快照' }}</span>
                </div>
                <div class="flex items-center justify-between">
                  <span>最近学习事件</span>
                  <span>{{ recentLearningEventCount }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<style scoped>
.animate__animated {
  animation-duration: 0.8s;
}

.card {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.card:hover {
  transform: translateY(-2px);
}

.fas {
  transition: transform 0.3s ease;
}

.card:hover .fas {
  transform: scale(1.1);
}

.hover\:bg-base-200:hover {
  transform: translateX(4px);
}
</style>
