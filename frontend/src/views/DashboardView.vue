<template>
  <div v-loading="loading" class="space-y-6">
    <!-- Top Dynamic Hero Poster Banner -->
    <section
      class="relative overflow-hidden rounded-2xl border border-slate-200/70 shadow-sm dark:border-slate-700/60"
    >
      <!-- Atmospheric vector banner background -->
      <img
        :src="activeBanner.src"
        :alt="activeBanner.label"
        class="pointer-events-none absolute inset-0 h-full w-full scale-[1.01] select-none object-cover transition-all duration-500"
      />
      <!-- Directional readability overlay -->
      <div
        class="pointer-events-none absolute inset-0 bg-gradient-to-r from-slate-950/65 via-slate-950/32 to-slate-950/15 dark:from-slate-950/78 dark:via-slate-950/48 dark:to-slate-950/28"
      />
      <div
        class="pointer-events-none absolute inset-0 bg-gradient-to-t from-slate-950/40 via-transparent to-transparent"
      />

      <!-- Content overlay -->
      <div class="relative z-10 flex min-h-[184px] flex-col justify-between gap-5 px-6 py-6 sm:px-8 lg:flex-row lg:items-end lg:justify-between">
        <div class="max-w-2xl">
          <div class="mb-3 flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              title="点击切换预览早 / 午 / 晚海报氛围"
              class="inline-flex items-center gap-1.5 rounded-full border border-white/25 bg-white/15 px-3 py-1 text-xs font-medium text-white backdrop-blur-md transition hover:bg-white/25"
              @click="cycleBannerTheme"
            >
              <component :is="activeBanner.icon" class="h-3.5 w-3.5" />
              <span>{{ activeBanner.label }}</span>
            </button>
            <span class="text-xs font-medium tracking-wide text-white/75">
              LifeOS · 让时间有方向，让成长看得见
            </span>
          </div>

          <h1 class="text-2xl font-bold tracking-tight text-white drop-shadow-sm sm:text-[28px] sm:leading-snug">
            {{ overview?.greeting || '欢迎回来' }}，{{ auth.user?.nickname || overview?.user.nickname || '' }}
          </h1>

          <div class="mt-2.5 flex flex-wrap items-center gap-3 text-sm text-white/90">
            <span class="font-medium tracking-wide drop-shadow-sm">
              {{ formattedToday }} · 今日任务完成率
              <strong class="tabular-nums font-semibold text-white">{{ overview?.todayTasks.completionRate ?? 0 }}%</strong>
            </span>
            <span class="hidden h-1.5 w-24 overflow-hidden rounded-full bg-white/25 sm:inline-block">
              <span
                class="block h-full rounded-full bg-emerald-300 transition-all duration-500"
                :style="{ width: `${overview?.todayTasks.completionRate ?? 0}%` }"
              />
            </span>
          </div>
        </div>

        <div class="flex flex-wrap items-center gap-2.5">
          <button
            type="button"
            class="inline-flex h-9 items-center rounded-xl bg-white px-4 text-sm font-semibold text-slate-900 shadow-sm transition hover:bg-blue-50 active:scale-[0.98]"
            @click="quickTaskDialog = true"
          >
            <Plus class="mr-1.5 h-4 w-4 text-blue-600" />快速添加任务
          </button>
          <button
            type="button"
            class="inline-flex h-9 items-center rounded-xl border border-white/25 bg-white/15 px-3.5 text-sm font-medium text-white backdrop-blur-md transition hover:bg-white/25 active:scale-[0.98]"
            @click="router.push('/planner/focus')"
          >
            <Timer class="mr-1.5 h-4 w-4 text-violet-200" />开始专注
          </button>
          <button
            type="button"
            class="inline-flex h-9 items-center rounded-xl border border-white/25 bg-white/15 px-3.5 text-sm font-medium text-white backdrop-blur-md transition hover:bg-white/25 active:scale-[0.98]"
            @click="router.push('/journal')"
          >
            <BookOpen class="mr-1.5 h-4 w-4 text-rose-200" />记录日记
          </button>
          <button
            type="button"
            class="inline-flex h-9 items-center rounded-xl border border-white/25 bg-white/15 px-3.5 text-sm font-medium text-white backdrop-blur-md transition hover:bg-white/25 active:scale-[0.98]"
            @click="router.push('/habits')"
          >
            <Flame class="mr-1.5 h-4 w-4 text-amber-200" />习惯打卡
          </button>
        </div>
      </div>
    </section>

    <!-- 4 KPI Cards -->
    <div class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
      <div class="lifeos-card p-5">
        <div class="flex items-center justify-between text-xs font-medium text-[var(--lifeos-text-muted)]">
          <span>今日任务</span>
          <CheckSquare class="h-4 w-4 text-blue-500" />
        </div>
        <div class="mt-3 flex items-baseline gap-2">
          <span class="tabular-nums text-3xl font-bold">{{ overview?.todayTasks.completed ?? 0 }}</span>
          <span class="tabular-nums text-sm text-[var(--lifeos-text-muted)]">/ {{ overview?.todayTasks.total ?? 0 }} 项</span>
        </div>
        <el-progress :percentage="overview?.todayTasks.completionRate ?? 0" :stroke-width="6" :show-text="false" class="mt-3" />
      </div>

      <div class="lifeos-card p-5">
        <div class="flex items-center justify-between text-xs font-medium text-[var(--lifeos-text-muted)]">
          <span>今日习惯打卡</span>
          <Flame class="h-4 w-4 text-emerald-500" />
        </div>
        <div class="mt-3 flex items-baseline gap-2">
          <span class="tabular-nums text-3xl font-bold">{{ overview?.habitStats.checkedCount ?? 0 }}</span>
          <span class="tabular-nums text-sm text-[var(--lifeos-text-muted)]">/ {{ overview?.habitStats.scheduledTotal ?? 0 }} 个</span>
        </div>
        <div class="mt-2.5 text-xs text-[var(--lifeos-text-muted)]">
          最高当前连续打卡 <span class="tabular-nums font-semibold text-emerald-600 dark:text-emerald-400">{{ overview?.habitStats.maxCurrentStreak ?? 0 }}</span> 天
        </div>
      </div>

      <div class="lifeos-card p-5">
        <div class="flex items-center justify-between text-xs font-medium text-[var(--lifeos-text-muted)]">
          <span>今日有效专注</span>
          <Timer class="h-4 w-4 text-violet-500" />
        </div>
        <div class="mt-3 flex items-baseline gap-2">
          <span class="tabular-nums text-3xl font-bold">{{ overview?.focusStats.totalFocusMin ?? 0 }}</span>
          <span class="text-sm text-[var(--lifeos-text-muted)]">分钟</span>
        </div>
        <div class="mt-2.5 text-xs text-[var(--lifeos-text-muted)]">
          今日完成 <span class="tabular-nums font-semibold">{{ overview?.focusStats.sessionCount ?? 0 }}</span> 次专注
          <span v-if="overview?.focusStats.activeSession" class="ml-1.5 rounded bg-violet-100 px-1.5 py-0.5 text-violet-700 dark:bg-violet-950 dark:text-violet-300">计时中</span>
        </div>
      </div>

      <div class="lifeos-card p-5">
        <div class="flex items-center justify-between text-xs font-medium text-[var(--lifeos-text-muted)]">
          <span>进行中目标</span>
          <Target class="h-4 w-4 text-amber-500" />
        </div>
        <div class="mt-3 flex items-baseline gap-2">
          <span class="tabular-nums text-3xl font-bold">{{ overview?.activeGoals.length ?? 0 }}</span>
          <span class="text-sm text-[var(--lifeos-text-muted)]">个长期目标</span>
        </div>
        <div class="mt-2.5 text-xs text-[var(--lifeos-text-muted)]">
          <router-link to="/goals" class="text-blue-600 hover:underline">查看目标与阶段拆解 →</router-link>
        </div>
      </div>
    </div>

    <!-- Overdue & Checklist Alerts -->
    <div v-if="(overview?.overdueTasks.length ?? 0) > 0 || (overview?.todayChecklistAlerts.length ?? 0) > 0" class="grid grid-cols-1 gap-4 lg:grid-cols-2">
      <div v-if="(overview?.overdueTasks.length ?? 0) > 0" class="rounded-2xl border border-amber-200 bg-amber-50/80 p-4 dark:border-amber-900/50 dark:bg-amber-950/30">
        <div class="flex items-center justify-between">
          <div class="flex items-center gap-2 text-sm font-semibold text-amber-800 dark:text-amber-300">
            <AlertTriangle class="h-4 w-4" />
            <span>你有 {{ overview!.overdueTasks.length }} 项逾期未完成任务（不计入今日完成率）</span>
          </div>
          <el-button size="small" type="warning" plain @click="postponeAllOverdue">一键顺延到今天</el-button>
        </div>
        <div class="mt-3 space-y-1.5">
          <div
            v-for="t in overview!.overdueTasks.slice(0, 4)"
            :key="t.id"
            class="flex items-center justify-between rounded-lg bg-white/70 px-3 py-1.5 text-sm dark:bg-slate-900/50"
          >
            <span class="truncate">{{ t.title }}</span>
            <span class="tabular-nums shrink-0 text-xs text-amber-700 dark:text-amber-400">原截止 {{ t.dueDate }}</span>
          </div>
        </div>
      </div>

      <div v-if="(overview?.todayChecklistAlerts.length ?? 0) > 0" class="rounded-2xl border border-blue-200 bg-blue-50/80 p-4 dark:border-blue-900/50 dark:bg-blue-950/30">
        <div class="flex items-center justify-between">
          <div class="flex items-center gap-2 text-sm font-semibold text-blue-800 dark:text-blue-300">
            <ClipboardCheck class="h-4 w-4" />
            <span>今日日程行前/备考必带清单待核对</span>
          </div>
          <el-button size="small" type="primary" plain @click="router.push('/planner/tasks')">前往核对</el-button>
        </div>
        <div class="mt-3 space-y-1.5">
          <div
            v-for="t in overview!.todayChecklistAlerts"
            :key="t.id"
            class="flex items-center justify-between rounded-lg bg-white/70 px-3 py-1.5 text-sm dark:bg-slate-900/50"
          >
            <span class="truncate font-medium">{{ t.title }}</span>
            <span class="tabular-nums shrink-0 text-xs text-blue-700 dark:text-blue-300">已核对 {{ t.checklistChecked }} / {{ t.checklistTotal }} 项</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Main 2-Column Content -->
    <div class="grid grid-cols-1 gap-6 lg:grid-cols-12">
      <!-- Left 7 cols: Today Key Tasks + Active Goals -->
      <div class="space-y-6 lg:col-span-7">
        <div class="lifeos-card p-5">
          <div class="mb-4 flex items-center justify-between">
            <h2 class="text-base font-semibold">今日重点任务</h2>
            <router-link to="/planner/tasks" class="text-xs font-medium text-blue-600 hover:underline">管理全部任务 →</router-link>
          </div>
          <div v-if="(overview?.todayKeyTasks.length ?? 0) === 0" class="py-8 text-center text-sm text-[var(--lifeos-text-muted)]">
            今日暂无任务安排，点击右上角「快速添加任务」开始规划吧。
          </div>
          <div v-else class="space-y-2">
            <div
              v-for="task in overview!.todayKeyTasks"
              :key="task.id"
              class="flex items-center justify-between gap-3 rounded-xl border border-[var(--lifeos-border)] px-3.5 py-2.5 transition hover:bg-[var(--lifeos-surface-subtle)]"
            >
              <div class="flex min-w-0 flex-1 items-center gap-3">
                <el-checkbox :model-value="task.status === 'DONE'" @change="(val: any) => toggleTask(task, Boolean(val))" />
                <div class="min-w-0">
                  <div class="truncate text-sm font-medium" :class="task.status === 'DONE' ? 'line-through text-[var(--lifeos-text-muted)]' : ''">
                    {{ task.title }}
                  </div>
                  <div class="mt-0.5 flex flex-wrap items-center gap-2 text-xs text-[var(--lifeos-text-muted)]">
                    <span v-if="task.categoryName" class="inline-flex items-center gap-1">
                      <span class="h-2 w-2 rounded-full" :style="{ backgroundColor: task.categoryColor || '#3B82F6' }" />
                      {{ task.categoryName }}
                    </span>
                    <span v-if="task.goalTitle" class="text-blue-600 dark:text-blue-400">目标: {{ task.goalTitle }}</span>
                    <span v-if="task.checklistTotal > 0" class="rounded bg-emerald-50 px-1.5 py-0.5 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300">
                      必带 {{ task.checklistChecked }}/{{ task.checklistTotal }}
                    </span>
                  </div>
                </div>
              </div>
              <el-tag :type="priorityTag(task.priority)" size="small" effect="plain">
                {{ priorityLabel(task.priority) }}
              </el-tag>
            </div>
          </div>
        </div>

        <div class="lifeos-card p-5">
          <div class="mb-4 flex items-center justify-between">
            <h2 class="text-base font-semibold">进行中的长期目标</h2>
            <router-link to="/goals" class="text-xs font-medium text-blue-600 hover:underline">查看全部目标 →</router-link>
          </div>
          <div v-if="(overview?.activeGoals.length ?? 0) === 0" class="py-6 text-center text-sm text-[var(--lifeos-text-muted)]">
            还没有进行中的长期目标，去创建一个并拆分为阶段计划吧。
          </div>
          <div v-else class="space-y-4">
            <div
              v-for="goal in overview!.activeGoals.slice(0, 4)"
              :key="goal.id"
              class="cursor-pointer rounded-xl border border-[var(--lifeos-border)] p-4 hover:border-blue-400"
              @click="router.push(`/goals/${goal.id}`)"
            >
              <div class="flex items-center justify-between">
                <span class="font-medium">{{ goal.title }}</span>
                <span class="tabular-nums text-xs text-[var(--lifeos-text-muted)]">
                  {{ goal.targetDate ? `预计截止 ${goal.targetDate}` : '长期推进' }}
                </span>
              </div>
              <div class="mt-2.5">
                <div v-if="goal.progressPercent === null" class="text-xs text-amber-600">尚未建立执行计划（请为阶段关联任务）</div>
                <template v-else>
                  <div class="mb-1 flex items-center justify-between text-xs text-[var(--lifeos-text-muted)]">
                    <span>已完成 {{ goal.completedTasks }} / {{ goal.totalValidTasks }} 项有效任务</span>
                    <span class="tabular-nums font-semibold text-blue-600">{{ goal.progressPercent }}%</span>
                  </div>
                  <el-progress :percentage="goal.progressPercent" :stroke-width="7" :show-text="false" />
                </template>
                <div v-if="goal.hasEmptyMilestone" class="mt-1.5 text-xs text-amber-600 dark:text-amber-400">
                  提示：仍有 {{ goal.emptyMilestoneCount }} 个阶段尚未拆解任务
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Right 5 cols: Today Habits + Focus Card -->
      <div class="space-y-6 lg:col-span-5">
        <div class="lifeos-card p-5">
          <div class="mb-4 flex items-center justify-between">
            <h2 class="text-base font-semibold">今日习惯打卡</h2>
            <router-link to="/habits" class="text-xs font-medium text-blue-600 hover:underline">全部习惯 →</router-link>
          </div>
          <div v-if="(overview?.todayHabits.length ?? 0) === 0" class="py-8 text-center text-sm text-[var(--lifeos-text-muted)]">
            今日暂无计划习惯，去习惯页建立你的每日好习惯吧。
          </div>
          <div v-else class="space-y-2.5">
            <div
              v-for="habit in overview!.todayHabits"
              :key="habit.id"
              class="flex items-center justify-between rounded-xl border border-[var(--lifeos-border)] px-3.5 py-3"
            >
              <div class="flex items-center gap-3">
                <span class="h-3 w-3 rounded-full" :style="{ backgroundColor: habit.color }" />
                <div>
                  <div class="text-sm font-medium">{{ habit.name }}</div>
                  <div class="text-xs text-[var(--lifeos-text-muted)]">连续 {{ habit.currentStreak }} 天 · 累计 {{ habit.totalCheckins }} 天</div>
                </div>
              </div>
              <el-button
                size="small"
                :type="habit.checkedToday ? 'success' : 'primary'"
                :plain="!habit.checkedToday"
                @click="toggleHabit(habit)"
              >
                {{ habit.checkedToday ? '已打卡' : '打卡' }}
              </el-button>
            </div>
          </div>
        </div>

        <div class="lifeos-card p-5">
          <div class="mb-3 flex items-center justify-between">
            <h2 class="text-base font-semibold">专注状态</h2>
            <router-link to="/planner/focus" class="text-xs font-medium text-blue-600 hover:underline">进入番茄钟 →</router-link>
          </div>
          <div v-if="overview?.focusStats.activeSession" class="rounded-xl bg-violet-50 p-4 dark:bg-violet-950/40">
            <div class="text-sm font-semibold text-violet-700 dark:text-violet-300">
              正在专注：{{ overview.focusStats.activeSession.taskTitle || '自由专注' }}
            </div>
            <div class="mt-1 text-xs text-violet-600 dark:text-violet-400">
              当前状态：{{ overview.focusStats.activeSession.status === 'RUNNING' ? '计时进行中' : '已暂停' }} · 剩余约 {{ Math.ceil(overview.focusStats.activeSession.remainingSec / 60) }} 分钟
            </div>
            <el-button size="small" type="primary" class="mt-3" @click="router.push('/planner/focus')">回到计时器</el-button>
          </div>
          <div v-else-if="overview?.focusStats.latestCompleted" class="rounded-xl border border-[var(--lifeos-border)] p-4 text-sm">
            <div class="text-xs text-[var(--lifeos-text-muted)]">今日最近一次专注</div>
            <div class="mt-1 font-medium">{{ overview.focusStats.latestCompleted.taskTitle || '自由专注' }}</div>
            <div class="mt-1 text-xs text-[var(--lifeos-text-muted)]">
              有效时长 {{ Math.round(overview.focusStats.latestCompleted.accumulatedSec / 60) }} 分钟
            </div>
          </div>
          <div v-else class="py-6 text-center text-sm text-[var(--lifeos-text-muted)]">
            今日尚未产生专注记录，来一个 25 分钟番茄钟吧。
          </div>
        </div>
      </div>
    </div>

    <!-- Quick Add Task Dialog -->
    <el-dialog v-model="quickTaskDialog" title="快速添加今日任务" width="460px" destroy-on-close>
      <el-form :model="quickForm" label-position="top">
        <el-form-item label="任务名称" required>
          <el-input v-model="quickForm.title" placeholder="例如：完成数据结构第二章习题" />
        </el-form-item>
        <div class="grid grid-cols-2 gap-3">
          <el-form-item label="优先级">
            <el-select v-model="quickForm.priority" class="w-full">
              <el-option label="高优先级" value="HIGH" />
              <el-option label="中优先级" value="MEDIUM" />
              <el-option label="低优先级" value="LOW" />
            </el-select>
          </el-form-item>
          <el-form-item label="计划日期">
            <el-date-picker v-model="quickForm.dueDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="quickTaskDialog = false">取消</el-button>
        <el-button type="primary" :loading="savingQuick" @click="submitQuickTask">创建任务</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import {
  AlertTriangle,
  BookOpen,
  CheckSquare,
  ClipboardCheck,
  Flame,
  MoonStar,
  Plus,
  Sun,
  Sunrise,
  Target,
  Timer
} from 'lucide-vue-next'
import { dashboardApi, habitApi, taskApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import type { DashboardOverview, HabitView, TaskItem } from '@/types/api'
import bannerMorning from '@/assets/banners/banner-morning.svg'
import bannerDay from '@/assets/banners/banner-day.svg'
import bannerNight from '@/assets/banners/banner-night.svg'

type BannerKey = 'morning' | 'day' | 'night'

const BANNER_THEMES: Record<BannerKey, { src: string; label: string; icon: typeof Sun }> = {
  morning: { src: bannerMorning, label: '晨曦微光', icon: Sunrise },
  day: { src: bannerDay, label: '晴空午后', icon: Sun },
  night: { src: bannerNight, label: '静谧星空', icon: MoonStar }
}

function detectNaturalBanner(): BannerKey {
  const hour = dayjs().hour()
  if (hour >= 6 && hour < 12) return 'morning'
  if (hour >= 12 && hour < 18) return 'day'
  return 'night'
}

const manualBanner = ref<BannerKey | null>(null)
const activeBannerKey = computed<BannerKey>(() => manualBanner.value ?? detectNaturalBanner())
const activeBanner = computed(() => BANNER_THEMES[activeBannerKey.value])

function cycleBannerTheme() {
  const order: BannerKey[] = ['morning', 'day', 'night']
  const idx = order.indexOf(activeBannerKey.value)
  manualBanner.value = order[(idx + 1) % order.length]
}

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const overview = ref<DashboardOverview | null>(null)
const quickTaskDialog = ref(false)
const savingQuick = ref(false)

const quickForm = reactive({
  title: '',
  priority: 'MEDIUM',
  dueDate: dayjs().format('YYYY-MM-DD')
})

const formattedToday = computed(() => {
  const d = overview.value?.today ? dayjs(overview.value.today) : dayjs()
  const weekdays = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
  return `${d.format('YYYY年MM月DD日')} ${weekdays[d.day()]}`
})

async function fetchOverview() {
  loading.value = true
  try {
    overview.value = await dashboardApi.overview()
  } finally {
    loading.value = false
  }
}

async function toggleTask(task: TaskItem, done: boolean) {
  await taskApi.updateStatus(task.id, done ? 'DONE' : 'TODO')
  ElMessage.success(done ? '任务已完成' : '已取消完成状态')
  await fetchOverview()
}

async function toggleHabit(habit: HabitView) {
  if (habit.checkedToday) {
    await habitApi.undoCheckIn(habit.id)
    ElMessage.info('已取消今日打卡')
  } else {
    await habitApi.checkIn(habit.id)
    ElMessage.success('习惯打卡成功！')
  }
  await fetchOverview()
}

async function postponeAllOverdue() {
  const res = await taskApi.postponeOverdue()
  ElMessage.success(`已将 ${res.updatedCount} 项逾期任务顺延至今天`)
  await fetchOverview()
}

async function submitQuickTask() {
  if (!quickForm.title.trim()) {
    ElMessage.warning('请输入任务名称')
    return
  }
  savingQuick.value = true
  try {
    await taskApi.create({
      title: quickForm.title.trim(),
      priority: quickForm.priority,
      dueDate: quickForm.dueDate || null
    })
    ElMessage.success('任务已创建')
    quickForm.title = ''
    quickTaskDialog.value = false
    await fetchOverview()
  } finally {
    savingQuick.value = false
  }
}

function priorityLabel(p: string) {
  return p === 'HIGH' ? '高' : p === 'LOW' ? '低' : '中'
}

function priorityTag(p: string): 'danger' | 'warning' | 'info' {
  return p === 'HIGH' ? 'danger' : p === 'LOW' ? 'info' : 'warning'
}

onMounted(fetchOverview)
</script>
