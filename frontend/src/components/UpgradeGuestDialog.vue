<template>
  <el-dialog v-model="visible" title="升级为正式账号" width="440px" destroy-on-close>
    <p class="mb-4 text-sm text-[var(--lifeos-text-muted)]">
      原地绑定邮箱与密码后，你在游客模式下创建的所有目标、任务、必带清单、习惯、专注与日记将 100% 完整保留。
    </p>
    <el-alert
      v-if="errorMsg"
      :title="errorMsg"
      type="error"
      show-icon
      :closable="false"
      class="!mb-4"
    />
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="邮箱" prop="email">
        <el-input v-model="form.email" placeholder="请输入你的常用邮箱" @input="errorMsg = ''" />
      </el-form-item>
      <el-form-item label="登录密码" prop="password">
        <el-input v-model="form.password" type="password" show-password placeholder="至少 8 位，需同时包含字母与数字" @input="errorMsg = ''" />
      </el-form-item>
      <el-form-item label="昵称" prop="nickname">
        <el-input v-model="form.nickname" placeholder="设置你的正式昵称" @input="errorMsg = ''" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">稍后再说</el-button>
      <el-button type="primary" :loading="loading" @click="submit">确认转正</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { getErrorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const props = defineProps<{ modelValue: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [boolean]; upgraded: [] }>()

const auth = useAuthStore()
const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const formRef = ref<FormInstance>()
const loading = ref(false)
const errorMsg = ref('')
const form = reactive({
  email: '',
  password: '',
  nickname: auth.user?.nickname || 'LifeOS 用户'
})

watch(visible, (v) => {
  if (v) {
    errorMsg.value = ''
    form.email = ''
    form.password = ''
    form.nickname = auth.user?.nickname === '体验用户' ? '' : (auth.user?.nickname || '')
  }
})

const rules: FormRules = {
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
  ]
}

async function submit() {
  if (!formRef.value) return
  errorMsg.value = ''
  const valid = await formRef.value.validate().then(() => true).catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const resp = await authApi.upgradeGuest({
      email: form.email.trim(),
      password: form.password,
      nickname: form.nickname.trim() || undefined
    })
    auth.applyAuth(resp)
    ElMessage.success('账号已成功升级为正式账号，所有历史数据已完整保留！')
    visible.value = false
    emit('upgraded')
  } catch (error) {
    errorMsg.value = getErrorMessage(error, '转正失败，请检查邮箱或密码')
  } finally {
    loading.value = false
  }
}
</script>
