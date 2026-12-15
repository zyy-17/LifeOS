import { http } from './http'
import type {
  ActiveFocusResponse,
  AuthResponse,
  CalendarDaySummary,
  ChecklistItem,
  ChecklistTemplate,
  ChecklistTemplateItem,
  DashboardOverview,
  FocusRecordView,
  GoalView,
  HabitView,
  InsightSummary,
  JournalView,
  MilestoneView,
  PageResult,
  TaskCategory,
  TaskItem,
  UserInfo,
  UserSettings
} from '@/types/api'

export const authApi = {
  register: (data: { email: string; password: string; nickname: string }) =>
    http.post<any, AuthResponse>('/auth/register', data),
  login: (data: { email: string; password: string }) =>
    http.post<any, AuthResponse>('/auth/login', data),
  logout: () => http.post<any, void>('/auth/logout'),
  createGuest: () => http.post<any, AuthResponse>('/auth/guest'),
  upgradeGuest: (data: { email: string; password: string; nickname?: string }) =>
    http.post<any, AuthResponse>('/auth/guest/upgrade', data)
}

export const userApi = {
  getMe: () => http.get<any, UserInfo>('/users/me'),
  updateProfile: (data: { nickname: string; bio?: string }) =>
    http.put<any, UserInfo>('/users/me', data),
  changePassword: (data: { oldPassword: string; newPassword: string }) =>
    http.put<any, void>('/users/me/password', data),
  uploadAvatar: (file: File) => {
    const fd = new FormData()
    fd.append('file', file)
    return http.post<any, UserInfo>('/users/me/avatar', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  getSettings: () => http.get<any, UserSettings>('/users/me/settings'),
  updateSettings: (data: Partial<UserSettings>) =>
    http.put<any, UserSettings>('/users/me/settings', data),
  exportAll: () => http.get<any, Record<string, unknown>>('/users/me/export')
}

export const dashboardApi = {
  overview: () => http.get<any, DashboardOverview>('/dashboard/overview')
}

export const categoryApi = {
  list: () => http.get<any, TaskCategory[]>('/categories'),
  create: (data: { name: string; color: string }) =>
    http.post<any, TaskCategory>('/categories', data),
  update: (id: number, data: { name: string; color: string }) =>
    http.put<any, TaskCategory>(`/categories/${id}`, data),
  remove: (id: number) => http.delete<any, void>(`/categories/${id}`)
}

export const taskApi = {
  list: (params?: Record<string, unknown>) =>
    http.get<any, PageResult<TaskItem>>('/tasks', { params }),
  get: (id: number) => http.get<any, TaskItem>(`/tasks/${id}`),
  create: (data: Record<string, unknown>) => http.post<any, TaskItem>('/tasks', data),
  update: (id: number, data: Record<string, unknown>) =>
    http.put<any, TaskItem>(`/tasks/${id}`, data),
  updateStatus: (id: number, status: string) =>
    http.patch<any, TaskItem>(`/tasks/${id}/status`, { status }),
  remove: (id: number) => http.delete<any, void>(`/tasks/${id}`),
  postponeOverdue: (taskIds?: number[]) =>
    http.post<any, { updatedCount: number }>('/tasks/overdue/postpone-today', taskIds ? { taskIds } : {}),
  calendar: (month: string) =>
    http.get<any, CalendarDaySummary[]>('/tasks/calendar', { params: { month } }),
  listChecklist: (taskId: number) =>
    http.get<any, ChecklistItem[]>(`/tasks/${taskId}/checklist`),
  addChecklistItem: (taskId: number, data: { itemName: string; locationHint?: string }) =>
    http.post<any, ChecklistItem>(`/tasks/${taskId}/checklist`, data),
  patchChecklistItem: (itemId: number, data: { itemName?: string; locationHint?: string; isChecked?: boolean }) =>
    http.patch<any, ChecklistItem>(`/tasks/checklist/${itemId}`, data),
  removeChecklistItem: (itemId: number) =>
    http.delete<any, void>(`/tasks/checklist/${itemId}`),
  applyTemplate: (taskId: number, templateId: number) =>
    http.post<any, ChecklistItem[]>(`/tasks/${taskId}/checklist/apply-template/${templateId}`),
  exportIcs: (taskId: number) =>
    http.get<any, Blob>(`/tasks/${taskId}/export.ics`, { responseType: 'blob' })
}

export const templateApi = {
  list: () => http.get<any, ChecklistTemplate[]>('/checklist-templates'),
  create: (data: { name: string; items: ChecklistTemplateItem[] }) =>
    http.post<any, ChecklistTemplate>('/checklist-templates', data),
  update: (id: number, data: { name: string; items: ChecklistTemplateItem[] }) =>
    http.put<any, ChecklistTemplate>(`/checklist-templates/${id}`, data),
  remove: (id: number) => http.delete<any, void>(`/checklist-templates/${id}`)
}

export const focusApi = {
  getActive: () => http.get<any, ActiveFocusResponse>('/focus-records/active'),
  start: (data: { taskId?: number | null; plannedSec?: number }) =>
    http.post<any, FocusRecordView>('/focus-records/start', data),
  pause: (id: number) => http.post<any, FocusRecordView>(`/focus-records/${id}/pause`),
  resume: (id: number) => http.post<any, FocusRecordView>(`/focus-records/${id}/resume`),
  complete: (id: number) => http.post<any, FocusRecordView>(`/focus-records/${id}/complete`),
  cancel: (id: number) => http.post<any, FocusRecordView>(`/focus-records/${id}/cancel`),
  history: (page = 1, size = 20) =>
    http.get<any, PageResult<FocusRecordView>>('/focus-records', { params: { page, size } })
}

export const goalApi = {
  list: (status?: string) =>
    http.get<any, GoalView[]>('/goals', { params: status ? { status } : undefined }),
  get: (id: number) => http.get<any, GoalView>(`/goals/${id}`),
  create: (data: Record<string, unknown>) => http.post<any, GoalView>('/goals', data),
  update: (id: number, data: Record<string, unknown>) => http.put<any, GoalView>(`/goals/${id}`, data),
  remove: (id: number) => http.delete<any, void>(`/goals/${id}`),
  createMilestone: (goalId: number, data: Record<string, unknown>) =>
    http.post<any, MilestoneView>(`/goals/${goalId}/milestones`, data),
  updateMilestone: (id: number, data: Record<string, unknown>) =>
    http.put<any, MilestoneView>(`/goal-milestones/${id}`, data),
  removeMilestone: (id: number) => http.delete<any, void>(`/goal-milestones/${id}`)
}

export const habitApi = {
  list: (status?: string) =>
    http.get<any, HabitView[]>('/habits', { params: status ? { status } : undefined }),
  create: (data: Record<string, unknown>) => http.post<any, HabitView>('/habits', data),
  update: (id: number, data: Record<string, unknown>) => http.put<any, HabitView>(`/habits/${id}`, data),
  updateStatus: (id: number, status: 'ACTIVE' | 'PAUSED') =>
    http.patch<any, HabitView>(`/habits/${id}/status`, { status }),
  remove: (id: number) => http.delete<any, void>(`/habits/${id}`),
  checkIn: (id: number, date?: string) =>
    http.post<any, HabitView>(`/habits/${id}/check-in`, date ? { date } : {}),
  undoCheckIn: (id: number, date?: string) =>
    http.delete<any, HabitView>(`/habits/${id}/check-in`, { params: date ? { date } : undefined }),
  records: (id: number, start?: string, end?: string) =>
    http.get<any, string[]>(`/habits/${id}/records`, { params: { start, end } })
}

export const journalApi = {
  listByMonth: (month: string) =>
    http.get<any, JournalView[]>('/journals', { params: { month } }),
  getByDate: (date: string) => http.get<any, JournalView | null>(`/journals/${date}`),
  upsertByDate: (date: string, data: Record<string, unknown>) =>
    http.put<any, JournalView>(`/journals/${date}`, data),
  removeByDate: (date: string) => http.delete<any, void>(`/journals/${date}`)
}

export const insightApi = {
  summary: (params: { range: string; start?: string; end?: string }) =>
    http.get<any, InsightSummary>('/insights/summary', { params })
}
