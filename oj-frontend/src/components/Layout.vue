<template>
  <div class="app-layout">
    <header class="app-header">
      <div class="header-left">
        <router-link to="/" class="logo">
          <span class="logo-text">H-OJ</span>
        </router-link>
        <div class="header-search">
          <n-input
            v-model:value="searchKeyword"
            placeholder="搜索题目..."
            clearable
            size="small"
            @keydown.enter="handleSearch"
          >
            <template #prefix>
              <n-icon><SearchOutline /></n-icon>
            </template>
          </n-input>
        </div>
      </div>
      <div class="header-right">
        <n-button text v-if="!userStore.isLoggedIn" @click="$router.push('/login')">
          登录
        </n-button>
        <n-button text v-if="!userStore.isLoggedIn" @click="$router.push('/register')">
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
      <main :class="['app-content', { 'no-sidebar': !showSidebar }]">
        <slot />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, h } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import {
  NInput,
  NIcon,
  NButton,
  NAvatar,
  NDropdown,
  NMenu,
  type MenuOption,
  type DropdownOption,
} from 'naive-ui';
import { SearchOutline } from '@vicons/ionicons5';
import { useUserStore } from '@/store/user';

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();

const searchKeyword = ref('');

const showSidebar = computed(() => {
  const noSidebarRoutes = ['/login', '/register'];
  return !noSidebarRoutes.includes(route.path);
});

const activeMenu = computed(() => {
  const path = route.path;
  if (path.startsWith('/problems') || path.startsWith('/problem/')) return '/problems';
  if (path.startsWith('/problem-lists') || path.startsWith('/problem-list/')) return '/problem-lists';
  if (path.startsWith('/leaderboard')) return '/leaderboard';
  if (path.startsWith('/profile')) return '/profile';
  if (path.startsWith('/admin')) return '/admin/problems';
  return '/';
});

const menuOptions = computed<MenuOption[]>(() => {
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

const userMenuOptions = computed<DropdownOption[]>(() => [
  { label: '个人中心', key: 'profile' },
  { label: '退出登录', key: 'logout' },
]);

function handleMenuSelect(key: string) {
  router.push(key);
}

function handleUserMenu(key: string) {
  if (key === 'profile') {
    router.push('/profile');
  } else if (key === 'logout') {
    userStore.logout();
    router.push('/');
  }
}

function handleSearch() {
  const keyword = searchKeyword.value.trim();
  if (keyword) {
    router.push({ path: '/problems', query: { keyword } });
  }
}
</script>

<style scoped>
.app-layout {
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.app-header {
  height: 56px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  background: var(--color-bg-primary);
  border-bottom: 1px solid var(--color-border);
  position: sticky;
  top: 0;
  z-index: 100;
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
  width: 240px;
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
  width: 200px;
  flex-shrink: 0;
  height: 100%;
  overflow-y: auto;
  border-right: 1px solid var(--color-border);
  background: var(--color-bg-primary);
  padding-top: 16px;
}

.app-content {
  flex: 1;
  min-width: 0;
  padding: 24px;
  overflow-y: auto;
}

.app-content.no-sidebar {
  max-width: 100%;
}
</style>
