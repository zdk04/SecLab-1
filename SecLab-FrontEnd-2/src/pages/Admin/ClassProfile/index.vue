<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  getTeacherClasses,
  getTeacherClassStudents,
  image,
  type TeacherClassDto,
  type TeacherClassStudentDto,
} from '../../../api'
import { getStoredCurrentUser } from '../../../auth'

const router = useRouter()
const loading = ref(false)
const studentsLoading = ref(false)
const error = ref<string | null>(null)
const studentsError = ref<string | null>(null)
const classes = ref<TeacherClassDto[]>([])
const selectedClassId = ref<number | null>(null)
const students = ref<TeacherClassStudentDto[]>([])

const selectedClass = computed(() => classes.value.find((item) => item.classId === selectedClassId.value) || null)
const weakDimensions = computed(() => {
  const dimensions = [
    { key: 'knowledgeMasteryScore', label: '知识掌握' },
    { key: 'troubleshootingScore', label: '排障能力' },
    { key: 'autonomyScore', label: '自主探索' },
    { key: 'aiCollaborationScore', label: 'AI 协同' },
    { key: 'engagementScore', label: '学习投入' },
  ] as const

  if (!students.value.length) return []

  return dimensions
    .map((dimension) => {
      const scores = students.value.map((student) => Number(student[dimension.key] || 0))
      const average = scores.reduce((sum, score) => sum + score, 0) / scores.length
      return {
        label: dimension.label,
        averageScore: Number(average.toFixed(1)),
        lowCount: scores.filter((score) => score < 70).length,
      }
    })
    .sort((a, b) => a.averageScore - b.averageScore)
})

function formatScore(value: number | string | null | undefined) {
  const numeric = Number(value || 0)
  return Number.isFinite(numeric) ? numeric.toFixed(1) : '0.0'
}

function formatTime(value?: string | null) {
  return value ? value.replace('T', ' ').slice(0, 16) : '暂无记录'
}

function avatarUrl(student: TeacherClassStudentDto) {
  return student.avatarUrl ? image(student.avatarUrl) : ''
}

async function fetchClasses() {
  loading.value = true
  error.value = null
  try {
    const currentUser = getStoredCurrentUser()
    const response = await getTeacherClasses(currentUser?.userId)
    classes.value = response.items || []
    if (!selectedClassId.value && classes.value.length) {
      selectedClassId.value = classes.value[0].classId
      await fetchStudents(classes.value[0].classId)
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '教师端数据加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function fetchStudents(classId: number) {
  selectedClassId.value = classId
  studentsLoading.value = true
  studentsError.value = null
  students.value = []
  try {
    const response = await getTeacherClassStudents(classId)
    students.value = response.items || []
  } catch (err) {
    studentsError.value = err instanceof Error ? err.message : '教师端数据加载失败，请稍后重试'
  } finally {
    studentsLoading.value = false
  }
}

function openStudentProfile(studentId: number) {
  router.push(`/admin/student-profile/${studentId}`)
}

onMounted(() => {
  void fetchClasses()
})
</script>

<template>
  <div class="h-full overflow-y-auto bg-base-100 p-6">
    <div class="mb-6 flex flex-col gap-2">
      <h1 class="text-2xl font-bold">班级管理与学生画像</h1>
      <p class="text-sm text-base-content/60">班级列表、学生画像摘要、训练情况和薄弱维度均来自真实后端数据</p>
    </div>

    <div v-if="loading" class="flex justify-center py-16">
      <span class="loading loading-spinner loading-lg text-primary"></span>
    </div>

    <div v-else-if="error" class="alert alert-error">
      <span>{{ error }}</span>
    </div>

    <div v-else-if="!classes.length" class="rounded-lg border border-base-200 p-10 text-center text-base-content/60 shadow-sm">
      暂无班级数据
    </div>

    <template v-else>
      <div class="mb-6 grid grid-cols-1 gap-4 lg:grid-cols-3">
        <button
          v-for="cls in classes"
          :key="cls.classId"
          class="rounded-lg border bg-base-100 p-5 text-left shadow-sm transition hover:border-primary"
          :class="selectedClassId === cls.classId ? 'border-primary ring-1 ring-primary/30' : 'border-base-200'"
          @click="fetchStudents(cls.classId)"
        >
          <div class="mb-4 flex items-start justify-between gap-3">
            <div>
              <div class="text-lg font-bold">{{ cls.className }}</div>
              <div class="mt-1 text-xs text-base-content/50">最近活跃：{{ formatTime(cls.lastActiveAt) }}</div>
            </div>
            <span class="badge badge-primary">{{ cls.activeStudentCount }}/{{ cls.studentCount }} 活跃</span>
          </div>
          <div class="grid grid-cols-3 gap-3 text-sm">
            <div class="rounded-md bg-base-200/70 p-3">
              <div class="text-base-content/50">学生数</div>
              <div class="text-lg font-bold">{{ cls.studentCount }}</div>
            </div>
            <div class="rounded-md bg-base-200/70 p-3">
              <div class="text-base-content/50">画像均分</div>
              <div class="text-lg font-bold text-primary">{{ formatScore(cls.averageProfileScore) }}</div>
            </div>
            <div class="rounded-md bg-base-200/70 p-3">
              <div class="text-base-content/50">训练均分</div>
              <div class="text-lg font-bold text-secondary">{{ formatScore(cls.averageTrainingScore) }}</div>
            </div>
          </div>
        </button>
      </div>

      <div v-if="selectedClass" class="mb-6 rounded-lg border border-base-200 bg-base-100 p-5 shadow-sm">
        <div class="mb-4 flex items-center justify-between gap-4">
          <div>
            <h2 class="text-lg font-bold">{{ selectedClass.className }} 薄弱点</h2>
            <p class="text-xs text-base-content/50">基于班级学生最新画像聚合</p>
          </div>
          <span class="badge badge-outline">{{ students.length }} 名学生</span>
        </div>
        <div v-if="studentsLoading" class="py-8 text-center">
          <span class="loading loading-spinner text-primary"></span>
        </div>
        <div v-else-if="weakDimensions.length" class="grid grid-cols-1 gap-4 md:grid-cols-5">
          <div v-for="item in weakDimensions" :key="item.label" class="rounded-md bg-base-200/60 p-4">
            <div class="mb-2 text-sm text-base-content/60">{{ item.label }}</div>
            <div class="text-2xl font-bold">{{ formatScore(item.averageScore) }}</div>
            <div class="mt-2 text-xs text-base-content/60">{{ item.lowCount }} 人低于 70</div>
          </div>
        </div>
        <div v-else class="py-8 text-center text-base-content/60">暂无学生训练记录</div>
      </div>

      <div class="rounded-lg border border-base-200 bg-base-100 p-5 shadow-sm">
        <h2 class="mb-4 text-lg font-bold">学生画像列表</h2>
        <div v-if="studentsLoading" class="py-10 text-center">
          <span class="loading loading-spinner loading-lg text-primary"></span>
        </div>
        <div v-else-if="studentsError" class="alert alert-error">
          <span>{{ studentsError }}</span>
        </div>
        <div v-else-if="!students.length" class="py-10 text-center text-base-content/60">暂无学生训练记录</div>
        <div v-else class="overflow-x-auto">
          <table class="table">
            <thead>
              <tr>
                <th>学生</th>
                <th>总体分</th>
                <th>知识</th>
                <th>排障</th>
                <th>自主</th>
                <th>AI 协同</th>
                <th>投入</th>
                <th>训练次数</th>
                <th>平均训练分</th>
                <th>最近活跃</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="student in students" :key="student.userId">
                <td>
                  <div class="flex items-center gap-3">
                    <div class="avatar">
                      <div class="h-10 w-10 rounded-full bg-base-200">
                        <img v-if="avatarUrl(student)" :src="avatarUrl(student)" :alt="student.nickname || student.username">
                        <div v-else class="flex h-full w-full items-center justify-center">
                          <i class="fas fa-user text-base-content/40"></i>
                        </div>
                      </div>
                    </div>
                    <div>
                      <div class="font-semibold">{{ student.nickname || student.username }}</div>
                      <div class="text-xs text-base-content/50">{{ student.username }}</div>
                    </div>
                  </div>
                </td>
                <td class="font-bold text-primary">{{ formatScore(student.overallScore) }}</td>
                <td>{{ formatScore(student.knowledgeMasteryScore) }}</td>
                <td>{{ formatScore(student.troubleshootingScore) }}</td>
                <td>{{ formatScore(student.autonomyScore) }}</td>
                <td>{{ formatScore(student.aiCollaborationScore) }}</td>
                <td>{{ formatScore(student.engagementScore) }}</td>
                <td>{{ student.generatedQuestionAttemptCount || student.trainingQuestionSubmitCount }}</td>
                <td>{{ formatScore(student.averageTrainingScore) }}</td>
                <td>{{ formatTime(student.lastActiveAt) }}</td>
                <td>
                  <button class="btn btn-primary btn-xs" @click="openStudentProfile(student.userId)">查看详情</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </template>
  </div>
</template>
