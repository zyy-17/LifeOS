<template>
  <div class="space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-bold tracking-tight">每日日记与复盘</h1>
        <p class="mt-0.5 text-sm text-[var(--lifeos-text-muted)]">私人数据默认仅本人可见；Tiptap 富文本正文经后端 Jsoup 白名单防 XSS 净化</p>
      </div>
      <div class="flex items-center gap-2.5">
        <el-date-picker v-model="selectedDate" type="date" value-format="YYYY-MM-DD" :clearable="false" @change="onDateChange" />
        <el-button v-if="hasExisting" type="danger" plain @click="handleDelete">删除当天日记</el-button>
        <el-button type="primary" :loading="saving" @click="saveJournal">保存日记</el-button>
      </div>
    </div>

    <div class="grid grid-cols-1 gap-6 lg:grid-cols-12">
      <!-- Left Month List -->
      <div class="lifeos-card flex flex-col p-4 lg:col-span-3">
        <div class="mb-3 flex items-center justify-between">
          <span class="text-sm font-semibold">本月记录</span>
          <el-date-picker v-model="monthStr" type="month" value-format="YYYY-MM" :clearable="false" size="small" class="!w-32" @change="loadMonth" />
        </div>
        <div v-if="monthList.length === 0" class="py-10 text-center text-xs text-[var(--lifeos-text-muted)]">
          该月暂无日记记录
        </div>
        <div v-else class="space-y-1.5 overflow-y-auto">
          <button
            v-for="item in monthList"
            :key="item.id"
            class="w-full rounded-xl border px-3 py-2.5 text-left transition"
            :class="selectedDate === item.journalDate ? 'border-blue-500 bg-blue-50/70 dark:bg-blue-950/40' : 'border-transparent hover:bg-[var(--lifeos-surface-subtle)]'"
            @click="selectHistory(item.journalDate)"
          >
            <div class="flex items-center justify-between text-xs">
              <span class="tabular-nums font-semibold">{{ item.journalDate }}</span>
              <span>{{ moodEmoji(item.mood) }}</span>
            </div>
            <div class="mt-1 truncate text-xs text-[var(--lifeos-text-muted)]">
              {{ item.title || '无标题日记' }}
            </div>
          </button>
        </div>
      </div>

      <!-- Right Editor Workspace -->
      <div v-loading="loading" class="space-y-4 lg:col-span-9">
        <div class="lifeos-card p-5">
          <div class="grid grid-cols-1 gap-4 md:grid-cols-12">
            <div class="md:col-span-7">
              <div class="mb-1.5 text-xs font-medium text-[var(--lifeos-text-muted)]">今日标题（可选）</div>
              <el-input v-model="form.title" placeholder="为今天起一个简短的标题…" />
            </div>
            <div class="md:col-span-5">
              <div class="mb-1.5 text-xs font-medium text-[var(--lifeos-text-muted)]">今日心情</div>
              <div class="flex flex-wrap gap-1.5">
                <button
                  v-for="m in moods"
                  :key="m.value"
                  type="button"
                  class="rounded-lg border px-2.5 py-1 text-xs font-medium transition"
                  :class="form.mood === m.value ? 'border-blue-500 bg-blue-50 text-blue-700 dark:bg-blue-950 dark:text-blue-300' : 'border-[var(--lifeos-border)] hover:bg-[var(--lifeos-surface-subtle)]'"
                  @click="form.mood = m.value"
                >
                  {{ m.emoji }} {{ m.label }}
                </button>
              </div>
            </div>
          </div>

          <!-- Tiptap Toolbar -->
          <div class="mt-5 rounded-xl border border-[var(--lifeos-border)]">
            <div v-if="editor" class="flex flex-wrap items-center gap-1 border-b border-[var(--lifeos-border)] bg-[var(--lifeos-surface-subtle)] px-3 py-2 rounded-t-xl">
              <button type="button" class="rounded px-2 py-1 text-xs font-semibold hover:bg-black/5 dark:hover:bg-white/10" :class="editor.isActive('heading', { level: 2 }) ? 'bg-blue-100 text-blue-700 dark:bg-blue-900 dark:text-blue-200' : ''" @click="editor.chain().focus().toggleHeading({ level: 2 }).run()">H2</button>
              <button type="button" class="rounded px-2 py-1 text-xs font-semibold hover:bg-black/5 dark:hover:bg-white/10" :class="editor.isActive('heading', { level: 3 }) ? 'bg-blue-100 text-blue-700 dark:bg-blue-900 dark:text-blue-200' : ''" @click="editor.chain().focus().toggleHeading({ level: 3 }).run()">H3</button>
              <button type="button" class="rounded px-2 py-1 text-xs font-bold hover:bg-black/5 dark:hover:bg-white/10" :class="editor.isActive('bold') ? 'bg-blue-100 text-blue-700 dark:bg-blue-900 dark:text-blue-200' : ''" @click="editor.chain().focus().toggleBold().run()">B</button>
              <button type="button" class="rounded px-2 py-1 text-xs italic hover:bg-black/5 dark:hover:bg-white/10" :class="editor.isActive('italic') ? 'bg-blue-100 text-blue-700 dark:bg-blue-900 dark:text-blue-200' : ''" @click="editor.chain().focus().toggleItalic().run()">I</button>
              <button type="button" class="rounded px-2 py-1 text-xs hover:bg-black/5 dark:hover:bg-white/10" :class="editor.isActive('bulletList') ? 'bg-blue-100 text-blue-700 dark:bg-blue-900 dark:text-blue-200' : ''" @click="editor.chain().focus().toggleBulletList().run()">无序列表</button>
              <button type="button" class="rounded px-2 py-1 text-xs hover:bg-black/5 dark:hover:bg-white/10" :class="editor.isActive('orderedList') ? 'bg-blue-100 text-blue-700 dark:bg-blue-900 dark:text-blue-200' : ''" @click="editor.chain().focus().toggleOrderedList().run()">有序列表</button>
              <button type="button" class="rounded px-2 py-1 text-xs hover:bg-black/5 dark:hover:bg-white/10" :class="editor.isActive('blockquote') ? 'bg-blue-100 text-blue-700 dark:bg-blue-900 dark:text-blue-200' : ''" @click="editor.chain().focus().toggleBlockquote().run()">引用</button>
            </div>
            <div class="tiptap-content p-4">
              <editor-content :editor="editor" />
            </div>
          </div>
        </div>

        <!-- Structured Reflection Cards -->
        <div class="grid grid-cols-1 gap-4 md:grid-cols-3">
          <div class="lifeos-card p-4">
            <div class="mb-2 text-sm font-semibold text-emerald-600 dark:text-emerald-400">今日收获</div>
            <el-input v-model="form.gains" type="textarea" :rows="4" placeholder="今天做得好的事情、学到的新知识…" />
          </div>
          <div class="lifeos-card p-4">
            <div class="mb-2 text-sm font-semibold text-amber-600 dark:text-amber-400">今日不足</div>
            <el-input v-model="form.shortcomings" type="textarea" :rows="4" placeholder="哪些地方走了弯路、时间浪费在哪…" />
          </div>
          <div class="lifeos-card p-4">
            <div class="mb-2 text-sm font-semibold text-blue-600 dark:text-blue-400">明日计划</div>
            <el-input v-model="form.tomorrowPlan" type="textarea" :rows="4" placeholder="明天最关键的 1~3 件事…" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { EditorContent, useEditor } from '@tiptap/vue-3'
import StarterKit from '@tiptap/starter-kit'
import { journalApi } from '@/api'
import type { JournalView } from '@/types/api'

const moods = [
  { value: 'HAPPY', label: '开心', emoji: '😄' },
  { value: 'CALM', label: '平静', emoji: '😌' },
  { value: 'NEUTRAL', label: '一般', emoji: '😐' },
  { value: 'LOW', label: '低落', emoji: '😔' },
  { value: 'TIRED', label: '疲惫', emoji: '🥱' }
] as const

const selectedDate = ref(dayjs().format('YYYY-MM-DD'))
const monthStr = ref(dayjs().format('YYYY-MM'))
const monthList = ref<JournalView[]>([])
const loading = ref(false)
const saving = ref(false)
const hasExisting = ref(false)

const form = reactive({
  title: '',
  gains: '',
  shortcomings: '',
  tomorrowPlan: '',
  mood: 'CALM'
})

const editor = useEditor({
  extensions: [StarterKit],
  content: '<p></p>'
})

async function loadMonth() {
  monthList.value = await journalApi.listByMonth(monthStr.value)
}

async function loadDate(date: string) {
  loading.value = true
  try {
    const j = await journalApi.getByDate(date)
    if (j) {
      hasExisting.value = true
      form.title = j.title || ''
      form.gains = j.gains || ''
      form.shortcomings = j.shortcomings || ''
      form.tomorrowPlan = j.tomorrowPlan || ''
      form.mood = j.mood || 'CALM'
      editor.value?.commands.setContent(j.contentHtml || '<p></p>')
    } else {
      hasExisting.value = false
      form.title = ''
      form.gains = ''
      form.shortcomings = ''
      form.tomorrowPlan = ''
      form.mood = 'CALM'
      editor.value?.commands.setContent('<p></p>')
    }
  } finally {
    loading.value = false
  }
}

async function onDateChange(val: string) {
  if (!val) return
  const m = val.slice(0, 7)
  if (m !== monthStr.value) {
    monthStr.value = m
    await loadMonth()
  }
  await loadDate(val)
}

async function selectHistory(date: string) {
  selectedDate.value = date
  await loadDate(date)
}

async function saveJournal() {
  saving.value = true
  try {
    const html = editor.value?.getHTML() || ''
    await journalApi.upsertByDate(selectedDate.value, {
      title: form.title,
      contentHtml: html,
      gains: form.gains,
      shortcomings: form.shortcomings,
      tomorrowPlan: form.tomorrowPlan,
      mood: form.mood
    })
    hasExisting.value = true
    ElMessage.success('日记已安全保存')
    await loadMonth()
  } finally {
    saving.value = false
  }
}

async function handleDelete() {
  await ElMessageBox.confirm(`确定删除 ${selectedDate.value} 的日记吗？`, '删除日记', { type: 'warning' })
  await journalApi.removeByDate(selectedDate.value)
  ElMessage.success('日记已删除')
  await Promise.all([loadMonth(), loadDate(selectedDate.value)])
}

function moodEmoji(m: string) {
  return moods.find((x) => x.value === m)?.emoji || '😌'
}

onMounted(async () => {
  await Promise.all([loadMonth(), loadDate(selectedDate.value)])
})

onBeforeUnmount(() => {
  editor.value?.destroy()
})
</script>
