<template>
  <div class="space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-bold tracking-tight">习惯养成</h1>
        <p class="mt-0.5 text-sm text-[var(--lifeos-text-muted)]">每日单次防重打卡，支持自定义周几频率（非打卡日自动跳过不断签）</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <Plus class="mr-1.5 h-4 w-4" />新建习惯
      </el-button>
    </div>

    <div v-loading="loading">
      <div v-if="habits.length === 0" class="lifeos-card py-16 text-center text-sm text-[var(--lifeos-text-muted)]">
        还没有创建习惯，点击「新建习惯」建立早起、阅读、运动等日常好习惯吧。
      </div>
      <div v-else class="grid grid-cols-1 gap-4 md:grid-cols-2">
        <div v-for="h in habits" :key="h.id" class="lifeos-card p-5">
          <div class="flex items-start justify-between gap-3">
            <div class="flex items-center gap-3">
              <div class="flex h-10 w-10 items-center justify-center rounded-xl text-white" :style="{ backgroundColor: h.color }">
                <Flame class="h-5 w-5" />
              </div>
              <div>
                <div class="flex items-center gap-2">
                  <h3 class="text-base font-semibold">{{ h.name }}</h3>
                  <el-tag v-if="h.status === 'PAUSED'" size="small" type="warning" effect="plain">已暂停</el-tag>
                </div>
                <div class="mt-0.5 text-xs text-[var(--lifeos-text-muted)]">
                  {{ freqLabel(h) }} · 起始 {{ h.startDate }}
                </div>
              </div>
            </div>
            <el-button
              v-if="h.status === 'ACTIVE'"
              :type="h.checkedToday ? 'success' : 'primary'"
              :plain="!h.checkedToday"
              @click="toggleCheckIn(h)"
            >
              {{ h.checkedToday ? '已打卡（点击取消）' : '今日打卡' }}
            </el-button>
          </div>

          <p v-if="h.description" class="mt-2.5 text-xs text-[var(--lifeos-text-muted)]">{{ h.description }}</p>

          <!-- Stats Row -->
          <div class="mt-4 grid grid-cols-4 gap-2 rounded-xl bg-[var(--lifeos-surface-subtle)] p-3 text-center">
            <div>
              <div class="tabular-nums text-lg font-bold text-emerald-600 dark:text-emerald-400">{{ h.currentStreak }}</div>
              <div class="text-[11px] text-[var(--lifeos-text-muted)]">当前连续(天)</div>
            </div>
            <div>
              <div class="tabular-nums text-lg font-bold">{{ h.totalCheckins }}</div>
              <div class="text-[11px] text-[var(--lifeos-text-muted)]">累计打卡</div>
            </div>
            <div>
              <div class="tabular-nums text-lg font-bold">{{ h.weekCheckins }}</div>
              <div class="text-[11px] text-[var(--lifeos-text-muted)]">本周完成</div>
            </div>
            <div>
              <div class="tabular-nums text-lg font-bold text-blue-600 dark:text-blue-400">{{ h.monthCompletionRate }}%</div>
              <div class="text-[11px] text-[var(--lifeos-text-muted)]">本月完成率</div>
            </div>
          </div>

          <!-- Last 14 Days Visual Strip -->
          <div class="mt-3.5 flex items-center justify-between">
            <div class="flex items-center gap-1">
              <span
                v-for="d in last14Days"
                :key="d"
                :title="d"
                class="h-4 w-4 rounded"
                :style="{ backgroundColor: h.recentDates.includes(d) ? h.color : 'var(--lifeos-border)' }"
              />
            </div>
            <div class="flex items-center gap-1">
              <el-button size="small" text @click="togglePause(h)">
                {{ h.status === 'ACTIVE' ? '暂停' : '恢复' }}
              </el-button>
              <el-button size="small" text @click="openEdit(h)">编辑</el-button>
              <el-button size="small" type="danger" text @click="removeHabit(h)">删除</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="dialogOpen" :title="editingId ? '编辑习惯' : '新建习惯'" width="480px" destroy-on-close>
      <el-form :model="form" label-position="top">
        <el-form-item label="习惯名称" required>
          <el-input v-model="form.name" placeholder="例如：每日阅读 30 分钟" />
        </el-form-item>
        <el-form-item label="描述（可选）">
          <el-input v-model="form.description" placeholder="写下习惯动机或执行提示" />
        </el-form-item>
        <div class="grid grid-cols-2 gap-3">
          <el-form-item label="打卡频率">
            <el-select v-model="form.freqType" class="w-full">
              <el-option label="每天" value="DAILY" />
              <el-option label="仅工作日（周一至周五）" value="WEEKDAYS" />
              <el-option label="自定义周几" value="CUSTOM" />
            </el-select>
          </el-form-item>
          <el-form-item label="主题色">
            <el-color-picker v-model="form.color" />
          </el-form-item>
        </div>
        <el-form-item v-if="form.freqType === 'CUSTOM'" label="选择每周打卡日">
          <el-checkbox-group v-model="customDaysArr">
            <el-checkbox value="1">周一</el-checkbox>
            <el-checkbox value="2">周二</el-checkbox>
            <el-checkbox value="3">周三</el-checkbox>
            <el-checkbox value="4">周四</el-checkbox>
            <el-checkbox value="5">周五</el-checkbox>
            <el-checkbox value="6">周六</el-checkbox>
            <el-checkbox value="7">周日</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="开始日期">
          <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveHabit">保存习惯</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Flame, Plus } from 'lucide-vue-next'
import { habitApi } from '@/api'
import type { HabitView } from '@/types/api'

const loading = ref(false)
const habits = ref<HabitView[]>([])
const dialogOpen = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const customDaysArr = ref<string[]>(['1', '3', '5'])

const form = reactive({
  name: '',
  description: '',
  category: '成长',
  color: '#10B981',
  freqType: 'DAILY',
  startDate: dayjs().format('YYYY-MM-DD')
})

const last14Days = computed(() => {
  const arr: string[] = []
  for (let i = 13; i >= 0; i--) {
    arr.push(dayjs().subtract(i, 'day').format('YYYY-MM-DD'))
  }
  return arr
})

async function loadHabits() {
  loading.value = true
  try {
    habits.value = await habitApi.list()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  form.name = ''
  form.description = ''
  form.color = '#10B981'
  form.freqType = 'DAILY'
  form.startDate = dayjs().format('YYYY-MM-DD')
  customDaysArr.value = ['1', '3', '5']
  dialogOpen.value = true
}

function openEdit(h: HabitView) {
  editingId.value = h.id
  form.name = h.name
  form.description = h.description || ''
  form.color = h.color
  form.freqType = h.freqType
  form.startDate = h.startDate
  customDaysArr.value = h.freqDays ? h.freqDays.split(',') : ['1', '3', '5']
  dialogOpen.value = true
}

async function saveHabit() {
  if (!form.name.trim()) {
    ElMessage.warning('请输入习惯名称')
    return
  }
  if (form.freqType === 'CUSTOM' && customDaysArr.value.length === 0) {
    ElMessage.warning('请至少选择一个打卡日')
    return
  }
  saving.value = true
  try {
    const payload = {
      ...form,
      name: form.name.trim(),
      freqDays: form.freqType === 'CUSTOM' ? customDaysArr.value.join(',') : null
    }
    if (editingId.value) {
      await habitApi.update(editingId.value, payload)
      ElMessage.success('习惯已更新')
    } else {
      await habitApi.create(payload)
      ElMessage.success('习惯已创建')
    }
    dialogOpen.value = false
    await loadHabits()
  } finally {
    saving.value = false
  }
}

async function toggleCheckIn(h: HabitView) {
  if (h.checkedToday) {
    await habitApi.undoCheckIn(h.id)
    ElMessage.info('已取消当日打卡')
  } else {
    await habitApi.checkIn(h.id)
    ElMessage.success('打卡成功！')
  }
  await loadHabits()
}

async function togglePause(h: HabitView) {
  const next = h.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE'
  await habitApi.updateStatus(h.id, next)
  ElMessage.success(next === 'PAUSED' ? '习惯已暂停' : '习惯已恢复')
  await loadHabits()
}

async function removeHabit(h: HabitView) {
  await ElMessageBox.confirm(`删除习惯「${h.name}」采用逻辑删除，历史打卡统计仍将保留，确定继续吗？`, '删除习惯', { type: 'warning' })
  await habitApi.remove(h.id)
  ElMessage.success('习惯已删除')
  await loadHabits()
}

function freqLabel(h: HabitView) {
  if (h.freqType === 'WEEKDAYS') return '仅工作日'
  if (h.freqType === 'CUSTOM') {
    const names = ['', '一', '二', '三', '四', '五', '六', '日']
    return '每周' + (h.freqDays || '').split(',').map((d) => names[Number(d)] || '').join('、')
  }
  return '每天'
}

onMounted(loadHabits)
</script>
