<template>
  <div class="space-y-5">
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-2xl font-bold tracking-tight">月历视图</h1>
        <p class="mt-0.5 text-sm text-[var(--lifeos-text-muted)]">点击任意日期查看当天安排并快速创建任务</p>
      </div>
      <div class="flex items-center gap-2">
        <el-button @click="shiftMonth(-1)">上一月</el-button>
        <div class="tabular-nums min-w-[120px] text-center text-base font-semibold">{{ currentMonth.format('YYYY 年 MM 月') }}</div>
        <el-button @click="shiftMonth(1)">下一月</el-button>
        <el-button plain @click="goToday">回到今天</el-button>
      </div>
    </div>

    <div class="grid grid-cols-1 gap-6 lg:grid-cols-12">
      <!-- Left Month Grid -->
      <div v-loading="loading" class="lifeos-card p-4 lg:col-span-8">
        <div class="mb-2 grid grid-cols-7 text-center text-xs font-semibold text-[var(--lifeos-text-muted)]">
          <div v-for="w in ['一', '二', '三', '四', '五', '六', '日']" :key="w" class="py-2">周{{ w }}</div>
        </div>
        <div class="grid grid-cols-7 gap-1.5">
          <button
            v-for="cell in cells"
            :key="cell.date"
            class="flex min-h-[96px] flex-col rounded-xl border p-2 text-left transition"
            :class="[
              cell.inMonth ? 'bg-[var(--lifeos-surface)]' : 'bg-[var(--lifeos-surface-subtle)] opacity-50',
              selectedDate === cell.date ? 'border-blue-500 ring-2 ring-blue-500/20' : 'border-[var(--lifeos-border)] hover:border-blue-300'
            ]"
            @click="selectedDate = cell.date"
          >
            <div class="flex items-center justify-between">
              <span
                class="tabular-nums flex h-6 w-6 items-center justify-center rounded-full text-xs font-semibold"
                :class="cell.date === todayStr ? 'bg-blue-600 text-white' : ''"
              >
                {{ cell.day }}
              </span>
              <span v-if="dayMap[cell.date]" class="tabular-nums text-[11px] text-[var(--lifeos-text-muted)]">
                {{ dayMap[cell.date].completed }}/{{ dayMap[cell.date].total }}
              </span>
            </div>
            <div class="mt-1.5 space-y-1">
              <div
                v-for="t in (dayMap[cell.date]?.tasks || []).slice(0, 2)"
                :key="t.id"
                class="truncate rounded px-1.5 py-0.5 text-[11px]"
                :class="t.status === 'DONE' ? 'bg-emerald-50 text-emerald-700 line-through dark:bg-emerald-950/60 dark:text-emerald-300' : 'bg-blue-50 text-blue-700 dark:bg-blue-950/60 dark:text-blue-300'"
              >
                {{ t.title }}
              </div>
              <div v-if="(dayMap[cell.date]?.tasks.length || 0) > 2" class="text-[10px] text-[var(--lifeos-text-muted)]">
                +{{ dayMap[cell.date].tasks.length - 2 }} 项更多
              </div>
            </div>
          </button>
        </div>
      </div>

      <!-- Right Selected Day Panel -->
      <div class="lifeos-card flex flex-col p-5 lg:col-span-4">
        <div class="mb-4 flex items-center justify-between">
          <div>
            <h2 class="tabular-nums text-base font-semibold">{{ selectedDate }}</h2>
            <p class="text-xs text-[var(--lifeos-text-muted)]">
              当日共 {{ selectedTasks.length }} 项任务
            </p>
          </div>
          <el-button size="small" type="primary" @click="quickAddOpen = true">在这天新建</el-button>
        </div>

        <div v-if="selectedTasks.length === 0" class="flex flex-1 items-center justify-center py-12 text-sm text-[var(--lifeos-text-muted)]">
          该日期暂无任务安排
        </div>
        <div v-else class="space-y-2.5">
          <div
            v-for="t in selectedTasks"
            :key="t.id"
            class="flex items-center justify-between gap-2 rounded-xl border border-[var(--lifeos-border)] px-3 py-2.5"
          >
            <div class="flex min-w-0 items-center gap-2.5">
              <el-checkbox :model-value="t.status === 'DONE'" @change="(val: any) => toggleTask(t, Boolean(val))" />
              <div class="min-w-0">
                <div class="truncate text-sm font-medium" :class="t.status === 'DONE' ? 'line-through text-[var(--lifeos-text-muted)]' : ''">
                  {{ t.title }}
                </div>
                <div v-if="t.checklistTotal > 0" class="text-xs text-emerald-600">
                  必带清单 {{ t.checklistChecked }}/{{ t.checklistTotal }}
                </div>
              </div>
            </div>
            <el-tag size="small" :type="t.priority === 'HIGH' ? 'danger' : t.priority === 'LOW' ? 'info' : 'warning'" effect="plain">
              {{ t.priority === 'HIGH' ? '高' : t.priority === 'LOW' ? '低' : '中' }}
            </el-tag>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="quickAddOpen" :title="`在 ${selectedDate} 创建任务`" width="420px" destroy-on-close>
      <el-form :model="newTask" label-position="top">
        <el-form-item label="任务名称" required>
          <el-input v-model="newTask.title" placeholder="输入任务名称" @keyup.enter="createForDay" />
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="newTask.priority" class="w-full">
            <el-option label="高优先级" value="HIGH" />
            <el-option label="中优先级" value="MEDIUM" />
            <el-option label="低优先级" value="LOW" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="quickAddOpen = false">取消</el-button>
        <el-button type="primary" @click="createForDay">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import { taskApi } from '@/api'
import type { CalendarDaySummary, TaskItem } from '@/types/api'

const todayStr = dayjs().format('YYYY-MM-DD')
const currentMonth = ref(dayjs().startOf('month'))
const selectedDate = ref(todayStr)
const loading = ref(false)
const dayMap = ref<Record<string, CalendarDaySummary>>({})

const quickAddOpen = ref(false)
const newTask = reactive({ title: '', priority: 'MEDIUM' })

const cells = computed(() => {
  const first = currentMonth.value.startOf('month')
  const startDow = (first.day() + 6) % 7 // Monday = 0
  const gridStart = first.subtract(startDow, 'day')
  const res = []
  for (let i = 0; i < 42; i++) {
    const d = gridStart.add(i, 'day')
    res.push({
      date: d.format('YYYY-MM-DD'),
      day: d.date(),
      inMonth: d.month() === currentMonth.value.month()
    })
  }
  return res
})

const selectedTasks = computed(() => dayMap.value[selectedDate.value]?.tasks || [])

async function loadCalendar() {
  loading.value = true
  try {
    const list = await taskApi.calendar(currentMonth.value.format('YYYY-MM'))
    const map: Record<string, CalendarDaySummary> = {}
    for (const d of list) {
      map[d.date] = d
    }
    dayMap.value = map
  } finally {
    loading.value = false
  }
}

function shiftMonth(delta: number) {
  currentMonth.value = currentMonth.value.add(delta, 'month')
  loadCalendar()
}

function goToday() {
  currentMonth.value = dayjs().startOf('month')
  selectedDate.value = todayStr
  loadCalendar()
}

async function toggleTask(t: TaskItem, done: boolean) {
  await taskApi.updateStatus(t.id, done ? 'DONE' : 'TODO')
  await loadCalendar()
}

async function createForDay() {
  if (!newTask.title.trim()) return
  await taskApi.create({
    title: newTask.title.trim(),
    priority: newTask.priority,
    dueDate: selectedDate.value
  })
  newTask.title = ''
  quickAddOpen.value = false
  ElMessage.success('已添加到日历')
  await loadCalendar()
}

onMounted(loadCalendar)
</script>
