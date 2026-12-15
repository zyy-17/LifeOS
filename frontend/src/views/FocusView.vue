<template>
  <div class="space-y-6">
    <div>
      <h1 class="text-2xl font-bold tracking-tight">番茄专注</h1>
      <p class="mt-0.5 text-sm text-[var(--lifeos-text-muted)]">基于后端真实时间戳状态机，刷新页面自动恢复，暂停时长严格剔除</p>
    </div>

    <div class="grid grid-cols-1 gap-6 lg:grid-cols-12">
      <!-- Left: Timer Stage -->
      <div class="lifeos-card flex flex-col items-center justify-center p-8 lg:col-span-7">
        <!-- Mode Badge -->
        <div class="mb-6 flex items-center gap-2">
          <span
            class="rounded-full px-3.5 py-1 text-xs font-semibold"
            :class="breakMode ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300' : 'bg-violet-100 text-violet-700 dark:bg-violet-950 dark:text-violet-300'"
          >
            {{ breakMode ? '休息倒计时（本地辅助）' : (active ? (active.status === 'RUNNING' ? '专注进行中' : '专注已暂停') : '准备开始专注') }}
          </span>
        </div>

        <!-- Circular SVG Timer -->
        <div class="relative flex h-64 w-64 items-center justify-center">
          <svg class="h-full w-full -rotate-90" viewBox="0 0 220 220">
            <circle cx="110" cy="110" r="98" fill="none" stroke="currentColor" stroke-width="10" class="text-slate-200 dark:text-slate-800" />
            <circle
              cx="110"
              cy="110"
              r="98"
              fill="none"
              :stroke="breakMode ? '#10B981' : '#6366F1'"
              stroke-width="10"
              stroke-linecap="round"
              :stroke-dasharray="circumference"
              :stroke-dashoffset="dashOffset"
              class="transition-all duration-300"
            />
          </svg>
          <div class="absolute text-center">
            <div class="tabular-nums text-5xl font-bold tracking-tight">{{ formattedClock }}</div>
            <div class="mt-2 max-w-[180px] truncate text-xs text-[var(--lifeos-text-muted)]">
              {{ breakMode ? '放松眼睛，准备下一轮' : (active?.taskTitle || selectedTaskName || '自由专注') }}
            </div>
          </div>
        </div>

        <!-- Controls before start -->
        <div v-if="!active && !breakMode" class="mt-8 w-full max-w-md space-y-4">
          <div class="grid grid-cols-2 gap-3">
            <div>
              <div class="mb-1 text-xs text-[var(--lifeos-text-muted)]">专注时长（分钟）</div>
              <el-input-number v-model="customMin" :min="1" :max="180" class="w-full" />
            </div>
            <div>
              <div class="mb-1 text-xs text-[var(--lifeos-text-muted)]">关联任务（可选）</div>
              <el-select v-model="selectedTaskId" clearable filterable placeholder="选择任务" class="w-full">
                <el-option v-for="t in openTasks" :key="t.id" :label="t.title" :value="t.id" />
              </el-select>
            </div>
          </div>
          <div class="flex justify-center gap-3 pt-2">
            <el-button type="primary" size="large" class="px-8" :loading="busy" @click="startFocus">
              <Play class="mr-1.5 h-4 w-4" />开始专注
            </el-button>
            <el-button size="large" plain @click="startBreak(shortBreakMin)">短休息 {{ shortBreakMin }}m</el-button>
            <el-button size="large" plain @click="startBreak(longBreakMin)">长休息 {{ longBreakMin }}m</el-button>
          </div>
        </div>

        <!-- Active Focus Controls -->
        <div v-else-if="active" class="mt-8 flex flex-wrap justify-center gap-3">
          <el-button v-if="active.status === 'RUNNING'" type="warning" size="large" :loading="busy" @click="pauseFocus">
            <Pause class="mr-1.5 h-4 w-4" />暂停
          </el-button>
          <el-button v-else type="primary" size="large" :loading="busy" @click="resumeFocus">
            <Play class="mr-1.5 h-4 w-4" />继续专注
          </el-button>
          <el-button type="success" size="large" plain :loading="busy" @click="completeFocus">
            <CheckCircle class="mr-1.5 h-4 w-4" />提前完成
          </el-button>
          <el-button type="danger" size="large" plain :loading="busy" @click="cancelFocus">
            <XCircle class="mr-1.5 h-4 w-4" />放弃
          </el-button>
        </div>

        <!-- Break Controls -->
        <div v-else class="mt-8 flex justify-center gap-3">
          <el-button type="primary" size="large" @click="stopBreak">结束休息，回到专注</el-button>
        </div>
      </div>

      <!-- Right: Focus History -->
      <div class="lifeos-card flex flex-col p-5 lg:col-span-5">
        <div class="mb-4 flex items-center justify-between">
          <h2 class="text-base font-semibold">专注历史记录</h2>
          <span class="tabular-nums text-xs text-[var(--lifeos-text-muted)]">共 {{ historyTotal }} 条</span>
        </div>
        <div v-if="history.length === 0" class="flex flex-1 items-center justify-center py-12 text-sm text-[var(--lifeos-text-muted)]">
          暂无专注记录，开启你的第一个番茄钟吧。
        </div>
        <div v-else class="flex-1 space-y-2.5 overflow-y-auto">
          <div
            v-for="item in history"
            :key="item.id"
            class="flex items-center justify-between rounded-xl border border-[var(--lifeos-border)] px-3.5 py-2.5"
          >
            <div class="min-w-0">
              <div class="truncate text-sm font-medium">{{ item.taskTitle || '自由专注' }}</div>
              <div class="tabular-nums mt-0.5 text-xs text-[var(--lifeos-text-muted)]">
                {{ dayjs(item.startedAt).format('MM-DD HH:mm') }} · 计划 {{ Math.round(item.plannedSec / 60) }} 分钟
              </div>
            </div>
            <div class="shrink-0 text-right">
              <el-tag :type="statusTag(item.status)" size="small" effect="plain">{{ statusLabel(item.status) }}</el-tag>
              <div class="tabular-nums mt-1 text-xs font-medium">
                {{ formatDuration(item.accumulatedSec) }}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CheckCircle, Pause, Play, XCircle } from 'lucide-vue-next'
import { focusApi, taskApi, userApi } from '@/api'
import type { FocusRecordView, TaskItem } from '@/types/api'

const active = ref<FocusRecordView | null>(null)
const history = ref<FocusRecordView[]>([])
const historyTotal = ref(0)
const openTasks = ref<TaskItem[]>([])

const customMin = ref(25)
const shortBreakMin = ref(5)
const longBreakMin = ref(15)
const selectedTaskId = ref<number | null>(null)
const busy = ref(false)

// 基于后端 serverTime 校准真实流逝秒数，避免浏览器计时漂移
const syncedAtMs = ref(Date.now())
const baseEffectiveSec = ref(0)
const nowTickMs = ref(Date.now())

// 本地休息倒计时（不入后端库）
const breakMode = ref(false)
const breakTotalSec = ref(300)
const breakEndMs = ref(0)

let timerHandle: number | null = null

const circumference = 2 * Math.PI * 98

const selectedTaskName = computed(() => openTasks.value.find((t) => t.id === selectedTaskId.value)?.title || '')

const displayRemainingSec = computed(() => {
  if (breakMode.value) {
    return Math.max(0, Math.ceil((breakEndMs.value - nowTickMs.value) / 1000))
  }
  if (!active.value) {
    return customMin.value * 60
  }
  if (active.value.status === 'PAUSED') {
    return Math.max(0, active.value.plannedSec - baseEffectiveSec.value)
  }
  const deltaSec = Math.max(0, Math.floor((nowTickMs.value - syncedAtMs.value) / 1000))
  const eff = Math.min(active.value.plannedSec, baseEffectiveSec.value + deltaSec)
  return Math.max(0, active.value.plannedSec - eff)
})

const dashOffset = computed(() => {
  const total = breakMode.value ? breakTotalSec.value : (active.value?.plannedSec || customMin.value * 60)
  if (total <= 0) return 0
  const ratio = displayRemainingSec.value / total
  return circumference * (1 - ratio)
})

const formattedClock = computed(() => {
  const s = displayRemainingSec.value
  const mm = String(Math.floor(s / 60)).padStart(2, '0')
  const ss = String(s % 60).padStart(2, '0')
  return `${mm}:${ss}`
})

function syncSession(session: FocusRecordView | null) {
  active.value = session
  syncedAtMs.value = Date.now()
  nowTickMs.value = Date.now()
  baseEffectiveSec.value = session ? session.effectiveSec : 0
}

async function loadInitial() {
  const [settings, tasksRes, activeResp, histRes] = await Promise.all([
    userApi.getSettings(),
    taskApi.list({ page: 1, size: 50 }),
    focusApi.getActive(),
    focusApi.history(1, 20)
  ])
  customMin.value = settings.focusDefaultMin || 25
  shortBreakMin.value = settings.shortBreakMin || 5
  longBreakMin.value = settings.longBreakMin || 15
  openTasks.value = tasksRes.records.filter((t) => t.status === 'TODO' || t.status === 'IN_PROGRESS')
  history.value = histRes.records
  historyTotal.value = histRes.total
  syncSession(activeResp.active)
  if (activeResp.autoCompleted) {
    ElMessage.success(`上次番茄钟已自动封顶完成（${Math.round(activeResp.autoCompleted.accumulatedSec / 60)} 分钟）`)
  }
}

async function refreshHistory() {
  const histRes = await focusApi.history(1, 20)
  history.value = histRes.records
  historyTotal.value = histRes.total
}

async function startFocus() {
  busy.value = true
  try {
    const view = await focusApi.start({
      taskId: selectedTaskId.value,
      plannedSec: customMin.value * 60
    })
    syncSession(view)
    ElMessage.success('专注计时已开始')
  } finally {
    busy.value = false
  }
}

async function pauseFocus() {
  if (!active.value) return
  busy.value = true
  try {
    const view = await focusApi.pause(active.value.id)
    syncSession(view)
    ElMessage.info('已暂停，暂停期间不计入有效专注')
  } finally {
    busy.value = false
  }
}

async function resumeFocus() {
  if (!active.value) return
  busy.value = true
  try {
    const view = await focusApi.resume(active.value.id)
    syncSession(view)
    ElMessage.success('继续专注')
  } finally {
    busy.value = false
  }
}

async function completeFocus() {
  if (!active.value) return
  busy.value = true
  try {
    const done = await focusApi.complete(active.value.id)
    syncSession(null)
    ElMessage.success(`专注完成！有效记录 ${formatDuration(done.accumulatedSec)}`)
    await refreshHistory()
  } finally {
    busy.value = false
  }
}

async function cancelFocus() {
  if (!active.value) return
  await ElMessageBox.confirm('放弃后本次专注将不计入有效统计，确定放弃吗？', '放弃专注', { type: 'warning' })
  busy.value = true
  try {
    await focusApi.cancel(active.value.id)
    syncSession(null)
    ElMessage.info('已放弃本次专注')
    await refreshHistory()
  } finally {
    busy.value = false
  }
}

function startBreak(min: number) {
  breakMode.value = true
  breakTotalSec.value = min * 60
  breakEndMs.value = Date.now() + min * 60 * 1000
  nowTickMs.value = Date.now()
}

function stopBreak() {
  breakMode.value = false
}

function formatDuration(sec: number) {
  if (sec < 60) return `${sec} 秒`
  const m = Math.floor(sec / 60)
  const s = sec % 60
  return s === 0 ? `${m} 分钟` : `${m} 分 ${s} 秒`
}

function statusLabel(s: string) {
  const map: Record<string, string> = { COMPLETED: '已完成', CANCELLED: '已放弃', RUNNING: '进行中', PAUSED: '已暂停' }
  return map[s] || s
}

function statusTag(s: string): 'success' | 'info' | 'warning' | 'danger' {
  if (s === 'COMPLETED') return 'success'
  if (s === 'CANCELLED') return 'danger'
  if (s === 'PAUSED') return 'warning'
  return 'info'
}

onMounted(async () => {
  await loadInitial()
  timerHandle = window.setInterval(async () => {
    nowTickMs.value = Date.now()
    if (breakMode.value && displayRemainingSec.value === 0) {
      breakMode.value = false
      ElMessage.success('休息结束，可以开启下一轮专注啦！')
    }
    if (active.value && active.value.status === 'RUNNING' && displayRemainingSec.value === 0 && !busy.value) {
      busy.value = true
      try {
        const resp = await focusApi.getActive()
        syncSession(resp.active)
        if (resp.autoCompleted) {
          ElMessage.success('恭喜完成本轮番茄专注！')
          await refreshHistory()
        }
      } finally {
        busy.value = false
      }
    }
  }, 1000)
})

onUnmounted(() => {
  if (timerHandle !== null) clearInterval(timerHandle)
})
</script>
