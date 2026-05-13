<script setup lang="ts">
import { reactive, ref } from 'vue'
import type { LoginForm } from '../../../types/auth'

defineProps<{
  loading?: boolean
}>()

const emit = defineEmits<{
  (e: 'login', form: LoginForm): void
}>()

const loginForm = ref<LoginForm>({
  userStudentNumber: '',
  userPassword: '',
  remember: false,
})

const errors = reactive({
  userStudentNumber: '',
  userPassword: '',
})

const handleSubmit = () => {
  errors.userStudentNumber = ''
  errors.userPassword = ''

  if (!loginForm.value.userStudentNumber.trim()) {
    errors.userStudentNumber = 'Student number is required.'
  }
  if (!loginForm.value.userPassword) {
    errors.userPassword = 'Password is required.'
  }

  if (errors.userStudentNumber || errors.userPassword) {
    return
  }

  emit('login', {
    ...loginForm.value,
    userStudentNumber: loginForm.value.userStudentNumber.trim(),
  })
}
</script>

<template>
  <form @submit.prevent="handleSubmit" class="space-y-5">
    <div class="form-control">
      <label class="label">
        <span class="label-text font-medium">Student Number</span>
      </label>
      <input
        v-model="loginForm.userStudentNumber"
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
        <span class="label-text font-medium">Password</span>
      </label>
      <input
        v-model="loginForm.userPassword"
        type="password"
        placeholder="Enter your password"
        class="input input-bordered bg-base-200/60 focus:bg-base-100"
        :class="{ 'input-error': errors.userPassword }"
      />
      <label v-if="errors.userPassword" class="label">
        <span class="label-text-alt text-error">{{ errors.userPassword }}</span>
      </label>
    </div>

    <label class="label cursor-pointer justify-start gap-3">
      <input
        v-model="loginForm.remember"
        type="checkbox"
        class="checkbox checkbox-primary checkbox-sm"
      />
      <span class="label-text">Remember me on this device</span>
    </label>

    <button
      type="submit"
      class="btn btn-primary w-full"
      :disabled="loading"
    >
      <span v-if="loading" class="loading loading-spinner loading-sm"></span>
      <i v-else class="fas fa-sign-in-alt mr-2"></i>
      {{ loading ? 'Signing in...' : 'Sign In' }}
    </button>
  </form>
</template>
