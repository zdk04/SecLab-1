<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import type { LoginForm, RegisterForm } from '../../types/auth'
import {
  clearStoredAuthSession,
  getHomeRouteForRole,
  normalizeCurrentUser,
  storeAuthSession,
} from '../../auth'
import { getUserInfo, login, register } from '../../api'
import { showToast } from '../../common'
import SideBrand from './components/SideBrand.vue'
import Login from './components/Login.vue'
import Register from './components/Register.vue'

const router = useRouter()
const isLogin = ref(true)
const isSubmitting = ref(false)

const toggleMode = () => {
  if (isSubmitting.value) return
  isLogin.value = !isLogin.value
}

const handleLogin = async (loginForm: LoginForm) => {
  if (isSubmitting.value) return
  isSubmitting.value = true

  try {
    const resp = await login(loginForm)
    if (!(resp.isSuccess === 1 || resp.status === 200)) {
      showToast(resp.message || 'Login failed')
      return
    }

    const token = resp.data?.loginData?.token
    if (!token) {
      throw new Error('Login succeeded but token is missing')
    }

    let currentUser =
      normalizeCurrentUser(resp.data?.loginData) ??
      normalizeCurrentUser(resp.data) ??
      normalizeCurrentUser(resp)

    try {
      const profileResponse = await getUserInfo(token)
      if (profileResponse?.data) {
        currentUser = normalizeCurrentUser(profileResponse.data) ?? currentUser
      }
    } catch (profileError) {
      console.warn('Profile fetch after login failed:', profileError)
    }

    if (!currentUser) {
      throw new Error('Login succeeded but current user data is missing')
    }

    clearStoredAuthSession()
    storeAuthSession(token, currentUser)

    showToast('Login successful')
    await router.push(getHomeRouteForRole(currentUser.role))
  } catch (error) {
    console.error('Login failed:', error)
    showToast('Login failed, please try again')
  } finally {
    isSubmitting.value = false
  }
}

const handleRegister = async (registerForm: RegisterForm) => {
  if (isSubmitting.value) return
  isSubmitting.value = true

  try {
    const resp = await register(registerForm)
    if (resp.isSuccess === 1 || resp.status === 200) {
      showToast('Registration successful, please sign in')
      isLogin.value = true
      return
    }

    showToast(resp.message || 'Registration failed')
  } catch (error) {
    console.error('Registration failed:', error)
    showToast('Registration failed, please try again')
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <div class="min-h-screen flex bg-gradient-to-br from-base-300 via-base-200 to-base-100 relative overflow-hidden">
    <div class="absolute inset-0 bg-[url('/pattern.svg')] opacity-5"></div>
    <div class="absolute inset-0 bg-gradient-to-br from-primary/10 via-transparent to-secondary/10"></div>

    <SideBrand class="animate-slide-in-left" />

    <div class="flex-1 flex items-center justify-center p-4">
      <div class="card w-full max-w-2xl bg-base-100/95 shadow-2xl border border-base-200 backdrop-blur">
        <div class="card-body p-8 md:p-10">
          <div class="flex items-center justify-center gap-3 mb-6">
            <div class="w-14 h-14 rounded-full bg-gradient-to-br from-primary to-secondary flex items-center justify-center text-white shadow-lg">
              <i class="fas fa-shield-alt text-xl"></i>
            </div>
            <div class="text-center">
              <h1 class="text-3xl font-bold text-base-content">
                {{ isLogin ? 'Sign In' : 'Create Account' }}
              </h1>
              <p class="text-sm text-base-content/60">
                {{ isLogin ? 'Use your real SecLab account to continue.' : 'Register a real SecLab account for server deployment.' }}
              </p>
            </div>
          </div>

          <Login
            v-if="isLogin"
            :loading="isSubmitting"
            @login="handleLogin"
          />
          <Register
            v-else
            :loading="isSubmitting"
            @register="handleRegister"
          />

          <div class="divider my-8"></div>

          <div class="text-center">
            <button
              class="btn btn-link text-primary"
              :disabled="isSubmitting"
              @click="toggleMode"
            >
              {{ isLogin ? 'Need an account? Register now' : 'Already have an account? Sign in' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
