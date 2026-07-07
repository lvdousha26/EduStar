import { createRouter, createWebHistory } from 'vue-router'
import { getAccessToken } from '@/shared/utils/auth'
import { useAuthStore } from '@/stores/auth'

const routes = [
  {
    path: '/admin/login',
    name: 'AdminLogin',
    component: () => import('@/admin/views/login/LoginView.vue'),
    meta: { guest: true, isAdmin: true },
  },
  {
    path: '/admin',
    component: () => import('@/admin/layouts/AdminLayout.vue'),
    meta: { auth: true, roles: ['TEACHER'] },
    children: [
      {
        path: '',
        redirect: '/admin/dashboard',
      },
      {
        path: 'dashboard',
        name: 'AdminDashboard',
        component: () => import('@/admin/views/dashboard/DashboardView.vue'),
        meta: { title: '数据面板' },
      },
      {
        path: 'visualization',
        name: 'AdminVisualization',
        component: () => import('@/admin/views/visualization/VisualizationView.vue'),
        meta: { title: '数据可视化' },
      },
      {
        path: 'users',
        name: 'AdminUsers',
        component: () => import('@/admin/views/users/UsersView.vue'),
        meta: { title: '用户管理' },
      },
      {
        path: 'classes',
        name: 'AdminClasses',
        component: () => import('@/admin/views/classes/ClassesView.vue'),
        meta: { title: '班级管理' },
      },
      {
        path: 'courses',
        name: 'AdminCourses',
        component: () => import('@/admin/views/courses/CoursesView.vue'),
        meta: { title: '课程管理' },
      },
      {
        path: 'questions',
        name: 'AdminQuestions',
        component: () => import('@/admin/views/questions/QuestionsView.vue'),
        meta: { title: '题库管理' },
      },
      {
        path: 'homeworks',
        name: 'AdminHomeworks',
        component: () => import('@/admin/views/homeworks/HomeworksView.vue'),
        meta: { title: '作业管理' },
      },
      {
        path: 'banners',
        name: 'AdminBanners',
        component: () => import('@/admin/views/banners/BannersView.vue'),
        meta: { title: 'Banner管理' },
      },
      {
        path: 'challenges',
        name: 'AdminChallenges',
        component: () => import('@/admin/views/challenges/ChallengesManageView.vue'),
        meta: { title: '闯关题库管理' },
      },
      {
        path: 'announcements',
        name: 'AdminAnnouncements',
        component: () => import('@/admin/views/announcements/AnnouncementsView.vue'),
        meta: { title: '公告管理' },
      },
      {
        path: 'orders',
        name: 'AdminOrders',
        component: () => import('@/admin/views/orders/OrdersView.vue'),
        meta: { title: '订单管理' },
      },
      {
        path: 'forums',
        name: 'AdminForums',
        component: () => import('@/admin/views/forums/ForumsView.vue'),
        meta: { title: '论坛管理' },
      },
    ],
  },
  {
    path: '/student/login',
    name: 'StudentLogin',
    component: () => import('@/student/views/login/LoginView.vue'),
    meta: { guest: true },
  },
  {
    path: '/student/register',
    redirect: '/student/login',
  },
  {
    path: '/student',
    component: () => import('@/student/layouts/StudentLayout.vue'),
    meta: { auth: true, roles: ['STUDENT'] },
    children: [
      {
        path: '',
        redirect: '/student/home',
      },
      {
        path: 'home',
        name: 'StudentHome',
        component: () => import('@/student/views/home/HomeView.vue'),
        meta: { title: '首页' },
      },
      {
        path: 'courses',
        name: 'StudentCourses',
        component: () => import('@/student/views/courses/CoursesView.vue'),
        meta: { title: '课程中心' },
      },
      {
        path: 'course/:id',
        name: 'StudentCourseDetail',
        component: () => import('@/student/views/courses/CourseDetailView.vue'),
        meta: { title: '课程详情' },
      },
      {
        path: 'challenges/:levelId',
        name: 'StudentChallengePlay',
        component: () => import('@/student/views/challenges/ChallengePlayView.vue'),
        meta: { title: '闯关答题' },
      },
      {
        path: 'challenges',
        name: 'StudentChallenges',
        component: () => import('@/student/views/challenges/ChallengesView.vue'),
        meta: { title: '闯关学习' },
      },
      {
        path: 'lab',
        name: 'StudentLab',
        component: () => import('@/student/views/lab/LabView.vue'),
        meta: { title: '算法演示' },
      },
      {
        path: 'oj',
        name: 'StudentOj',
        component: () => import('@/student/views/oj/ProblemListView.vue'),
        meta: { title: '在线评测' },
      },
      {
        path: 'oj/:problemId',
        name: 'StudentOjProblem',
        component: () => import('@/student/views/oj/ProblemDetailView.vue'),
        meta: { title: '在线评测' },
      },
      {
        path: 'messages',
        name: 'StudentMessages',
        component: () => import('@/student/views/messages/MessagesView.vue'),
        meta: { title: '消息中心' },
      },
      {
        path: 'homeworks',
        name: 'StudentHomeworks',
        component: () => import('@/student/views/homeworks/HomeworksView.vue'),
        meta: { title: '我的作业' },
      },
      {
        path: 'grades',
        name: 'StudentGrades',
        component: () => import('@/student/views/grades/GradesView.vue'),
        meta: { title: '我的成绩' },
      },
      {
        path: 'notices',
        name: 'StudentNotices',
        component: () => import('@/student/views/notices/NoticesView.vue'),
        meta: { title: '校园公告' },
      },
      {
        path: 'forum/create',
        name: 'StudentForumCreate',
        component: () => import('@/student/views/forum/ForumCreate.vue'),
        meta: { title: '发布帖子' },
      },
      {
        path: 'forum/:id',
        name: 'StudentForumDetail',
        component: () => import('@/student/views/forum/ForumPostDetail.vue'),
        meta: { title: '帖子详情' },
      },
      {
        path: 'forum',
        name: 'StudentForum',
        component: () => import('@/student/views/forum/ForumView.vue'),
        meta: { title: '学习论坛' },
      },
      {
        path: 'heatmap',
        name: 'StudentHeatmap',
        component: () => import('@/student/views/heatmap/HeatmapView.vue'),
        meta: { title: '学习数据' },
      },
      {
        path: 'orders',
        name: 'StudentOrders',
        component: () => import('@/student/views/orders/OrdersView.vue'),
        meta: { title: '我的订单' },
      },
      {
        path: 'profile',
        name: 'StudentProfile',
        component: () => import('@/student/views/profile/ProfileView.vue'),
        meta: { title: '个人中心' },
      },
      {
        path: 'join-class',
        name: 'StudentJoinClass',
        component: () => import('@/student/views/classes/JoinClassView.vue'),
        meta: { title: '加入班级' },
      },
    ],
  },
  {
    path: '/',
    redirect: '/student/login',
  },
  {
    path: '/admin/:pathMatch(.*)*',
    redirect: '/admin/dashboard',
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/student/home',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach(async (to, from) => {
  const token = getAccessToken()

  // 开发模式：无 token 时自动注入 mock token，跳过登录页
  if (import.meta.env.DEV && !token && to.path !== '/admin/login' && to.path !== '/student/login') {
    const { setAccessToken, setRefreshToken } = await import('@/shared/utils/auth')
    setAccessToken('dev-mock-token')
    setRefreshToken('dev-mock-refresh')
    window.location.reload()
    return
  }

  const isAdminRoute = to.path.startsWith('/admin')
  const isAuthRoute = to.matched.some((r) => r.meta.auth)
  const isGuestRoute = to.matched.some((r) => r.meta.guest)

  if (isAuthRoute && !token) {
    const loginPath = isAdminRoute ? '/admin/login' : '/student/login'
    return `${loginPath}?redirect=${encodeURIComponent(to.fullPath)}`
  }

  if (isGuestRoute && token) {
    return isAdminRoute ? '/admin/dashboard' : '/student/home'
  }

  if (isAuthRoute && token) {
    const auth = useAuthStore()
    if (auth.roles.length === 0) {
      try {
        await auth.fetchUserInfo()
      } catch {
        if (import.meta.env.DEV) {
          const { setAccessToken, setRefreshToken } = await import('@/shared/utils/auth')
          setAccessToken('dev-mock-token')
          setRefreshToken('dev-mock-refresh')
          window.location.reload()
          return
        }
        return isAdminRoute ? '/admin/login' : '/student/login'
      }
    }
    const requiredRoles = to.matched
      .filter((r) => r.meta.roles)
      .flatMap((r) => r.meta.roles)
    if (requiredRoles.length > 0) {
      const hasRole = auth.roles.some((r) => requiredRoles.includes(r.roleCode))
      if (!hasRole) {
        // DEV 模式：角色不足时自动切换到 mock token（拥有所有角色）
        if (import.meta.env.DEV) {
          const { setAccessToken, setRefreshToken } = await import('@/shared/utils/auth')
          setAccessToken('dev-mock-token')
          setRefreshToken('dev-mock-refresh')
          window.location.reload()
          return
        }
        return isAdminRoute ? '/student/home' : '/student/home'
      }
    }
  }

  return true
})

export default router
