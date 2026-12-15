import { createRouter, createWebHistory } from 'vue-router'
import { TOKEN_KEY } from '@/api/http'
import MainLayout from '@/layouts/MainLayout.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true, title: '登录' }
    },
    {
      path: '/register',
      name: 'Register',
      component: () => import('@/views/RegisterView.vue'),
      meta: { public: true, title: '注册' }
    },
    {
      path: '/',
      component: MainLayout,
      redirect: '/dashboard',
      children: [
        { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/DashboardView.vue'), meta: { title: '首页总览' } },
        { path: 'planner/tasks', name: 'Tasks', component: () => import('@/views/TasksView.vue'), meta: { title: '任务规划' } },
        { path: 'planner/calendar', name: 'Calendar', component: () => import('@/views/CalendarView.vue'), meta: { title: '月历视图' } },
        { path: 'planner/focus', name: 'Focus', component: () => import('@/views/FocusView.vue'), meta: { title: '番茄专注' } },
        { path: 'goals', name: 'Goals', component: () => import('@/views/GoalsView.vue'), meta: { title: '目标管理' } },
        { path: 'goals/:id', name: 'GoalDetail', component: () => import('@/views/GoalDetailView.vue'), meta: { title: '目标详情' } },
        { path: 'habits', name: 'Habits', component: () => import('@/views/HabitsView.vue'), meta: { title: '习惯养成' } },
        { path: 'journal', name: 'Journal', component: () => import('@/views/JournalView.vue'), meta: { title: '每日日记' } },
        { path: 'insights', name: 'Insights', component: () => import('@/views/InsightsView.vue'), meta: { title: '数据洞察' } },
        { path: 'profile', name: 'Profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '个人中心' } }
      ]
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
  ]
})

router.beforeEach((to) => {
  const hasToken = Boolean(localStorage.getItem(TOKEN_KEY))
  if (!to.meta.public && !hasToken) {
    return { path: '/login' }
  }
  if ((to.path === '/login' || to.path === '/register') && hasToken) {
    return { path: '/dashboard' }
  }
  document.title = to.meta.title ? `${to.meta.title} · LifeOS` : 'LifeOS'
  return true
})

export default router
