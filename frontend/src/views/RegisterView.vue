<template>
  <div class="flex min-h-screen items-center justify-center bg-[var(--lifeos-bg)] p-6">
    <div class="lifeos-card w-full max-w-[440px] p-8 shadow-sm">
      <div class="mb-6 flex items-center gap-3">
        <div class="flex h-9 w-9 items-center justify-center rounded-xl bg-blue-600 text-white">
          <Compass class="h-5 w-5" />
        </div>
        <div>
          <h1 class="text-xl font-bold">创建 LifeOS 账号</h1>
          <p class="text-xs text-[var(--lifeos-text-muted)]">数据严格隔离，个人隐私仅本人可见</p>
        </div>
      </div>

      <el-alert
        v-if="errorMsg"
        type="error"
        show-icon
        :closable="false"
        class="!mb-4"
      >
        <template #title>
          <div class="flex flex-wrap items-center gap-2">
            <span>{{ errorMsg }}</span>
            <router-link
              v-if="errorMsg.includes('已被注册')"
              to="/login"
              class="font-semibold text-blue-600 underline"
            >
              直接去登录
            </router-link>
          </div>
        </template>
      </el-alert>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="handleRegister">
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" size="large" placeholder="你希望系统如何称呼你" @input="errorMsg = ''" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" size="large" placeholder="name@example.com" @input="errorMsg = ''" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" size="large" type="password" show-password placeholder="至少 8 位，需同时包含字母与数字" @input="errorMsg = ''" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="form.confirmPassword" size="large" type="password" show-password placeholder="再次输入密码" @input="errorMsg = ''" />
        </el-form-item>

        <el-button type="primary" size="large" class="mt-2 w-full" :loading="loading" native-type="submit">
          注册并进入工作台
        </el-button>
      </el-form>

      <div class="mt-5 text-center text-sm text-[var(--lifeos-text-muted)]">
        已有账号？
        <router-link to="/login" class="font-medium text-blue-600 hover:underline">返回登录</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { Compass } from 'lucide-vue-next'
import { authApi } from '@/api'
import { getErrorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref<FormInstance>()
const loading = ref(false)
const errorMsg = ref('')

const form = reactive({
  nickname: '',
  email: '',
  password: '',
  confirmPassword: ''
})

const rules: FormRules = {
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请设置密码', trigger: 'blur' },
    { min: 8, message: '密码至少 8 位', trigger: 'blur' },
    {
      validator: (_r, val, cb) => {
        if (val && (!/[A-Za-z]/.test(val) || !/\d/.test(val))) {
          cb(new Error('密码需同时包含字母与数字'))
        } else {
          cb()
        }
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_r, val, cb) => {
        if (val !== form.password) cb(new Error('两次输入的密码不一致'))
        else cb()
      },
      trigger: 'blur'
    }
  ]
}

async function handleRegister() {
  if (!formRef.value) return
  errorMsg.value = ''
  const valid = await formRef.value.validate().then(() => true).catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const resp = await authApi.register({
      email: form.email.trim(),
      password: form.password,
      nickname: form.nickname.trim()
    })
    auth.applyAuth(resp)
    ElMessage.success('注册成功，已为你初始化默认分类与必带清单模板')
    router.push('/dashboard')
  } catch (error) {
    errorMsg.value = getErrorMessage(error, '注册失败，请检查填写信息')
  } finally {
    loading.value = false
  }
}
</script>
