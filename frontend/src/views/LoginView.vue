<template>
  <div class="flex min-h-screen bg-[var(--lifeos-bg)]">
    <!-- Left Brand Hero -->
    <div class="hidden w-[46%] flex-col justify-between bg-slate-900 p-12 text-white lg:flex">
      <div class="flex items-center gap-3">
        <div class="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-600 shadow-lg">
          <Compass class="h-6 w-6 text-white" />
        </div>
        <span class="text-xl font-bold tracking-tight">LifeOS</span>
      </div>

      <div class="space-y-6">
        <h1 class="text-4xl font-bold leading-tight tracking-tight">
          让时间有方向，<br />让成长看得见。
        </h1>
        <p class="max-w-md text-base leading-relaxed text-slate-300">
          打通长期目标拆解、日常任务与行前必带清单、番茄专注状态机、习惯打卡、每日复盘与真实数据可视化的一体化个人生活管理系统。
        </p>
        <div class="grid grid-cols-1 gap-3 pt-2">
          <div class="rounded-xl border border-slate-800 bg-slate-800/60 p-4">
            <div class="text-sm font-semibold text-blue-400">目标 → 任务 → 专注 真实联动</div>
            <div class="mt-1 text-xs text-slate-400">进度按真实关联任务实时重算，零虚假静态数据。</div>
          </div>
          <div class="rounded-xl border border-slate-800 bg-slate-800/60 p-4">
            <div class="text-sm font-semibold text-emerald-400">行前/备考必带清单 + .ics 日历导出</div>
            <div class="mt-1 text-xs text-slate-400">重要日程一键套用常用模板并导出至 Windows 系统日历。</div>
          </div>
        </div>
      </div>

      <div class="text-xs text-slate-500">LifeOS V1.0 · Windows 桌面端个人效率与生活管理系统</div>
    </div>

    <!-- Right Login Form -->
    <div class="flex flex-1 items-center justify-center p-8">
      <div class="lifeos-card w-full max-w-[420px] p-8 shadow-sm">
        <div class="mb-7">
          <h2 class="text-2xl font-bold">欢迎回来</h2>
          <p class="mt-1 text-sm text-[var(--lifeos-text-muted)]">登录你的 LifeOS 个人工作台，或先以游客身份体验</p>
        </div>

        <el-alert
          v-if="errorMsg"
          :title="errorMsg"
          type="error"
          show-icon
          :closable="false"
          class="!mb-4"
        />

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="handleLogin">
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" size="large" placeholder="name@example.com" @input="errorMsg = ''" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" size="large" type="password" show-password placeholder="请输入密码" @input="errorMsg = ''" />
          </el-form-item>

          <el-button type="primary" size="large" class="mt-2 w-full" :loading="loading" native-type="submit">
            登录进入工作台
          </el-button>
        </el-form>

        <div class="my-5 flex items-center gap-3 text-xs text-[var(--lifeos-text-muted)]">
          <div class="h-px flex-1 bg-[var(--lifeos-border)]" />
          <span>或免注册快速开始</span>
          <div class="h-px flex-1 bg-[var(--lifeos-border)]" />
        </div>

        <el-button size="large" class="w-full" :loading="guestLoading" @click="handleGuest">
          <Sparkles class="mr-2 h-4 w-4 text-amber-500" />
          一键游客体验（随时可原地转正）
        </el-button>

        <div class="mt-6 text-center text-sm text-[var(--lifeos-text-muted)]">
          还没有账号？
          <router-link to="/register" class="font-medium text-blue-600 hover:underline">立即注册</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { Compass, Sparkles } from 'lucide-vue-next'
import { authApi } from '@/api'
import { getErrorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref<FormInstance>()
const loading = ref(false)
const guestLoading = ref(false)
const errorMsg = ref('')

const form = reactive({
  email: '',
  password: ''
})

const rules: FormRules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  if (!formRef.value) return
  errorMsg.value = ''
  const valid = await formRef.value.validate().then(() => true).catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const resp = await authApi.login({
      email: form.email.trim(),
      password: form.password
    })
    auth.applyAuth(resp)
    ElMessage.success('欢迎回来，' + resp.user.nickname)
    router.push('/dashboard')
  } catch (error) {
    errorMsg.value = getErrorMessage(error, '登录失败，请检查邮箱或密码')
  } finally {
    loading.value = false
  }
}

async function handleGuest() {
  errorMsg.value = ''
  guestLoading.value = true
  try {
    const resp = await authApi.createGuest()
    auth.applyAuth(resp)
    ElMessage.success('已开启游客体验模式，随时可升级为正式账号')
    router.push('/dashboard')
  } catch (error) {
    errorMsg.value = getErrorMessage(error, '开启游客模式失败，请稍后重试')
  } finally {
    guestLoading.value = false
  }
}
</script>
