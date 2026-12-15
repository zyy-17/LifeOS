export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  timestamp: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface UserInfo {
  id: number
  email: string | null
  nickname: string
  avatarUrl: string | null
  bio: string | null
  isGuest: boolean
  createdAt: string
}

export interface AuthResponse {
  token: string
  user: UserInfo
}

export interface UserSettings {
  themeMode: 'LIGHT' | 'DARK' | 'SYSTEM'
  focusDefaultMin: number
  shortBreakMin: number
  longBreakMin: number
}

export interface TaskCategory {
  id: number
  userId: number
  name: string
  color: string
  isDefault: boolean
  sortOrder: number
}

export interface ChecklistItem {
  id: number
  taskId: number
  itemName: string
  locationHint: string | null
  isChecked: boolean
  sortOrder: number
}

export interface ChecklistTemplateItem {
  itemName: string
  locationHint: string | null
}

export interface ChecklistTemplate {
  id: number
  name: string
  items: ChecklistTemplateItem[]
  isDefault: boolean
  sortOrder: number
}

export interface TaskItem {
  id: number
  categoryId: number | null
  categoryName: string | null
  categoryColor: string | null
  milestoneId: number | null
  milestoneTitle: string | null
  goalId: number | null
  goalTitle: string | null
  title: string
  description: string | null
  priority: 'HIGH' | 'MEDIUM' | 'LOW'
  status: 'TODO' | 'IN_PROGRESS' | 'DONE' | 'CANCELLED'
  startDate: string | null
  dueDate: string | null
  estimatedMin: number | null
  completedAt: string | null
  createdAt: string
  updatedAt: string
  checklistTotal: number
  checklistChecked: number
  checklistItems: ChecklistItem[]
}

export interface CalendarDaySummary {
  date: string
  total: number
  completed: number
  tasks: TaskItem[]
}

export interface FocusRecordView {
  id: number
  taskId: number | null
  taskTitle: string | null
  status: 'RUNNING' | 'PAUSED' | 'COMPLETED' | 'CANCELLED'
  plannedSec: number
  accumulatedSec: number
  effectiveSec: number
  remainingSec: number
  startedAt: string
  lastResumedAt: string | null
  pausedAt: string | null
  endedAt: string | null
  serverTime: string
}

export interface ActiveFocusResponse {
  active: FocusRecordView | null
  autoCompleted: FocusRecordView | null
}

export interface MilestoneView {
  id: number
  goalId: number
  title: string
  description: string | null
  sortOrder: number
  startDate: string | null
  dueDate: string | null
  status: string
  totalValidTasks: number
  completedTasks: number
  progressPercent: number | null
  tasks: TaskItem[]
}

export interface GoalView {
  id: number
  title: string
  description: string | null
  category: string | null
  startDate: string | null
  targetDate: string | null
  status: 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED' | 'PAUSED' | 'ABANDONED'
  priority: 'HIGH' | 'MEDIUM' | 'LOW'
  milestoneCount: number
  emptyMilestoneCount: number
  hasEmptyMilestone: boolean
  totalValidTasks: number
  completedTasks: number
  progressPercent: number | null
  createdAt: string
  updatedAt: string
  milestones: MilestoneView[]
}

export interface HabitView {
  id: number
  name: string
  description: string | null
  category: string | null
  icon: string
  color: string
  freqType: 'DAILY' | 'WEEKDAYS' | 'CUSTOM'
  freqDays: string | null
  dailyTarget: number
  startDate: string
  status: 'ACTIVE' | 'PAUSED'
  scheduledToday: boolean
  checkedToday: boolean
  currentStreak: number
  totalCheckins: number
  weekCheckins: number
  monthCheckins: number
  monthCompletionRate: number
  recentDates: string[]
}

export interface JournalView {
  id: number
  journalDate: string
  title: string | null
  contentHtml: string
  gains: string | null
  shortcomings: string | null
  tomorrowPlan: string | null
  mood: 'HAPPY' | 'CALM' | 'NEUTRAL' | 'LOW' | 'TIRED'
  createdAt: string
  updatedAt: string
}

export interface InsightSummary {
  range: string
  startDate: string
  endDate: string
  tasks: {
    totalTasks: number
    completedTasks: number
    uncompletedTasks: number
    completionRate: number
    categoryDistribution: { name: string; value: number; color: string }[]
    dailyCompletedTrend: { date: string; value: number }[]
  }
  focus: {
    totalFocusSec: number
    totalFocusMin: number
    sessionCount: number
    dailyAvgMin: number
    dailyFocusMinTrend: { date: string; value: number }[]
    taskFocusDistribution: { name: string; value: number; color: string }[]
  }
  habits: {
    totalCheckinsInRange: number
    weekCompletionRate: number
    monthCompletionRate: number
    habitStats: {
      habitId: number
      name: string
      color: string
      checkinCount: number
      scheduledCount: number
      completionRate: number
      currentStreak: number
    }[]
  }
  goals: {
    totalGoals: number
    inProgressGoals: number
    completedGoals: number
    goals: GoalView[]
  }
}

export interface DashboardOverview {
  user: UserInfo
  today: string
  greeting: string
  todayTasks: {
    total: number
    completed: number
    uncompleted: number
    completionRate: number
  }
  todayKeyTasks: TaskItem[]
  overdueTasks: TaskItem[]
  todayChecklistAlerts: TaskItem[]
  habitStats: {
    scheduledTotal: number
    checkedCount: number
    uncheckedCount: number
    maxCurrentStreak: number
  }
  todayHabits: HabitView[]
  focusStats: {
    totalFocusSec: number
    totalFocusMin: number
    sessionCount: number
    latestCompleted: FocusRecordView | null
    activeSession: FocusRecordView | null
  }
  activeGoals: GoalView[]
}
