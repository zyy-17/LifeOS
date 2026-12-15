<template>
  <div v-loading="loading" class="space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-bold tracking-tight">数据洞察</h1>
        <p class="mt-0.5 text-sm text-[var(--lifeos-text-muted)]">全部指标与图表均由数据库真实业务记录实时聚合生成</p>
      </div>
      <div class="flex flex-wrap items-center gap-2.5">
        <el-radio-group v-model="range" @change="onRangeChange">
          <el-radio-button value="today">今日</el-radio-button>
          <el-radio-button value="7d">近 7 天</el-radio-button>
          <el-radio-button value="30d">近 30 天</el-radio-button>
          <el-radio-button value="month">本月</el-radio-button>
          <el-radio-button value="custom">自定义</el-radio-button>
        </el-radio-group>
        <el-date-picker
          v-if="range === 'custom'"
          v-model="customRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          @change="loadSummary"
        />
      </div>
    </div>

    <!-- Summary KPI Strip -->
    <div v-if="summary" class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
      <div class="lifeos-card p-5">
        <div class="text-xs text-[var(--lifeos-text-muted)]">区间任务完成率</div>
        <div class="tabular-nums mt-2 text-3xl font-bold text-blue-600">{{ summary.tasks.completionRate }}%</div>
        <div class="tabular-nums mt-1 text-xs text-[var(--lifeos-text-muted)]">
          已完成 {{ summary.tasks.completedTasks }} / 共 {{ summary.tasks.totalTasks }} 项有效任务
        </div>
      </div>
      <div class="lifeos-card p-5">
        <div class="text-xs text-[var(--lifeos-text-muted)]">有效专注总时长</div>
        <div class="tabular-nums mt-2 text-3xl font-bold text-violet-600">{{ summary.focus.totalFocusMin }} <span class="text-sm font-normal">分钟</span></div>
        <div class="tabular-nums mt-1 text-xs text-[var(--lifeos-text-muted)]">
          共 {{ summary.focus.sessionCount }} 次有效专注 · 日均 {{ summary.focus.dailyAvgMin }} 分钟
        </div>
      </div>
      <div class="lifeos-card p-5">
        <div class="text-xs text-[var(--lifeos-text-muted)]">区间习惯打卡</div>
        <div class="tabular-nums mt-2 text-3xl font-bold text-emerald-600">{{ summary.habits.totalCheckinsInRange }} <span class="text-sm font-normal">次</span></div>
        <div class="tabular-nums mt-1 text-xs text-[var(--lifeos-text-muted)]">
          本周完成率 {{ summary.habits.weekCompletionRate }}% · 本月 {{ summary.habits.monthCompletionRate }}%
        </div>
      </div>
      <div class="lifeos-card p-5">
        <div class="text-xs text-[var(--lifeos-text-muted)]">长期目标推进</div>
        <div class="tabular-nums mt-2 text-3xl font-bold text-amber-600">{{ summary.goals.inProgressGoals }} <span class="text-sm font-normal">进行中</span></div>
        <div class="tabular-nums mt-1 text-xs text-[var(--lifeos-text-muted)]">
          总计 {{ summary.goals.totalGoals }} 个 · 已完成 {{ summary.goals.completedGoals }} 个
        </div>
      </div>
    </div>

    <!-- 4 ECharts Panels -->
    <div class="grid grid-cols-1 gap-6 lg:grid-cols-2">
      <div class="lifeos-card p-5">
        <h3 class="mb-3 text-sm font-semibold">每日任务完成趋势</h3>
        <div ref="taskTrendEl" class="h-[280px] w-full" />
      </div>
      <div class="lifeos-card p-5">
        <h3 class="mb-3 text-sm font-semibold">任务分类分布</h3>
        <div v-if="summary && summary.tasks.categoryDistribution.length === 0" class="flex h-[280px] items-center justify-center text-sm text-[var(--lifeos-text-muted)]">
          当前区间暂无任务分类数据
        </div>
        <div v-show="!summary || summary.tasks.categoryDistribution.length > 0" ref="taskCatEl" class="h-[280px] w-full" />
      </div>
      <div class="lifeos-card p-5">
        <h3 class="mb-3 text-sm font-semibold">每日有效专注时长（分钟）</h3>
        <div ref="focusTrendEl" class="h-[280px] w-full" />
      </div>
      <div class="lifeos-card p-5">
        <h3 class="mb-3 text-sm font-semibold">不同任务的专注耗时分布（分钟）</h3>
        <div v-if="summary && summary.focus.taskFocusDistribution.length === 0" class="flex h-[280px] items-center justify-center text-sm text-[var(--lifeos-text-muted)]">
          当前区间暂无有效专注记录
        </div>
        <div v-show="!summary || summary.focus.taskFocusDistribution.length > 0" ref="focusTaskEl" class="h-[280px] w-full" />
      </div>
    </div>

    <!-- Bottom Habits & Goals Breakdown -->
    <div v-if="summary" class="grid grid-cols-1 gap-6 lg:grid-cols-2">
      <div class="lifeos-card p-5">
        <h3 class="mb-4 text-sm font-semibold">活跃习惯完成情况</h3>
        <div v-if="summary.habits.habitStats.length === 0" class="py-8 text-center text-sm text-[var(--lifeos-text-muted)]">
          暂无活跃习惯数据
        </div>
        <div v-else class="space-y-3.5">
          <div v-for="hs in summary.habits.habitStats" :key="hs.habitId">
            <div class="mb-1 flex items-center justify-between text-xs">
              <span class="font-medium">{{ hs.name }}</span>
              <span class="tabular-nums text-[var(--lifeos-text-muted)]">
                打卡 {{ hs.checkinCount }}/{{ hs.scheduledCount }} · 连续 {{ hs.currentStreak }} 天 · {{ hs.completionRate }}%
              </span>
            </div>
            <el-progress :percentage="hs.completionRate" :color="hs.color" :stroke-width="7" :show-text="false" />
          </div>
        </div>
      </div>

      <div class="lifeos-card p-5">
        <h3 class="mb-4 text-sm font-semibold">长期目标进度一览</h3>
        <div v-if="summary.goals.goals.length === 0" class="py-8 text-center text-sm text-[var(--lifeos-text-muted)]">
          暂无长期目标数据
        </div>
        <div v-else class="space-y-3.5">
          <div v-for="g in summary.goals.goals" :key="g.id">
            <div class="mb-1 flex items-center justify-between text-xs">
              <span class="font-medium">{{ g.title }}</span>
              <span class="tabular-nums text-[var(--lifeos-text-muted)]">
                {{ g.progressPercent === null ? '未建执行计划' : `${g.completedTasks}/${g.totalValidTasks} (${g.progressPercent}%)` }}
              </span>
            </div>
            <el-progress :percentage="g.progressPercent ?? 0" :stroke-width="7" :show-text="false" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import dayjs from 'dayjs'
import * as echarts from 'echarts'
import { insightApi } from '@/api'
import { useThemeStore } from '@/stores/theme'
import type { InsightSummary } from '@/types/api'

const theme = useThemeStore()
const loading = ref(false)
const range = ref('7d')
const customRange = ref<[string, string]>([
  dayjs().subtract(13, 'day').format('YYYY-MM-DD'),
  dayjs().format('YYYY-MM-DD')
])
const summary = ref<InsightSummary | null>(null)

const taskTrendEl = ref<HTMLElement>()
const taskCatEl = ref<HTMLElement>()
const focusTrendEl = ref<HTMLElement>()
const focusTaskEl = ref<HTMLElement>()

let charts: echarts.ECharts[] = []

function disposeCharts() {
  charts.forEach((c) => c.dispose())
  charts = []
}

function renderCharts() {
  disposeCharts()
  if (!summary.value) return
  const textColor = theme.isDark ? '#cbd5e1' : '#475569'
  const gridColor = theme.isDark ? '#1e293b' : '#e2e8f0'

  if (taskTrendEl.value) {
    const c = echarts.init(taskTrendEl.value)
    c.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 36, right: 16, top: 20, bottom: 28 },
      xAxis: {
        type: 'category',
        data: summary.value.tasks.dailyCompletedTrend.map((d) => d.date.slice(5)),
        axisLabel: { color: textColor }
      },
      yAxis: { type: 'value', minInterval: 1, axisLabel: { color: textColor }, splitLine: { lineStyle: { color: gridColor } } },
      series: [{
        name: '完成任务数',
        type: 'line',
        smooth: true,
        areaStyle: { opacity: 0.14 },
        itemStyle: { color: '#2563EB' },
        data: summary.value.tasks.dailyCompletedTrend.map((d) => d.value)
      }]
    })
    charts.push(c)
  }

  if (taskCatEl.value && summary.value.tasks.categoryDistribution.length > 0) {
    const c = echarts.init(taskCatEl.value)
    c.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0, textStyle: { color: textColor } },
      series: [{
        type: 'pie',
        radius: ['46%', '72%'],
        label: { color: textColor },
        data: summary.value.tasks.categoryDistribution.map((x) => ({
          name: x.name,
          value: x.value,
          itemStyle: { color: x.color }
        }))
      }]
    })
    charts.push(c)
  }

  if (focusTrendEl.value) {
    const c = echarts.init(focusTrendEl.value)
    c.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 42, right: 16, top: 20, bottom: 28 },
      xAxis: {
        type: 'category',
        data: summary.value.focus.dailyFocusMinTrend.map((d) => d.date.slice(5)),
        axisLabel: { color: textColor }
      },
      yAxis: { type: 'value', axisLabel: { color: textColor }, splitLine: { lineStyle: { color: gridColor } } },
      series: [{
        name: '专注分钟',
        type: 'bar',
        barMaxWidth: 28,
        itemStyle: { color: '#7C3AED', borderRadius: [6, 6, 0, 0] },
        data: summary.value.focus.dailyFocusMinTrend.map((d) => d.value)
      }]
    })
    charts.push(c)
  }

  if (focusTaskEl.value && summary.value.focus.taskFocusDistribution.length > 0) {
    const c = echarts.init(focusTaskEl.value)
    c.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c} 分钟 ({d}%)' },
      legend: { bottom: 0, textStyle: { color: textColor } },
      series: [{
        type: 'pie',
        radius: ['46%', '72%'],
        label: { color: textColor },
        data: summary.value.focus.taskFocusDistribution.map((x) => ({
          name: x.name,
          value: x.value,
          itemStyle: { color: x.color }
        }))
      }]
    })
    charts.push(c)
  }
}

async function loadSummary() {
  loading.value = true
  try {
    const params: { range: string; start?: string; end?: string } = { range: range.value }
    if (range.value === 'custom' && customRange.value?.length === 2) {
      params.start = customRange.value[0]
      params.end = customRange.value[1]
    }
    summary.value = await insightApi.summary(params)
    await nextTick()
    renderCharts()
  } finally {
    loading.value = false
  }
}

function onRangeChange() {
  if (range.value !== 'custom' || customRange.value?.length === 2) {
    loadSummary()
  }
}

function onResize() {
  charts.forEach((c) => c.resize())
}

watch(() => theme.isDark, () => nextTick(renderCharts))

onMounted(async () => {
  window.addEventListener('resize', onResize)
  await loadSummary()
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  disposeCharts()
})
</script>
