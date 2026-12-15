<template>
  <div class="space-y-5">
    <!-- Header -->
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-bold tracking-tight">任务规划</h1>
        <p class="mt-0.5 text-sm text-[var(--lifeos-text-muted)]">管理日常待办、关联目标阶段，并为重要日程挂载行前/备考必带清单</p>
      </div>
      <div class="flex items-center gap-2.5">
        <el-button @click="catDialog = true">
          <Tag class="mr-1.5 h-4 w-4" />管理分类
        </el-button>
        <el-button type="primary" @click="openCreateDialog">
          <Plus class="mr-1.5 h-4 w-4" />新建任务
        </el-button>
      </div>
    </div>

    <!-- Filters Bar -->
    <div class="lifeos-card p-4">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <el-radio-group v-model="filters.dateScope" @change="resetAndLoad">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="today">今日</el-radio-button>
          <el-radio-button value="overdue">逾期</el-radio-button>
          <el-radio-button value="upcoming">未来</el-radio-button>
          <el-radio-button value="inbox">收集箱</el-radio-button>
        </el-radio-group>

        <div class="flex flex-wrap items-center gap-2">
          <el-input v-model="filters.keyword" placeholder="搜索任务名称/描述" clearable class="w-48" @keyup.enter="resetAndLoad" @clear="resetAndLoad" />
          <el-select v-model="filters.status" placeholder="状态" clearable class="w-28" @change="resetAndLoad">
            <el-option label="待完成" value="TODO" />
            <el-option label="进行中" value="IN_PROGRESS" />
            <el-option label="已完成" value="DONE" />
            <el-option label="已取消" value="CANCELLED" />
          </el-select>
          <el-select v-model="filters.priority" placeholder="优先级" clearable class="w-28" @change="resetAndLoad">
            <el-option label="高优先级" value="HIGH" />
            <el-option label="中优先级" value="MEDIUM" />
            <el-option label="低优先级" value="LOW" />
          </el-select>
          <el-select v-model="filters.categoryId" placeholder="分类" clearable class="w-32" @change="resetAndLoad">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <el-button v-if="filters.dateScope === 'overdue' && tasks.length > 0" type="warning" plain @click="postponeAll">
            一键顺延到今天
          </el-button>
        </div>
      </div>
    </div>

    <!-- Task List -->
    <div v-loading="loading" class="lifeos-card overflow-hidden">
      <div v-if="tasks.length === 0" class="py-14 text-center text-sm text-[var(--lifeos-text-muted)]">
        当前筛选条件下暂无任务，点击右上角「新建任务」添加吧。
      </div>
      <div v-else class="divide-y divide-[var(--lifeos-border)]">
        <div
          v-for="task in tasks"
          :key="task.id"
          class="flex items-center justify-between gap-4 px-5 py-3.5 transition hover:bg-[var(--lifeos-surface-subtle)]"
        >
          <div class="flex min-w-0 flex-1 items-start gap-3">
            <el-checkbox
              class="mt-0.5"
              :model-value="task.status === 'DONE'"
              :disabled="task.status === 'CANCELLED'"
              @change="(val: any) => toggleDone(task, Boolean(val))"
            />
            <div class="min-w-0 flex-1 cursor-pointer" @click="openDrawer(task)">
              <div class="flex items-center gap-2">
                <span
                  class="truncate text-sm font-medium"
                  :class="task.status === 'DONE' || task.status === 'CANCELLED' ? 'line-through text-[var(--lifeos-text-muted)]' : ''"
                >
                  {{ task.title }}
                </span>
                <el-tag size="small" :type="priorityTag(task.priority)" effect="plain">{{ priorityLabel(task.priority) }}</el-tag>
                <el-tag v-if="task.status === 'IN_PROGRESS'" size="small" type="primary" effect="light">进行中</el-tag>
                <el-tag v-if="task.status === 'CANCELLED'" size="small" type="info" effect="plain">已取消</el-tag>
              </div>
              <div class="mt-1 flex flex-wrap items-center gap-3 text-xs text-[var(--lifeos-text-muted)]">
                <span v-if="task.categoryName" class="inline-flex items-center gap-1">
                  <span class="h-2 w-2 rounded-full" :style="{ backgroundColor: task.categoryColor || '#3B82F6' }" />
                  {{ task.categoryName }}
                </span>
                <span v-if="task.dueDate" class="tabular-nums">计划日: {{ task.dueDate }}</span>
                <span v-else>待排期</span>
                <span v-if="task.goalTitle" class="text-blue-600 dark:text-blue-400">
                  目标: {{ task.goalTitle }} / {{ task.milestoneTitle }}
                </span>
                <span
                  v-if="task.checklistTotal > 0"
                  class="inline-flex items-center gap-1 rounded bg-emerald-50 px-1.5 py-0.5 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300"
                >
                  <ClipboardCheck class="h-3 w-3" />必带 {{ task.checklistChecked }}/{{ task.checklistTotal }}
                </span>
              </div>
            </div>
          </div>

          <div class="flex shrink-0 items-center gap-1.5">
            <el-button size="small" plain @click="openDrawer(task)">详情与必带</el-button>
            <el-button size="small" plain title="导出 .ics 到 Windows 日历" @click="downloadIcs(task)">
              <CalendarArrowDown class="h-3.5 w-3.5" />
            </el-button>
            <el-button size="small" type="danger" plain @click="removeTask(task)">删除</el-button>
          </div>
        </div>
      </div>

      <div v-if="total > pageSize" class="flex justify-end border-t border-[var(--lifeos-border)] px-5 py-3">
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="loadTasks"
        />
      </div>
    </div>

    <!-- Create / Edit Task Dialog -->
    <el-dialog v-model="taskDialog" :title="editingId ? '编辑任务' : '新建任务'" width="540px" destroy-on-close>
      <el-form :model="taskForm" label-position="top">
        <el-form-item label="任务名称" required>
          <el-input v-model="taskForm.title" placeholder="请输入清晰具体的任务名称" />
        </el-form-item>
        <el-form-item label="任务描述">
          <el-input v-model="taskForm.description" type="textarea" :rows="3" placeholder="补充具体步骤或备注（可选）" />
        </el-form-item>
        <div class="grid grid-cols-2 gap-3">
          <el-form-item label="任务分类">
            <el-select v-model="taskForm.categoryId" clearable placeholder="选择分类" class="w-full">
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="优先级">
            <el-select v-model="taskForm.priority" class="w-full">
              <el-option label="高优先级" value="HIGH" />
              <el-option label="中优先级" value="MEDIUM" />
              <el-option label="低优先级" value="LOW" />
            </el-select>
          </el-form-item>
        </div>
        <div class="grid grid-cols-2 gap-3">
          <el-form-item label="任务状态">
            <el-select v-model="taskForm.status" class="w-full">
              <el-option label="待完成" value="TODO" />
              <el-option label="进行中" value="IN_PROGRESS" />
              <el-option label="已完成" value="DONE" />
              <el-option label="已取消" value="CANCELLED" />
            </el-select>
          </el-form-item>
          <el-form-item label="计划/截止日期">
            <el-date-picker v-model="taskForm.dueDate" type="date" value-format="YYYY-MM-DD" clearable class="w-full" />
          </el-form-item>
        </div>
        <div class="grid grid-cols-2 gap-3">
          <el-form-item label="关联长期目标 / 阶段（可选）">
            <el-select
              v-model="selectedMilestoneTarget"
              clearable
              filterable
              placeholder="选择长期目标或阶段目标"
              class="w-full"
            >
              <el-option-group v-for="group in goalOptionGroups" :key="group.goalId" :label="group.goalTitle">
                <el-option
                  v-for="opt in group.options"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value"
                >
                  <div class="flex items-center justify-between gap-2">
                    <span class="truncate">{{ opt.shortLabel }}</span>
                    <span v-if="opt.autoCreate" class="shrink-0 text-xs text-blue-500">自动建默认阶段</span>
                  </div>
                </el-option>
              </el-option-group>
              <template #empty>
                <div class="px-3 py-4 text-center text-xs text-[var(--lifeos-text-muted)]">
                  <div>暂无已建立的长期目标</div>
                  <el-button link type="primary" size="small" class="mt-1" @click="goToGoals">
                    去目标管理创建 →
                  </el-button>
                </div>
              </template>
            </el-select>
          </el-form-item>
          <el-form-item label="预计耗时（分钟）">
            <el-input-number v-model="taskForm.estimatedMin" :min="5" :max="600" :step="5" class="w-full" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="taskDialog = false">取消</el-button>
        <el-button type="primary" :loading="savingTask" @click="saveTask">保存任务</el-button>
      </template>
    </el-dialog>

    <!-- Right Drawer: Task Detail + 行前/备考必带清单 + .ics 导出 -->
    <el-drawer v-model="drawerOpen" title="任务详情与行前必带清单" size="480px" destroy-on-close>
      <div v-if="activeTask" class="space-y-6">
        <div class="rounded-xl border border-[var(--lifeos-border)] p-4">
          <div class="flex items-start justify-between gap-2">
            <h3 class="text-base font-semibold">{{ activeTask.title }}</h3>
            <el-button size="small" type="primary" plain @click="openEditFromDrawer">编辑属性</el-button>
          </div>
          <p v-if="activeTask.description" class="mt-2 whitespace-pre-wrap text-sm text-[var(--lifeos-text-muted)]">
            {{ activeTask.description }}
          </p>
          <div class="mt-3 flex flex-wrap gap-2 text-xs text-[var(--lifeos-text-muted)]">
            <el-tag size="small" :type="priorityTag(activeTask.priority)">{{ priorityLabel(activeTask.priority) }}优先级</el-tag>
            <el-tag v-if="activeTask.dueDate" size="small" type="info">截止 {{ activeTask.dueDate }}</el-tag>
            <el-tag v-if="activeTask.goalTitle" size="small" effect="plain">{{ activeTask.goalTitle }} · {{ activeTask.milestoneTitle }}</el-tag>
          </div>
          <div class="mt-4 flex flex-wrap gap-2">
            <el-button size="small" @click="downloadIcs(activeTask)">
              <CalendarArrowDown class="mr-1.5 h-3.5 w-3.5" />导出 .ics 到 Windows 日历
            </el-button>
          </div>
        </div>

        <!-- 行前/备考必带清单 -->
        <div>
          <div class="mb-3 flex items-center justify-between">
            <div class="flex items-center gap-2 font-semibold">
              <ClipboardCheck class="h-4 w-4 text-emerald-500" />
              <span>行前 / 备考必带清单</span>
              <span class="tabular-nums text-xs text-[var(--lifeos-text-muted)]">
                ({{ checklist.filter((i) => i.isChecked).length }}/{{ checklist.length }})
              </span>
            </div>
            <el-dropdown trigger="click" @command="handleApplyTemplate">
              <el-button size="small" type="success" plain>套用常用模板 ▾</el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-for="tpl in templates" :key="tpl.id" :command="tpl.id">
                    {{ tpl.name }}（{{ tpl.items.length }} 项）
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>

          <div class="mb-3 flex gap-2">
            <el-input v-model="newItem.itemName" placeholder="必带物品名（如：身份证）" class="flex-1" @keyup.enter="addChecklist" />
            <el-input v-model="newItem.locationHint" placeholder="存放位置提示（可选）" class="w-40" @keyup.enter="addChecklist" />
            <el-button type="primary" @click="addChecklist">添加</el-button>
          </div>

          <div v-if="checklist.length === 0" class="rounded-xl border border-dashed border-[var(--lifeos-border)] py-6 text-center text-xs text-[var(--lifeos-text-muted)]">
            暂无必带项，可手填或点击右上角「套用常用模板」一键导入（套用后修改不影响原模板）。
          </div>
          <div v-else class="space-y-2">
            <div
              v-for="item in checklist"
              :key="item.id"
              class="flex items-center justify-between gap-2 rounded-xl border border-[var(--lifeos-border)] px-3 py-2"
            >
              <div class="flex min-w-0 flex-1 items-start gap-2.5">
                <el-checkbox :model-value="item.isChecked" @change="(val: any) => toggleChecklist(item, Boolean(val))" />
                <div class="min-w-0">
                  <div class="text-sm" :class="item.isChecked ? 'line-through text-[var(--lifeos-text-muted)]' : 'font-medium'">
                    {{ item.itemName }}
                  </div>
                  <div v-if="item.locationHint" class="text-xs text-blue-600 dark:text-blue-400">
                    存放位置：{{ item.locationHint }}
                  </div>
                </div>
              </div>
              <el-button size="small" text type="danger" @click="deleteChecklist(item.id)">移除</el-button>
            </div>
          </div>
        </div>
      </div>
    </el-drawer>

    <!-- Category Management Dialog -->
    <el-dialog v-model="catDialog" title="管理任务分类" width="440px" destroy-on-close>
      <div class="mb-4 flex gap-2">
        <el-input v-model="newCat.name" placeholder="新分类名称" class="flex-1" />
        <el-color-picker v-model="newCat.color" />
        <el-button type="primary" @click="createCategory">添加</el-button>
      </div>
      <div class="space-y-2">
        <div
          v-for="c in categories"
          :key="c.id"
          class="flex items-center justify-between rounded-xl border border-[var(--lifeos-border)] px-3 py-2"
        >
          <div class="flex items-center gap-2.5">
            <span class="h-3 w-3 rounded-full" :style="{ backgroundColor: c.color }" />
            <span class="text-sm font-medium">{{ c.name }}</span>
          </div>
          <el-button size="small" type="danger" text @click="deleteCategory(c)">删除</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CalendarArrowDown, ClipboardCheck, Plus, Tag } from 'lucide-vue-next'
import { categoryApi, goalApi, taskApi, templateApi } from '@/api'
import type { ChecklistItem, ChecklistTemplate, GoalView, TaskCategory, TaskItem } from '@/types/api'

interface GoalTargetOption {
  value: string
  label: string
  shortLabel: string
  autoCreate?: boolean
}

interface GoalTargetGroup {
  goalId: number
  goalTitle: string
  options: GoalTargetOption[]
}

const router = useRouter()
const loading = ref(false)
const tasks = ref<TaskItem[]>([])
const categories = ref<TaskCategory[]>([])
const templates = ref<ChecklistTemplate[]>([])
const goalOptionGroups = ref<GoalTargetGroup[]>([])
const selectedMilestoneTarget = ref<string | null>(null)

const page = ref(1)
const pageSize = 20
const total = ref(0)

const filters = reactive({
  dateScope: '',
  keyword: '',
  status: '',
  priority: '',
  categoryId: undefined as number | undefined
})

const taskDialog = ref(false)
const savingTask = ref(false)
const editingId = ref<number | null>(null)
const taskForm = reactive({
  title: '',
  description: '',
  categoryId: null as number | null,
  milestoneId: null as number | null,
  priority: 'MEDIUM',
  status: 'TODO',
  dueDate: dayjs().format('YYYY-MM-DD') as string | null,
  estimatedMin: 30 as number | null
})

const drawerOpen = ref(false)
const activeTask = ref<TaskItem | null>(null)
const checklist = ref<ChecklistItem[]>([])
const newItem = reactive({ itemName: '', locationHint: '' })

const catDialog = ref(false)
const newCat = reactive({ name: '', color: '#3B82F6' })

function buildGoalGroups(goals: GoalView[]): GoalTargetGroup[] {
  return goals.map((g) => {
    const milestones = g.milestones || []
    if (milestones.length > 0) {
      return {
        goalId: g.id,
        goalTitle: g.title,
        options: milestones.map((ms) => ({
          value: `ms:${ms.id}`,
          label: `${g.title} → ${ms.title}`,
          shortLabel: ms.title
        }))
      }
    }
    return {
      goalId: g.id,
      goalTitle: g.title,
      options: [
        {
          value: `goal:${g.id}`,
          label: `${g.title} → 默认阶段`,
          shortLabel: '直接关联此目标',
          autoCreate: true
        }
      ]
    }
  })
}

async function loadGoalOptions() {
  const goals = await goalApi.list()
  goalOptionGroups.value = buildGoalGroups(goals)
}

async function loadMeta() {
  const [cats, tpls, goals] = await Promise.all([categoryApi.list(), templateApi.list(), goalApi.list()])
  categories.value = cats
  templates.value = tpls
  goalOptionGroups.value = buildGoalGroups(goals)
}

function goToGoals() {
  taskDialog.value = false
  router.push('/goals')
}

async function loadTasks() {
  loading.value = true
  try {
    const res = await taskApi.list({
      dateScope: filters.dateScope || undefined,
      keyword: filters.keyword || undefined,
      status: filters.status || undefined,
      priority: filters.priority || undefined,
      categoryId: filters.categoryId || undefined,
      page: page.value,
      size: pageSize
    })
    tasks.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function resetAndLoad() {
  page.value = 1
  loadTasks()
}

function openCreateDialog() {
  editingId.value = null
  taskForm.title = ''
  taskForm.description = ''
  taskForm.categoryId = null
  taskForm.milestoneId = null
  selectedMilestoneTarget.value = null
  taskForm.priority = 'MEDIUM'
  taskForm.status = 'TODO'
  taskForm.dueDate = dayjs().format('YYYY-MM-DD')
  taskForm.estimatedMin = 30
  taskDialog.value = true
  void loadGoalOptions()
}

function openEditFromDrawer() {
  if (!activeTask.value) return
  const t = activeTask.value
  editingId.value = t.id
  taskForm.title = t.title
  taskForm.description = t.description || ''
  taskForm.categoryId = t.categoryId
  taskForm.milestoneId = t.milestoneId
  selectedMilestoneTarget.value = t.milestoneId ? `ms:${t.milestoneId}` : null
  taskForm.priority = t.priority
  taskForm.status = t.status
  taskForm.dueDate = t.dueDate
  taskForm.estimatedMin = t.estimatedMin
  taskDialog.value = true
  void loadGoalOptions()
}

async function resolveSelectedMilestoneId(): Promise<{ milestoneId: number | null; autoCreated: boolean }> {
  const raw = selectedMilestoneTarget.value
  if (!raw) return { milestoneId: null, autoCreated: false }
  if (raw.startsWith('ms:')) {
    return { milestoneId: Number(raw.slice(3)), autoCreated: false }
  }
  if (raw.startsWith('goal:')) {
    const goalId = Number(raw.slice(5))
    const latestGoal = await goalApi.get(goalId)
    if (latestGoal.milestones && latestGoal.milestones.length > 0) {
      return { milestoneId: latestGoal.milestones[0].id, autoCreated: false }
    }
    const createdMs = await goalApi.createMilestone(goalId, {
      title: '默认阶段',
      description: '关联任务时自动创建的默认执行阶段，可在目标详情中随时重命名',
      status: 'IN_PROGRESS'
    })
    return { milestoneId: createdMs.id, autoCreated: true }
  }
  return { milestoneId: null, autoCreated: false }
}

async function saveTask() {
  if (!taskForm.title.trim()) {
    ElMessage.warning('请输入任务名称')
    return
  }
  savingTask.value = true
  try {
    const { milestoneId, autoCreated } = await resolveSelectedMilestoneId()
    taskForm.milestoneId = milestoneId
    const payload = { ...taskForm, title: taskForm.title.trim(), milestoneId }
    if (editingId.value) {
      const updated = await taskApi.update(editingId.value, payload)
      if (activeTask.value?.id === updated.id) activeTask.value = updated
      ElMessage.success(autoCreated ? '任务已更新（已自动为目标创建「默认阶段」）' : '任务已更新')
    } else {
      await taskApi.create(payload)
      ElMessage.success(autoCreated ? '任务已创建（已自动为目标创建「默认阶段」）' : '任务已创建')
    }
    taskDialog.value = false
    await Promise.all([loadTasks(), autoCreated ? loadGoalOptions() : Promise.resolve()])
  } finally {
    savingTask.value = false
  }
}

async function toggleDone(task: TaskItem, done: boolean) {
  await taskApi.updateStatus(task.id, done ? 'DONE' : 'TODO')
  await loadTasks()
}

async function removeTask(task: TaskItem) {
  await ElMessageBox.confirm(`确定删除任务「${task.title}」吗？`, '删除确认', { type: 'warning' })
  await taskApi.remove(task.id)
  if (activeTask.value?.id === task.id) drawerOpen.value = false
  ElMessage.success('任务已删除')
  await loadTasks()
}

async function postponeAll() {
  const res = await taskApi.postponeOverdue()
  ElMessage.success(`已将 ${res.updatedCount} 项逾期任务顺延到今天`)
  await loadTasks()
}

async function openDrawer(task: TaskItem) {
  activeTask.value = await taskApi.get(task.id)
  checklist.value = activeTask.value.checklistItems || []
  drawerOpen.value = true
}

async function addChecklist() {
  if (!activeTask.value || !newItem.itemName.trim()) return
  await taskApi.addChecklistItem(activeTask.value.id, {
    itemName: newItem.itemName.trim(),
    locationHint: newItem.locationHint.trim() || undefined
  })
  newItem.itemName = ''
  newItem.locationHint = ''
  await refreshDrawerChecklist()
}

async function toggleChecklist(item: ChecklistItem, checked: boolean) {
  await taskApi.patchChecklistItem(item.id, { isChecked: checked })
  await refreshDrawerChecklist()
}

async function deleteChecklist(itemId: number) {
  await taskApi.removeChecklistItem(itemId)
  await refreshDrawerChecklist()
}

async function handleApplyTemplate(templateId: number) {
  if (!activeTask.value) return
  await taskApi.applyTemplate(activeTask.value.id, templateId)
  ElMessage.success('已一键套用必带清单模板')
  await refreshDrawerChecklist()
}

async function refreshDrawerChecklist() {
  if (!activeTask.value) return
  checklist.value = await taskApi.listChecklist(activeTask.value.id)
  await loadTasks()
}

async function downloadIcs(task: TaskItem) {
  const blob = await taskApi.exportIcs(task.id)
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `lifeos-task-${task.id}.ics`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出 .ics 文件，双击即可导入 Windows 系统日历')
}

async function createCategory() {
  if (!newCat.name.trim()) return
  await categoryApi.create({ name: newCat.name.trim(), color: newCat.color })
  newCat.name = ''
  categories.value = await categoryApi.list()
  ElMessage.success('分类已添加')
}

async function deleteCategory(c: TaskCategory) {
  await ElMessageBox.confirm(`删除分类「${c.name}」不会删除其下任务，确定继续吗？`, '删除分类', { type: 'warning' })
  await categoryApi.remove(c.id)
  categories.value = await categoryApi.list()
  await loadTasks()
  ElMessage.success('分类已删除')
}

function priorityLabel(p: string) {
  return p === 'HIGH' ? '高' : p === 'LOW' ? '低' : '中'
}

function priorityTag(p: string): 'danger' | 'warning' | 'info' {
  return p === 'HIGH' ? 'danger' : p === 'LOW' ? 'info' : 'warning'
}

onMounted(async () => {
  await Promise.all([loadMeta(), loadTasks()])
})
</script>
