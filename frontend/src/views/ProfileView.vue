<template>
  <div class="space-y-6">
    <div>
      <h1 class="text-2xl font-bold tracking-tight">个人中心</h1>
      <p class="mt-0.5 text-sm text-[var(--lifeos-text-muted)]">管理个人资料、安全密码、主题偏好、常用必带清单模板及全量 JSON 数据导出</p>
    </div>

    <div class="grid grid-cols-1 gap-6 lg:grid-cols-12">
      <!-- Left 7 Cols: Profile & Settings -->
      <div class="space-y-6 lg:col-span-7">
        <!-- Profile Card -->
        <div class="lifeos-card p-6">
          <div class="mb-5 flex items-center justify-between">
            <h2 class="text-base font-semibold">个人资料</h2>
            <el-button v-if="auth.isGuest" type="warning" size="small" @click="showUpgrade = true">升级为正式账号</el-button>
          </div>

          <div class="mb-5 flex items-center gap-4">
            <el-avatar :size="64" :src="auth.user?.avatarUrl || undefined" class="bg-blue-600 text-xl font-bold text-white">
              {{ (auth.user?.nickname || 'U').slice(0, 1).toUpperCase() }}
            </el-avatar>
            <div>
              <input ref="fileInput" type="file" accept="image/png,image/jpeg,image/webp" class="hidden" @change="onFileSelected" />
              <el-button size="small" :loading="uploading" @click="fileInput?.click()">上传本地头像</el-button>
              <div class="mt-1 text-xs text-[var(--lifeos-text-muted)]">支持 JPG / PNG / WebP，不超过 2MB</div>
            </div>
          </div>

          <el-form :model="profileForm" label-position="top">
            <div class="grid grid-cols-2 gap-4">
              <el-form-item label="昵称">
                <el-input v-model="profileForm.nickname" />
              </el-form-item>
              <el-form-item label="账号邮箱">
                <el-input :model-value="auth.user?.email || '游客模式未绑定'" disabled />
              </el-form-item>
            </div>
            <el-form-item label="个人简介">
              <el-input v-model="profileForm.bio" type="textarea" :rows="2" placeholder="写一句激励自己的话…" />
            </el-form-item>
            <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存资料</el-button>
          </el-form>
        </div>

        <!-- Preferences -->
        <div class="lifeos-card p-6">
          <h2 class="mb-4 text-base font-semibold">个性化与番茄默认时长</h2>
          <el-form :model="settingsForm" label-position="top">
            <el-form-item label="外观主题">
              <el-radio-group v-model="settingsForm.themeMode" @change="onThemePreview">
                <el-radio-button value="LIGHT">浅色模式</el-radio-button>
                <el-radio-button value="DARK">深色模式</el-radio-button>
                <el-radio-button value="SYSTEM">跟随系统</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <div class="grid grid-cols-3 gap-3">
              <el-form-item label="默认专注（分）">
                <el-input-number v-model="settingsForm.focusDefaultMin" :min="1" :max="180" class="w-full" />
              </el-form-item>
              <el-form-item label="短休息（分）">
                <el-input-number v-model="settingsForm.shortBreakMin" :min="1" :max="60" class="w-full" />
              </el-form-item>
              <el-form-item label="长休息（分）">
                <el-input-number v-model="settingsForm.longBreakMin" :min="1" :max="90" class="w-full" />
              </el-form-item>
            </div>
            <el-button type="primary" :loading="savingSettings" @click="saveSettings">保存设置</el-button>
          </el-form>
        </div>

        <!-- Checklist Templates Manager -->
        <div class="lifeos-card p-6">
          <div class="mb-4 flex items-center justify-between">
            <div>
              <h2 class="text-base font-semibold">行前 / 备考常用必带清单模板</h2>
              <p class="text-xs text-[var(--lifeos-text-muted)]">可在任务规划中一键套用到任意日程（修改任务清单不影响原模板）</p>
            </div>
            <el-button size="small" type="primary" plain @click="openNewTemplate">+ 新建模板</el-button>
          </div>
          <div class="space-y-3">
            <div v-for="tpl in templates" :key="tpl.id" class="rounded-xl border border-[var(--lifeos-border)] p-3.5">
              <div class="flex items-center justify-between">
                <span class="font-medium">{{ tpl.name }}</span>
                <el-button size="small" type="danger" text @click="deleteTemplate(tpl)">删除</el-button>
              </div>
              <div class="mt-2 flex flex-wrap gap-1.5">
                <span
                  v-for="(it, idx) in tpl.items"
                  :key="idx"
                  class="rounded-md bg-[var(--lifeos-surface-subtle)] px-2 py-0.5 text-xs"
                >
                  {{ it.itemName }}<span v-if="it.locationHint" class="text-[var(--lifeos-text-muted)]">（{{ it.locationHint }}）</span>
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Right 5 Cols: Security + Data Export + About -->
      <div class="space-y-6 lg:col-span-5">
        <div v-if="!auth.isGuest" class="lifeos-card p-6">
          <h2 class="mb-4 text-base font-semibold">修改密码</h2>
          <el-form :model="pwdForm" label-position="top">
            <el-form-item label="原密码">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码（至少 8 位含字母与数字）">
              <el-input v-model="pwdForm.newPassword" type="password" show-password />
            </el-form-item>
            <el-button type="warning" plain :loading="changingPwd" @click="handleChangePassword">更新密码并重新登录</el-button>
          </el-form>
        </div>

        <div class="lifeos-card p-6">
          <h2 class="mb-2 text-base font-semibold">个人数据管理与导出</h2>
          <p class="mb-4 text-xs leading-relaxed text-[var(--lifeos-text-muted)]">
            你的所有任务、必带清单、目标、专注、习惯打卡与私人日记归属于个人独立空间。随时可导出完整结构化 JSON 备份文件。
          </p>
          <div class="flex flex-wrap gap-2.5">
            <el-button type="primary" plain :loading="exporting" @click="exportJson">导出个人全量数据 (JSON)</el-button>
            <el-button plain @click="clearLocalCache">清理本地缓存</el-button>
          </div>
        </div>

        <div class="lifeos-card p-6 text-sm">
          <h2 class="mb-3 text-base font-semibold">关于 LifeOS</h2>
          <div class="space-y-2 text-xs text-[var(--lifeos-text-muted)]">
            <div><strong class="text-[var(--lifeos-text)]">产品名称：</strong>LifeOS 个人效率与生活管理系统</div>
            <div><strong class="text-[var(--lifeos-text)]">当前版本：</strong>V1.0（Windows 桌面端课设基线）</div>
            <div><strong class="text-[var(--lifeos-text)]">开源协议：</strong>MIT License</div>
            <div><strong class="text-[var(--lifeos-text)]">隐私承诺：</strong>日记与个人业务数据严格按用户隔离，默认仅本人可见。</div>
          </div>
        </div>
      </div>
    </div>

    <!-- New Template Dialog -->
    <el-dialog v-model="tplDialog" title="新建必带清单模板" width="500px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="模板名称" required>
          <el-input v-model="tplForm.name" placeholder="例如：去图书馆自习必带" />
        </el-form-item>
        <div class="mb-2 flex items-center justify-between text-xs font-medium">
          <span>必带物品明细</span>
          <el-button size="small" text type="primary" @click="tplForm.items.push({ itemName: '', locationHint: '' })">+ 添加一行</el-button>
        </div>
        <div class="space-y-2">
          <div v-for="(row, i) in tplForm.items" :key="i" class="flex gap-2">
            <el-input v-model="row.itemName" placeholder="物品名" class="flex-1" />
            <el-input v-model="row.locationHint" placeholder="存放位置提示（可选）" class="w-40" />
            <el-button v-if="tplForm.items.length > 1" text type="danger" @click="tplForm.items.splice(i, 1)">删</el-button>
          </div>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="tplDialog = false">取消</el-button>
        <el-button type="primary" @click="saveTemplate">保存模板</el-button>
      </template>
    </el-dialog>

    <UpgradeGuestDialog v-model="showUpgrade" @upgraded="loadAll" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { templateApi, userApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore, type ThemeMode } from '@/stores/theme'
import UpgradeGuestDialog from '@/components/UpgradeGuestDialog.vue'
import type { ChecklistTemplate } from '@/types/api'

const router = useRouter()
const auth = useAuthStore()
const theme = useThemeStore()

const fileInput = ref<HTMLInputElement>()
const uploading = ref(false)
const savingProfile = ref(false)
const savingSettings = ref(false)
const changingPwd = ref(false)
const exporting = ref(false)
const showUpgrade = ref(false)

const templates = ref<ChecklistTemplate[]>([])
const tplDialog = ref(false)
const tplForm = reactive({
  name: '',
  items: [{ itemName: '', locationHint: '' }]
})

const profileForm = reactive({ nickname: '', bio: '' })
const settingsForm = reactive({
  themeMode: 'SYSTEM' as ThemeMode,
  focusDefaultMin: 25,
  shortBreakMin: 5,
  longBreakMin: 15
})
const pwdForm = reactive({ oldPassword: '', newPassword: '' })

async function loadAll() {
  const [me, settings, tpls] = await Promise.all([userApi.getMe(), userApi.getSettings(), templateApi.list()])
  auth.setUser(me)
  profileForm.nickname = me.nickname
  profileForm.bio = me.bio || ''
  settingsForm.themeMode = settings.themeMode
  settingsForm.focusDefaultMin = settings.focusDefaultMin
  settingsForm.shortBreakMin = settings.shortBreakMin
  settingsForm.longBreakMin = settings.longBreakMin
  templates.value = tpls
}

async function onFileSelected(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  uploading.value = true
  try {
    const updated = await userApi.uploadAvatar(file)
    auth.setUser(updated)
    ElMessage.success('头像已更新')
  } finally {
    uploading.value = false
    input.value = ''
  }
}

async function saveProfile() {
  if (!profileForm.nickname.trim()) {
    ElMessage.warning('昵称不能为空')
    return
  }
  savingProfile.value = true
  try {
    const updated = await userApi.updateProfile({ nickname: profileForm.nickname.trim(), bio: profileForm.bio })
    auth.setUser(updated)
    ElMessage.success('个人资料已保存')
  } finally {
    savingProfile.value = false
  }
}

function onThemePreview(val: any) {
  theme.setMode(val as ThemeMode)
}

async function saveSettings() {
  savingSettings.value = true
  try {
    const saved = await userApi.updateSettings({ ...settingsForm })
    theme.setMode(saved.themeMode)
    ElMessage.success('偏好设置已保存')
  } finally {
    savingSettings.value = false
  }
}

async function handleChangePassword() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) {
    ElMessage.warning('请填写原密码和新密码')
    return
  }
  changingPwd.value = true
  try {
    await userApi.changePassword(pwdForm)
    ElMessage.success('密码修改成功，旧凭证已失效，请重新登录')
    auth.clear()
    router.push('/login')
  } finally {
    changingPwd.value = false
  }
}

async function exportJson() {
  exporting.value = true
  try {
    const data = await userApi.exportAll()
    const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `lifeos-export-${dayjs().format('YYYYMMDD-HHmm')}.json`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('个人结构化 JSON 数据已导出')
  } finally {
    exporting.value = false
  }
}

function clearLocalCache() {
  localStorage.removeItem('lifeos_theme')
  theme.setMode('SYSTEM')
  ElMessage.success('已清理本地偏好缓存（不会影响云端数据）')
}

function openNewTemplate() {
  tplForm.name = ''
  tplForm.items = [{ itemName: '', locationHint: '' }]
  tplDialog.value = true
}

async function saveTemplate() {
  const validItems = tplForm.items.filter((i) => i.itemName.trim())
  if (!tplForm.name.trim() || validItems.length === 0) {
    ElMessage.warning('请填写模板名称和至少一项物品')
    return
  }
  await templateApi.create({ name: tplForm.name.trim(), items: validItems })
  tplDialog.value = false
  templates.value = await templateApi.list()
  ElMessage.success('模板已保存')
}

async function deleteTemplate(tpl: ChecklistTemplate) {
  await ElMessageBox.confirm(`删除模板「${tpl.name}」不会影响已经套用该模板的任务，确定继续吗？`, '删除模板', { type: 'warning' })
  await templateApi.remove(tpl.id)
  templates.value = await templateApi.list()
  ElMessage.success('模板已删除')
}

onMounted(loadAll)
</script>
