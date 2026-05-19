import { createRouter, createWebHistory } from 'vue-router';
import type { RouteRecordRaw } from 'vue-router';
import { useUserStore } from '@/store/user';

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { requireAuth: false },
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requireAuth: false, layout: false },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { requireAuth: false, layout: false },
  },
  {
    path: '/problems',
    name: 'ProblemList',
    component: () => import('@/views/ProblemList.vue'),
    meta: { requireAuth: false },
  },
  {
    path: '/problem/:id',
    name: 'ProblemDetail',
    component: () => import('@/views/ProblemDetail.vue'),
    meta: { requireAuth: false },
  },
  {
    path: '/problem-lists',
    name: 'ProblemListBrowse',
    component: () => import('@/views/ProblemListBrowse.vue'),
    meta: { requireAuth: false },
  },
  {
    path: '/problem-list/:id',
    name: 'ProblemListDetail',
    component: () => import('@/views/ProblemListDetail.vue'),
    meta: { requireAuth: false },
  },
  {
    path: '/search',
    name: 'Search',
    component: () => import('@/views/ProblemList.vue'),
    meta: { requireAuth: false },
  },
  {
    path: '/leaderboard',
    name: 'Leaderboard',
    component: () => import('@/views/Leaderboard.vue'),
    meta: { requireAuth: false },
  },
  {
    path: '/profile',
    name: 'PersonalCenter',
    component: () => import('@/views/PersonalCenter.vue'),
    meta: { requireAuth: true },
  },
  {
    path: '/admin/problems',
    name: 'AdminProblems',
    component: () => import('@/views/admin/ProblemManage.vue'),
    meta: { requireAuth: true, requireAdmin: true },
  },
  {
    path: '/admin/problem-lists',
    name: 'AdminProblemLists',
    component: () => import('@/views/admin/ProblemListManage.vue'),
    meta: { requireAuth: true, requireAdmin: true },
  },
  {
    path: '/admin/tags',
    name: 'AdminTags',
    component: () => import('@/views/admin/TagManage.vue'),
    meta: { requireAuth: true, requireAdmin: true },
  },
  {
    path: '/admin/users',
    name: 'AdminUsers',
    component: () => import('@/views/admin/UserManage.vue'),
    meta: { requireAuth: true, requireAdmin: true },
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

// ISSUE-003: Navigation guard to enforce route-level auth requirements.
// Pinia store is safe to call here — by the time beforeEach fires at navigation,
// app.use(pinia) has already run in main.ts, so useUserStore() works correctly.
router.beforeEach(async (to, _from, next) => {
  const userStore = useUserStore();

  // 刷新或直达受保护页面时，先用服务端返回的用户信息恢复角色，避免管理员被误判为普通用户
  if (userStore.isLoggedIn && !userStore.userInfo.userId) {
    try {
      await userStore.fetchUserInfo();
    } catch {
      userStore.logout();
    }
  }

  if (to.meta.requireAuth && !userStore.isLoggedIn) {
    next({ path: '/login', query: { redirect: to.fullPath } });
    return;
  }
  if (to.meta.requireAdmin && !userStore.isAdmin) {
    next('/');
    return;
  }
  if (userStore.isAdmin && !to.path.startsWith('/admin')) {
    next('/admin/problems');
    return;
  }
  next();
});

export default router;
