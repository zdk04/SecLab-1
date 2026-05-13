<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import type { RegisterForm } from '../../../types/auth'

defineProps<{
  loading?: boolean
}>()

const emit = defineEmits<{
  (e: 'register', form: RegisterForm): void
}>()

const academyClassMap: Record<string, string[]> = {
  'Cyber Security School': ['Cyber Security 231', 'Cyber Security 232', 'Cyber Security 233'],
  'Computer Science School': ['Computer Science 231', 'Computer Science 232', 'Computer Science 233'],
  'Software Engineering School': ['Software Engineering 231', 'Software Engineering 232', 'Software Engineering 233'],
  'Artificial Intelligence School': ['AI 231', 'AI 232', 'AI 233'],
}

const defaultAcademy = 'Cyber Security School'
const defaultClass = academyClassMap[defaultAcademy][1]

const registerForm = ref<RegisterForm>({
  userStudentNumber: '',
  userPassword: '',
  userName: '',
  userEmail: '',
  userTel: '',
  userGender: 1,
  userAcademy: defaultAcademy,
  userClass: defaultClass,
  userImage: '',
})

const confirmPassword = ref('')

const errors = reactive({
  userStudentNumber: '',
  userPassword: '',
  confirmPassword: '',
  userName: '',
  userEmail: '',
  userTel: '',
})

const academyOptions = Object.keys(academyClassMap)
const availableClasses = computed(() => academyClassMap[registerForm.value.userAcademy || defaultAcademy] || academyClassMap[defaultAcademy])

watch(
  () => registerForm.value.userAcademy,
  (academy) => {
    const classes = academyClassMap[academy || defaultAcademy] || academyClassMap[defaultAcademy]
    if (!classes.includes(registerForm.value.userClass || '')) {
      registerForm.value.userClass = classes[0]
    }
  },
  { immediate: true },
)

const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const handleSubmit = () => {
  errors.userStudentNumber = ''
  errors.userPassword = ''
  errors.confirmPassword = ''
  errors.userName = ''
  errors.userEmail = ''
  errors.userTel = ''

  const studentNumber = registerForm.value.userStudentNumber.trim()
  const userName = registerForm.value.userName.trim()
  const userEmail = registerForm.value.userEmail.trim()
  const userTel = registerForm.value.userTel?.trim() || ''

  if (!userName) {
    errors.userName = 'Name is required.'
  }
  if (!studentNumber) {
    errors.userStudentNumber = 'Student number is required.'
  } else if (studentNumber.length > 13) {
    errors.userStudentNumber = 'Student number must be 13 characters or fewer.'
  }
  if (!userEmail) {
    errors.userEmail = 'Email is required.'
  } else if (!emailPattern.test(userEmail)) {
    errors.userEmail = 'Enter a valid email address.'
  }
  if (userTel && (!/^\d+$/.test(userTel) || userTel.length > 11)) {
    errors.userTel = 'Phone number must contain 11 digits or fewer.'
  }
  if (!registerForm.value.userPassword) {
    errors.userPassword = 'Password is required.'
  } else if (registerForm.value.userPassword.length < 6) {
    errors.userPassword = 'Password must be at least 6 characters long.'
  }
  if (confirmPassword.value !== registerForm.value.userPassword) {
    errors.confirmPassword = 'Passwords do not match.'
  }

  if (Object.values(errors).some(Boolean)) {
    return
  }

  emit('register', {
    ...registerForm.value,
    userStudentNumber: studentNumber,
    userName,
    userEmail,
    userTel,
  })
}
</script>

<template>
  <form @submit.prevent="handleSubmit" class="space-y-5">
    <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
      <div class="form-control">
        <label class="label">
          <span class="label-text font-medium">Name</span>
        </label>
        <input
          v-model="registerForm.userName"
          type="text"
          placeholder="Enter your name"
          class="input input-bordered bg-base-200/60 focus:bg-base-100"
          :class="{ 'input-error': errors.userName }"
        />
        <label v-if="errors.userName" class="label">
          <span class="label-text-alt text-error">{{ errors.userName }}</span>
        </label>
      </div>

      <div class="form-control">
        <label class="label">
          <span class="label-text font-medium">Student Number</span>
        </label>
        <input
          v-model="registerForm.userStudentNumber"
          type="text"
          maxlength="13"
          placeholder="Enter your student number"
          class="input input-bordered bg-base-200/60 focus:bg-base-100"
          :class="{ 'input-error': errors.userStudentNumber }"
        />
        <label v-if="errors.userStudentNumber" class="label">
          <span class="label-text-alt text-error">{{ errors.userStudentNumber }}</span>
        </label>
      </div>

      <div class="form-control">
        <label class="label">
          <span class="label-text font-medium">Email</span>
        </label>
        <input
          v-model="registerForm.userEmail"
          type="email"
          placeholder="Enter your email"
          class="input input-bordered bg-base-200/60 focus:bg-base-100"
          :class="{ 'input-error': errors.userEmail }"
        />
        <label v-if="errors.userEmail" class="label">
          <span class="label-text-alt text-error">{{ errors.userEmail }}</span>
        </label>
      </div>

      <div class="form-control">
        <label class="label">
          <span class="label-text font-medium">Phone</span>
        </label>
        <input
          v-model="registerForm.userTel"
          type="tel"
          maxlength="11"
          placeholder="Optional phone number"
          class="input input-bordered bg-base-200/60 focus:bg-base-100"
          :class="{ 'input-error': errors.userTel }"
        />
        <label v-if="errors.userTel" class="label">
          <span class="label-text-alt text-error">{{ errors.userTel }}</span>
        </label>
      </div>

      <div class="form-control">
        <label class="label">
          <span class="label-text font-medium">Academy</span>
        </label>
        <select
          v-model="registerForm.userAcademy"
          class="select select-bordered bg-base-200/60 focus:bg-base-100"
        >
          <option
            v-for="academy in academyOptions"
            :key="academy"
            :value="academy"
          >
            {{ academy }}
          </option>
        </select>
      </div>

      <div class="form-control">
        <label class="label">
          <span class="label-text font-medium">Class</span>
        </label>
        <select
          v-model="registerForm.userClass"
          class="select select-bordered bg-base-200/60 focus:bg-base-100"
        >
          <option
            v-for="className in availableClasses"
            :key="className"
            :value="className"
          >
            {{ className }}
          </option>
        </select>
      </div>

      <div class="form-control">
        <label class="label">
          <span class="label-text font-medium">Gender</span>
        </label>
        <select
          v-model="registerForm.userGender"
          class="select select-bordered bg-base-200/60 focus:bg-base-100"
        >
          <option :value="1">Male</option>
          <option :value="0">Female</option>
          <option :value="2">Prefer not to say</option>
        </select>
      </div>

      <div class="form-control">
        <label class="label">
          <span class="label-text font-medium">Password</span>
        </label>
        <input
          v-model="registerForm.userPassword"
          type="password"
          placeholder="At least 6 characters"
          class="input input-bordered bg-base-200/60 focus:bg-base-100"
          :class="{ 'input-error': errors.userPassword }"
        />
        <label v-if="errors.userPassword" class="label">
          <span class="label-text-alt text-error">{{ errors.userPassword }}</span>
        </label>
      </div>

      <div class="form-control">
        <label class="label">
          <span class="label-text font-medium">Confirm Password</span>
        </label>
        <input
          v-model="confirmPassword"
          type="password"
          placeholder="Repeat your password"
          class="input input-bordered bg-base-200/60 focus:bg-base-100"
          :class="{ 'input-error': errors.confirmPassword }"
        />
        <label v-if="errors.confirmPassword" class="label">
          <span class="label-text-alt text-error">{{ errors.confirmPassword }}</span>
        </label>
      </div>
    </div>

    <button
      type="submit"
      class="btn btn-primary w-full"
      :disabled="loading"
    >
      <span v-if="loading" class="loading loading-spinner loading-sm"></span>
      <i v-else class="fas fa-user-plus mr-2"></i>
      {{ loading ? 'Creating account...' : 'Create Account' }}
    </button>
  </form>
</template>
