<template>
  <div class="space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-bold tracking-tight">目标管理</h1>
        <p class="mt-0.5 text-sm text-[var(--lifeos-text-muted)]">将长期目标拆分为阶段计划与可执行任务，进度自动实时计算</p>
      </div>
      <div class="flex items-center gap-2.5">
        <el-select v-model="statusFilter" clearable placeholder="全部状态" class="w-32" @change="loadGoals">
          <el-option label="进行中" value="IN_PROGRESS" />
          <el-option label="未开始" value="NOT_STARTED" />
          <el-option label="已完成" value="COMPLETED" />
          <el-option label="已暂停" value="PAUSED" />
          <el-option label="已放弃" value="ABANDONED" />
        </el-select>
        <el-button type="primary" @click="openCreate">
          <Plus class="mr-1.5 h-4 w-4" />新建目标
        </el-button>
      </div>
    </div>

    <div v-loading="loading">
      <div v-if="goals.length === 0" class="lifeos-card py-16 text-center text-sm text-[var(--lifeos-text-muted)]">
        暂无长期目标，点击右上角「新建目标」规划你的方向吧（例如：完成 2028 年计算机考研）。
      </div>
      <div v-else class="grid grid-cols-1 gap-4 md:grid-cols-2">
        <div
          v-for="g in goals"
          :key="g.id"
          class="lifeos-card flex cursor-pointer flex-col justify-between p-5"
          @click="router.push(`/goals/${g.id}`)"
        >
          <div>
            <div class="flex items-start justify-between gap-2">
              <div>
                <h3 class="text-base font-semibold">{{ g.title }}</h3>
                <div class="mt-1 flex flex-wrap items-center gap-2 text-xs text-[var(--lifeos-text-muted)]">
                  <span v-if="g.category" class="rounded bg-[var(--lifeos-surface-subtle)] px-2 py-0.5">{{ g.category }}</span>
                  <span v-if="g.targetDate" class="tabular-nums">预计完成 {{ g.targetDate }}</span>
                  <span>{{ g.milestoneCount }} 个阶段</span>
                </div>
              </div>
              <el-tag :type="goalStatusTag(g.status)" size="small" effect="plain">{{ goalStatusLabel(g.status) }}</el-tag>
            </div>
            <p v-if="g.description" class="mt-2.5 line-clamp-2 text-xs text-[var(--lifeos-text-muted)]">{{ g.description }}</p>
          </div>

          <div class="mt-4 pt-3 border-t border-[var(--lifeos-border)]">
            <div v-if="g.progressPercent === null" class="text-xs text-amber-600 dark:text-amber-400">
              尚未建立执行计划（点击进入添加阶段与任务）
            </div>
            <template v-else>
              <div class="mb-1.5 flex items-center justify-between text-xs text-[var(--lifeos-text-muted)]">
                <span>已完成 {{ g.completedTasks }} / {{ g.totalValidTasks }} 项有效任务</span>
                <span class="tabular-nums font-semibold text-blue-600">{{ g.progressPercent }}%</span>
              </div>
              <el-progress :percentage="g.progressPercent" :stroke-width="7" :show-text="false" />
            </template>
            <div v-if="g.hasEmptyMilestone" class="mt-2 text-xs text-amber-600 dark:text-amber-400">
              注意：尚有 {{ g.emptyMilestoneCount }} 个阶段未拆解任务
            </div>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="dialogOpen" title="新建长期目标" width="500px" destroy-on-close>
      <el-form :model="form" label-position="top">
        <el-form-item label="目标名称" required>
          <el-input v-model="form.title" placeholder="例如：完成 2028 年计算机考研" />
        </el-form-item>
        <el-form-item label="目标描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="写下你想达成的清晰标准" />
        </el-form-item>
        <div class="grid grid-cols-2 gap-3">
          <el-form-item label="目标分类">
            <el-input v-model="form.category" placeholder="如：学业 / 职业 / 健康" />
          </el-form-item>
          <el-form-item label="优先级">
            <el-select v-model="form.priority" class="w-full">
              <el-option label="高优先级" value="HIGH" />
              <el-option label="中优先级" value="MEDIUM" />
              <el-option label="低优先级" value="LOW" />
            </el-select>
          </el-form-item>
        </div>
        <div class="grid grid-cols-2 gap-3">
          <el-form-item label="开始日期">
            <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
          </el-form-item>
          <el-form-item label="预计完成日期">
            <el-date-picker v-model="form.targetDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitGoal">创建目标</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import { Plus } from 'lucide-vue-next'
import { goalApi } from '@/api'
import type { GoalView } from '@/types/api'

const router = useRouter()
const loading = ref(false)
const goals = ref<GoalView[]>([])
const statusFilter = ref('')

const dialogOpen = ref(false)
const saving = ref(false)
const form = reactive({
  title: '',
  description: '',
  category: '学习',
  priority: 'HIGH',
  status: 'IN_PROGRESS',
  startDate: dayjs().format('YYYY-MM-DD'),
  targetDate: dayjs().add(90, 'day').format('YYYY-MM-DD')
})

async function loadGoals() {
  loading.value = true
  try {
    goals.value = await goalApi.list(statusFilter.value || undefined)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.title = ''
  form.description = ''
  dialogOpen.value = true
}

async function submitGoal() {
  if (!form.title.trim()) {
    ElMessage.warning('请输入目标名称')
    return
  }
  saving.value = true
  try {
    const created = await goalApi.create({ ...form, title: form.title.trim() })
    dialogOpen.value = false
    ElMessage.success('长期目标已创建')
    router.push(`/goals/${created.id}`)
  } finally {
    saving.value = false
  }
}

function goalStatusLabel(s: string) {
  const m: Record<string, string> = { NOT_STARTED: '未开始', IN_PROGRESS: '进行中', COMPLETED: '已完成', PAUSED: '已暂停', ABANDONED: '已放弃' }
  return m[s] || s
}

function goalStatusTag(s: string): 'primary' | 'success' | 'warning' | 'info' | 'danger' {
  if (s === 'COMPLETED') return 'success'
  if (s === 'IN_PROGRESS') return 'primary'
  if (s === 'PAUSED') return 'warning'
  if (s === 'ABANDONED') return 'danger'
  return 'info'
}

onMounted(loadGoals)
</script>
