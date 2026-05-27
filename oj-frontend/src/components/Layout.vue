<template>
  <div class="app-layout">
    <a href="#main-content" class="skip-link">跳到主要内容</a>
    <header class="app-header">
      <div class="header-left">
        <router-link :to="userStore.isAdmin ? '/admin/problems' : '/'" class="logo">
          <span class="logo-text">H-OJ</span>
        </router-link>
        <div v-if="!userStore.isAdmin" class="header-search">
          <n-radio-group v-model:value="searchStore.mode" size="small" class="search-mode">
            <n-radio-button value="problem">题目</n-radio-button>
            <n-radio-button value="problem-list">题单</n-radio-button>
          </n-radio-group>
          <n-input
            v-model:value="searchStore.keyword"
            :placeholder="searchPlaceholder"
            clearable
            size="small"
            @keydown.enter="handleSearch"
            @clear="handleSearchClear"
          >
            <template #prefix>
              <n-icon><SearchOutline /></n-icon>
            </template>
          </n-input>
          <n-button
            quaternary
            circle
            size="small"
            aria-label="搜索"
            title="搜索"
            :loading="searching"
            @click="handleSearch"
          >
            <n-icon><SearchOutline /></n-icon>
          </n-button>
        </div>
      </div>
      <div class="header-right">
        <n-button text v-if="!userStore.isLoggedIn && !userStore.isAdmin" @click="$router.push('/login')">
          登录
        </n-button>
        <n-button text v-if="!userStore.isLoggedIn && !userStore.isAdmin" @click="$router.push('/register')">
          注册
        </n-button>

        <n-dropdown v-if="userStore.isLoggedIn" trigger="hover" :options="userMenuOptions" @select="handleUserMenu">
          <div class="user-avatar-area">
            <n-avatar
              :src="userStore.userInfo.avatarUrl || undefined"
              :size="32"
              round
            >
              {{ userStore.userInfo.nickname?.charAt(0) || 'U' }}
            </n-avatar>
            <span class="user-nickname">{{ userStore.userInfo.nickname }}</span>
          </div>
        </n-dropdown>

        <n-button
          v-if="userStore.isAdmin"
          text
          type="warning"
          @click="$router.push('/admin/problems')"
        >
          管理后台
        </n-button>
      </div>
    </header>

    <div class="app-body">
      <aside v-if="showSidebar" class="app-sidebar">
        <n-menu
          :value="activeMenu"
          :options="menuOptions"
          @update:value="handleMenuSelect"
        />
      </aside>
      <main :class="['app-content', { 'no-sidebar': !showSidebar }]" id="main-content">
        <slot />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, h, onMounted, watch } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import {
  NInput,
  NIcon,
  NButton,
  NRadioGroup,
  NRadioButton,
  NAvatar,
  NDropdown,
  NMenu,
  type MenuOption,
  type DropdownOption,
} from 'naive-ui';
import { SearchOutline } from '@vicons/ionicons5';
import { useUserStore } from '@/store/user';
import { useSearchStore } from '@/store/search';
import { useGlobalSearch } from '@/composables/useGlobalSearch';
import { logout as logoutApi } from '@/api/user';

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();

const searchStore = useSearchStore();
const { search: globalSearch, searching } = useGlobalSearch();

const searchPlaceholder = computed(() =>
  searchStore.mode === 'problem-list' ? '搜索题单...' : '搜索题目...',
);

const problemContextPaths = ['/problems', '/search', '/problem/', '/problem-lists', '/problem-list/'];

// 离开题目/题单/搜索相关页面（包括进入详情页）时清空搜索栏
watch(
  () => route.path,
  (toPath, fromPath) => {
    const isProblemContext = (path: string) =>
      problemContextPaths.some((prefix) => path.startsWith(prefix));
    if (isProblemContext(fromPath) && fromPath !== toPath) {
      searchStore.keyword = '';
    }
  },
);

const showSidebar = computed(() => {
  const noSidebarRoutes = ['/login', '/register'];
  return !noSidebarRoutes.includes(route.path);
});

const activeMenu = computed(() => {
  const path = route.path;
  if (path.startsWith('/admin')) return path;
  if (path.startsWith('/problems') || path.startsWith('/problem/')) return '/problems';
  if (path.startsWith('/problem-lists') || path.startsWith('/problem-list/')) return '/problem-lists';
  if (path.startsWith('/leaderboard')) return '/leaderboard';
  if (path.startsWith('/profile')) return '/profile';
  return '/';
});

const menuOptions = computed<MenuOption[]>(() => {
  if (userStore.isAdmin) {
    return [
      { label: '题目管理', key: '/admin/problems' },
      { label: '题单管理', key: '/admin/problem-lists' },
      { label: '标签管理', key: '/admin/tags' },
      { label: '用户管理', key: '/admin/users' },
    ];
  }

  const items: MenuOption[] = [
    { label: '首页', key: '/' },
    { label: '题目', key: '/problems' },
    { label: '题单', key: '/problem-lists' },
    { label: '排行榜', key: '/leaderboard' },
  ];
  if (userStore.isLoggedIn) {
    items.push({ label: '个人中心', key: '/profile' });
  }
  return items;
});

function renderIcon(icon: any) {
  return () => h(NIcon, null, { default: () => h(icon) });
}

const userMenuOptions = computed<DropdownOption[]>(() => {
  const items: DropdownOption[] = [];
  if (!userStore.isAdmin) {
    items.push({ label: '个人中心', key: 'profile' });
  }
  items.push({ label: '退出登录', key: 'logout' });
  return items;
});

function handleMenuSelect(key: string) {
  router.push(key);
}

function handleUserMenu(key: string) {
  if (key === 'profile') {
    router.push('/profile');
  } else if (key === 'logout') {
    // 先通知服务端作废 JWT session，再清理本地状态；网络失败也允许本地退出
    logoutApi().catch(() => {});
    userStore.logout();
    router.push('/');
  }
}

function handleSearch() {
  globalSearch(searchStore.keyword);
}

function handleSearchClear() {
  searchStore.keyword = '';
  if (route.path === '/problems' || route.path === '/search') {
    router.push('/problems');
  } else if (route.path === '/problem-lists') {
    router.push('/problem-lists');
  }
}

onMounted(async () => {
  if (!userStore.isLoggedIn || userStore.userInfo.userId) return;
  try {
    await userStore.fetchUserInfo();
  } catch {
    // Keep current local user info if the refresh request fails
  }
});
</script>

<style scoped>
.app-layout {
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.app-header {
  height: 60px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--color-border);
  position: sticky;
  top: 0;
  z-index: 100;
  box-shadow: var(--shadow-sm);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.logo {
  text-decoration: none;
}

.logo-text {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-primary);
  letter-spacing: 1px;
}

.header-search {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 420px;
}

.search-mode {
  flex-shrink: 0;
}

.header-search .n-input {
  flex: 1;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-avatar-area {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 6px;
}

.user-avatar-area:hover {
  background: var(--color-bg-hover);
}

.user-nickname {
  font-size: 14px;
  color: var(--color-text-primary);
}

.app-body {
  display: flex;
  flex: 1;
  min-height: 0;
}

.app-sidebar {
  width: 220px;
  flex-shrink: 0;
  height: 100%;
  overflow-y: auto;
  border-right: 1px solid var(--color-border);
  background: var(--color-bg-primary);
  padding: 14px 10px 20px;
}

.app-content {
  flex: 1;
  min-width: 0;
  width: 100%;
  max-width: 1280px;
  margin: 0 auto;
  padding: 28px 32px 48px;
  overflow-y: auto;
}

.app-content.no-sidebar {
  max-width: 100%;
}
</style>
