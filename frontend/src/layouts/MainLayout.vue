<template>
  <div class="flex h-screen w-screen overflow-hidden bg-[var(--lifeos-bg)] text-[var(--lifeos-text)]">
    <!-- Left Sidebar -->
    <aside class="flex w-[240px] shrink-0 flex-col border-r border-[var(--lifeos-border)] bg-[var(--lifeos-sidebar)]">
      <div class="flex h-16 items-center gap-3 px-5">
        <div class="flex h-9 w-9 items-center justify-center rounded-xl bg-blue-600 text-white shadow-sm">
          <Compass class="h-5 w-5" />
        </div>
        <div>
          <div class="text-base font-bold tracking-tight">LifeOS</div>
          <div class="text-[11px] text-[var(--lifeos-text-muted)]">个人效率与生活管理</div>
        </div>
      </div>

      <nav class="flex-1 space-y-1 overflow-y-auto px-3 py-2">
        <div class="px-3 pb-1 pt-2 text-[11px] font-semibold uppercase tracking-wider text-[var(--lifeos-text-muted)]">工作台</div>
        <router-link
          v-for="item in navPrimary"
          :key="item.path"
          :to="item.path"
          class="flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors"
          :class="isActive(item.path) ? 'bg-blue-50 text-blue-600 dark:bg-blue-950/50 dark:text-blue-400' : 'text-[var(--lifeos-text-muted)] hover:bg-[var(--lifeos-surface-subtle)] hover:text-[var(--lifeos-text)]'"
        >
          <component :is="item.icon" class="h-4 w-4 shrink-0" />
          <span>{{ item.label }}</span>
        </router-link>

        <div class="px-3 pb-1 pt-5 text-[11px] font-semibold uppercase tracking-wider text-[var(--lifeos-text-muted)]">成长与洞察</div>
        <router-link
          v-for="item in navGrowth"
          :key="item.path"
          :to="item.path"
          class="flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors"
          :class="isActive(item.path) ? 'bg-blue-50 text-blue-600 dark:bg-blue-950/50 dark:text-blue-400' : 'text-[var(--lifeos-text-muted)] hover:bg-[var(--lifeos-surface-subtle)] hover:text-[var(--lifeos-text)]'"
        >
          <component :is="item.icon" class="h-4 w-4 shrink-0" />
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <!-- Bottom User Panel -->
      <div class="border-t border-[var(--lifeos-border)] p-3">
        <div class="flex items-center justify-between gap-2 rounded-xl px-2 py-2">
          <router-link to="/profile" class="flex min-w-0 flex-1 items-center gap-2.5">
            <el-avatar :size="34" :src="auth.user?.avatarUrl || undefined" class="shrink-0 bg-blue-600 text-sm font-semibold text-white">
              {{ (auth.user?.nickname || 'U').slice(0, 1).toUpperCase() }}
            </el-avatar>
            <div class="min-w-0">
              <div class="truncate text-sm font-medium">{{ auth.user?.nickname || '加载中' }}</div>
              <div class="truncate text-[11px] text-[var(--lifeos-text-muted)]">
                {{ auth.isGuest ? '游客体验中' : (auth.user?.email || '') }}
              </div>
            </div>
          </router-link>
          <div class="flex items-center gap-1">
            <button
              class="flex h-8 w-8 items-center justify-center rounded-lg text-[var(--lifeos-text-muted)] hover:bg-[var(--lifeos-surface-subtle)] hover:text-[var(--lifeos-text)]"
              :title="theme.isDark ? '切换浅色模式' : '切换深色模式'"
              @click="toggleTheme"
            >
              <Sun v-if="theme.isDark" class="h-4 w-4" />
              <Moon v-else class="h-4 w-4" />
            </button>
            <button
              class="flex h-8 w-8 items-center justify-center rounded-lg text-[var(--lifeos-text-muted)] hover:bg-red-50 hover:text-red-500 dark:hover:bg-red-950/40"
              title="退出登录"
              @click="handleLogout"
            >
              <LogOut class="h-4 w-4" />
            </button>
          </div>
        </div>
      </div>
    </aside>

    <!-- Right Main Container -->
    <div class="flex min-w-0 flex-1 flex-col overflow-hidden">
      <!-- Guest Upgrade Banner -->
      <div
        v-if="auth.isGuest"
        class="flex items-center justify-between border-b border-amber-200 bg-amber-50 px-6 py-2 text-sm text-amber-900 dark:border-amber-900/50 dark:bg-amber-950/40 dark:text-amber-200"
      >
        <div class="flex items-center gap-2">
          <Sparkles class="h-4 w-4 shrink-0 text-amber-600" />
          <span>当前处于游客体验模式，你的操作已安全保存。绑定邮箱密码即可原地升级为正式账号，数据 100% 不丢失。</span>
        </div>
        <el-button size="small" type="warning" plain @click="showUpgrade = true">立即升级转正</el-button>
      </div>

      <!-- Main Workspace Scroll Area -->
      <main class="flex-1 overflow-y-auto px-8 py-6">
        <div class="mx-auto max-w-[1360px]">
          <router-view />
        </div>
      </main>
    </div>

    <UpgradeGuestDialog v-model="showUpgrade" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  BarChart3,
  BookOpen,
  Calendar,
  CheckSquare,
  Compass,
  Flame,
  LayoutDashboard,
  LogOut,
  Moon,
  Sparkles,
  Sun,
  Target,
  Timer,
  User as UserIcon
} from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import { userApi } from '@/api'
import UpgradeGuestDialog from '@/components/UpgradeGuestDialog.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const theme = useThemeStore()
const showUpgrade = ref(false)

const navPrimary = [
  { path: '/dashboard', label: '首页总览', icon: LayoutDashboard },
  { path: '/planner/tasks', label: '任务规划', icon: CheckSquare },
  { path: '/planner/calendar', label: '月历视图', icon: Calendar },
  { path: '/planner/focus', label: '番茄专注', icon: Timer }
]

const navGrowth = [
  { path: '/goals', label: '目标管理', icon: Target },
  { path: '/habits', label: '习惯养成', icon: Flame },
  { path: '/journal', label: '每日日记', icon: BookOpen },
  { path: '/insights', label: '数据洞察', icon: BarChart3 },
  { path: '/profile', label: '个人中心', icon: UserIcon }
]

function isActive(path: string) {
  return route.path === path || (path !== '/dashboard' && route.path.startsWith(path + '/'))
}

function toggleTheme() {
  const next = theme.isDark ? 'LIGHT' : 'DARK'
  theme.setMode(next)
  userApi.updateSettings({ themeMode: next }).catch(() => {})
}

async function handleLogout() {
  await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', {
    confirmButtonText: '退出',
    cancelButtonText: '取消',
    type: 'warning'
  })
  await auth.logout()
  ElMessage.success('已安全退出登录')
  router.push('/login')
}

onMounted(async () => {
  try {
    await auth.refreshMe()
    const settings = await userApi.getSettings()
    if (settings.themeMode) {
      theme.setMode(settings.themeMode)
    }
  } catch {
    // 401 handled by interceptor
  }
})
</script>
