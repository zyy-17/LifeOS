<template>
  <div v-loading="loading" class="space-y-6">
    <div class="flex items-center justify-between">
      <el-button text @click="router.push('/goals')">
        <ArrowLeft class="mr-1.5 h-4 w-4" />返回目标列表
      </el-button>
      <div v-if="goal" class="flex items-center gap-2">
        <el-button plain @click="openEditGoal">编辑目标</el-button>
        <el-button type="primary" @click="openAddMilestone">
          <Plus class="mr-1.5 h-4 w-4" />添加阶段目标
        </el-button>
        <el-button type="danger" plain @click="handleDeleteGoal">删除目标</el-button>
      </div>
    </div>

    <div v-if="goal" class="lifeos-card p-6">
      <div class="flex flex-wrap items-start justify-between gap-4">
        <div>
          <div class="flex items-center gap-2.5">
            <h1 class="text-2xl font-bold">{{ goal.title }}</h1>
            <el-tag size="small">{{ goalStatusLabel(goal.status) }}</el-tag>
          </div>
          <p v-if="goal.description" class="mt-2 text-sm text-[var(--lifeos-text-muted)]">{{ goal.description }}</p>
          <div class="mt-3 flex flex-wrap gap-4 text-xs text-[var(--lifeos-text-muted)]">
            <span v-if="goal.category">分类：{{ goal.category }}</span>
            <span v-if="goal.startDate" class="tabular-nums">开始：{{ goal.startDate }}</span>
            <span v-if="goal.targetDate" class="tabular-nums">预计完成：{{ goal.targetDate }}</span>
          </div>
        </div>
        <div class="w-72">
          <div v-if="goal.progressPercent === null" class="rounded-xl bg-amber-50 p-3 text-xs text-amber-700 dark:bg-amber-950/50 dark:text-amber-300">
            尚未建立执行计划（为阶段添加并完成任务后自动计算进度）
          </div>
          <template v-else>
            <div class="mb-1.5 flex items-baseline justify-between">
              <span class="text-xs text-[var(--lifeos-text-muted)]">总进度（{{ goal.completedTasks }}/{{ goal.totalValidTasks }} 有效任务）</span>
              <span class="tabular-nums text-2xl font-bold text-blue-600">{{ goal.progressPercent }}%</span>
            </div>
            <el-progress :percentage="goal.progressPercent" :stroke-width="10" :show-text="false" />
          </template>
          <div v-if="goal.hasEmptyMilestone" class="mt-2 text-xs text-amber-600 dark:text-amber-400">
            提示：当前仍有 {{ goal.emptyMilestoneCount }} 个阶段未拆解任务
          </div>
        </div>
      </div>
    </div>

    <!-- Milestones List -->
    <div v-if="goal" class="space-y-4">
      <div v-if="goal.milestones.length === 0" class="lifeos-card py-12 text-center text-sm text-[var(--lifeos-text-muted)]">
        还没有阶段目标，点击右上角「添加阶段目标」拆解执行步骤吧。
      </div>
      <div v-for="(ms, idx) in goal.milestones" :key="ms.id" class="lifeos-card p-5">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div>
            <div class="flex items-center gap-2">
              <span class="tabular-nums flex h-6 w-6 items-center justify-center rounded-full bg-blue-100 text-xs font-bold text-blue-700 dark:bg-blue-950 dark:text-blue-300">
                {{ idx + 1 }}
              </span>
              <h3 class="text-base font-semibold">{{ ms.title }}</h3>
              <span v-if="ms.dueDate" class="tabular-nums text-xs text-[var(--lifeos-text-muted)]">截止 {{ ms.dueDate }}</span>
            </div>
            <p v-if="ms.description" class="mt-1 text-xs text-[var(--lifeos-text-muted)]">{{ ms.description }}</p>
          </div>

          <div class="flex items-center gap-2">
            <span v-if="ms.progressPercent === null" class="text-xs text-amber-600">未拆解任务</span>
            <span v-else class="tabular-nums text-sm font-semibold text-blue-600">
              {{ ms.progressPercent }}% ({{ ms.completedTasks }}/{{ ms.totalValidTasks }})
            </span>
            <el-button size="small" type="primary" plain @click="openAddTaskForMilestone(ms.id)">+ 关联任务</el-button>
            <el-button size="small" type="danger" text @click="handleDeleteMilestone(ms.id, ms.title)">删除阶段</el-button>
          </div>
        </div>

        <el-progress v-if="ms.progressPercent !== null" :percentage="ms.progressPercent" :stroke-width="5" :show-text="false" class="mt-3" />

        <div v-if="ms.tasks.length > 0" class="mt-4 space-y-2">
          <div
            v-for="t in ms.tasks"
            :key="t.id"
            class="flex items-center justify-between rounded-xl border border-[var(--lifeos-border)] px-3.5 py-2 text-sm"
          >
            <div class="flex items-center gap-2.5">
              <el-checkbox
                :model-value="t.status === 'DONE'"
                :disabled="t.status === 'CANCELLED'"
                @change="(val: any) => toggleTaskStatus(t.id, Boolean(val))"
              />
              <span :class="t.status === 'DONE' || t.status === 'CANCELLED' ? 'line-through text-[var(--lifeos-text-muted)]' : ''">
                {{ t.title }}
              </span>
              <el-tag v-if="t.status === 'CANCELLED'" size="small" type="info" effect="plain">已取消(不计分母)</el-tag>
            </div>
            <div class="flex items-center gap-2">
              <span v-if="t.dueDate" class="tabular-nums text-xs text-[var(--lifeos-text-muted)]">{{ t.dueDate }}</span>
              <el-button v-if="t.status !== 'CANCELLED'" size="small" text @click="cancelTask(t.id)">取消</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Add Milestone Dialog -->
    <el-dialog v-model="msDialog" title="添加阶段目标" width="460px" destroy-on-close>
      <el-form :model="msForm" label-position="top">
        <el-form-item label="阶段名称" required>
          <el-input v-model="msForm.title" placeholder="例如：完成数学基础阶段" />
        </el-form-item>
        <el-form-item label="阶段描述">
          <el-input v-model="msForm.description" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="预计截止日期">
          <el-date-picker v-model="msForm.dueDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="msDialog = false">取消</el-button>
        <el-button type="primary" @click="submitMilestone">保存阶段</el-button>
      </template>
    </el-dialog>

    <!-- Add Task to Milestone Dialog -->
    <el-dialog v-model="taskDialog" title="为阶段新增关联任务" width="440px" destroy-on-close>
      <el-form :model="taskForm" label-position="top">
        <el-form-item label="任务名称" required>
          <el-input v-model="taskForm.title" placeholder="例如：完成高数前两章习题" @keyup.enter="submitTask" />
        </el-form-item>
        <div class="grid grid-cols-2 gap-3">
          <el-form-item label="优先级">
            <el-select v-model="taskForm.priority" class="w-full">
              <el-option label="高优先级" value="HIGH" />
              <el-option label="中优先级" value="MEDIUM" />
              <el-option label="低优先级" value="LOW" />
            </el-select>
          </el-form-item>
          <el-form-item label="计划日期">
            <el-date-picker v-model="taskForm.dueDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="taskDialog = false">取消</el-button>
        <el-button type="primary" @click="submitTask">添加任务</el-button>
      </template>
    </el-dialog>

    <!-- Edit Goal Dialog -->
    <el-dialog v-model="editGoalDialog" title="编辑长期目标" width="480px" destroy-on-close>
      <el-form :model="editForm" label-position="top">
        <el-form-item label="目标名称" required>
          <el-input v-model="editForm.title" />
        </el-form-item>
        <el-form-item label="目标状态">
          <el-select v-model="editForm.status" class="w-full">
            <el-option label="未开始" value="NOT_STARTED" />
            <el-option label="进行中" value="IN_PROGRESS" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="已暂停" value="PAUSED" />
            <el-option label="已放弃" value="ABANDONED" />
          </el-select>
        </el-form-item>
        <el-form-item label="预计完成日期">
          <el-date-picker v-model="editForm.targetDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="editForm.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editGoalDialog = false">取消</el-button>
        <el-button type="primary" @click="submitEditGoal">保存修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Plus } from 'lucide-vue-next'
import { goalApi, taskApi } from '@/api'
import type { GoalView } from '@/types/api'

const route = useRoute()
const router = useRouter()
const goalId = Number(route.params.id)

const loading = ref(false)
const goal = ref<GoalView | null>(null)

const msDialog = ref(false)
const msForm = reactive({ title: '', description: '', dueDate: dayjs().add(30, 'day').format('YYYY-MM-DD') })

const taskDialog = ref(false)
const targetMilestoneId = ref<number | null>(null)
const taskForm = reactive({ title: '', priority: 'MEDIUM', dueDate: dayjs().format('YYYY-MM-DD') })

const editGoalDialog = ref(false)
const editForm = reactive({ title: '', description: '', category: '', priority: 'MEDIUM', status: 'IN_PROGRESS', startDate: '' as string | null, targetDate: '' as string | null })

async function loadDetail() {
  loading.value = true
  try {
    goal.value = await goalApi.get(goalId)
  } finally {
    loading.value = false
  }
}

function openAddMilestone() {
  msForm.title = ''
  msForm.description = ''
  msDialog.value = true
}

async function submitMilestone() {
  if (!msForm.title.trim()) return
  await goalApi.createMilestone(goalId, { ...msForm, title: msForm.title.trim() })
  msDialog.value = false
  ElMessage.success('阶段目标已添加')
  await loadDetail()
}

function openAddTaskForMilestone(msId: number) {
  targetMilestoneId.value = msId
  taskForm.title = ''
  taskDialog.value = true
}

async function submitTask() {
  if (!taskForm.title.trim() || !targetMilestoneId.value) return
  await taskApi.create({
    title: taskForm.title.trim(),
    priority: taskForm.priority,
    dueDate: taskForm.dueDate,
    milestoneId: targetMilestoneId.value
  })
  taskDialog.value = false
  ElMessage.success('任务已关联至该阶段')
  await loadDetail()
}

async function toggleTaskStatus(taskId: number, done: boolean) {
  await taskApi.updateStatus(taskId, done ? 'DONE' : 'TODO')
  await loadDetail()
}

async function cancelTask(taskId: number) {
  await taskApi.updateStatus(taskId, 'CANCELLED')
  await loadDetail()
}

async function handleDeleteMilestone(msId: number, title: string) {
  await ElMessageBox.confirm(`删除阶段「${title}」不会删除其关联任务（任务将自动解除绑定），确定继续吗？`, '删除阶段', { type: 'warning' })
  await goalApi.removeMilestone(msId)
  ElMessage.success('阶段已删除，原关联任务已保留')
  await loadDetail()
}

function openEditGoal() {
  if (!goal.value) return
  editForm.title = goal.value.title
  editForm.description = goal.value.description || ''
  editForm.category = goal.value.category || ''
  editForm.priority = goal.value.priority
  editForm.status = goal.value.status
  editForm.startDate = goal.value.startDate
  editForm.targetDate = goal.value.targetDate
  editGoalDialog.value = true
}

async function submitEditGoal() {
  if (!editForm.title.trim()) return
  await goalApi.update(goalId, { ...editForm, title: editForm.title.trim() })
  editGoalDialog.value = false
  ElMessage.success('目标已更新')
  await loadDetail()
}

async function handleDeleteGoal() {
  await ElMessageBox.confirm('删除目标不会删除任何关联任务（任务仅解除绑定），确定删除吗？', '删除目标', { type: 'warning' })
  await goalApi.remove(goalId)
  ElMessage.success('目标已删除')
  router.push('/goals')
}

function goalStatusLabel(s: string) {
  const m: Record<string, string> = { NOT_STARTED: '未开始', IN_PROGRESS: '进行中', COMPLETED: '已完成', PAUSED: '已暂停', ABANDONED: '已放弃' }
  return m[s] || s
}

onMounted(loadDetail)
</script>
