<template>
  <div class="plb-page">
      <h1 class="page-title page-header">{{ pageTitle }}</h1>
      <p v-if="keyword" class="plb-result-info">“{{ keyword }}” 相关题单 {{ total }} 个</p>

      <!-- 题单搜索 -->
      <div class="plb-search">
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

      <!-- Category Tabs -->
      <div class="plb-tabs">
        <n-tabs v-model:value="activeType" type="bar" @update:value="handleTypeChange">
          <n-tab-pane name="" tab="全部" />
          <n-tab-pane name="topic" tab="专题" />
          <n-tab-pane name="interview" tab="面试" />
          <n-tab-pane name="sprint" tab="冲刺" />
          <n-tab-pane name="daily" tab="每日" />
        </n-tabs>
      </div>

      <!-- Card Grid -->
      <div class="plb-grid" v-if="problemLists.length > 0">
        <div
          v-for="item in problemLists"
          :key="item.id"
          class="plb-card card"
          @click="$router.push(`/problem-list/${item.id}`)"
        >
          <div class="plb-cover" :style="{ backgroundImage: item.coverUrl ? `url(${item.coverUrl})` : undefined }">
            <span v-if="!item.coverUrl" class="plb-cover-text">{{ item.name?.charAt(0) }}</span>
          </div>
          <div class="plb-card-body">
            <h3 class="plb-name">{{ item.name }}</h3>
            <n-tag :bordered="false" size="tiny" :type="typeTagColor(item.type)">{{ typeLabel(item.type) }}</n-tag>
            <p class="plb-desc">{{ item.description?.slice(0, 80) }}{{ item.description?.length > 80 ? '...' : '' }}</p>
            <div class="plb-footer">
              <span class="plb-count">{{ item.completeCount || 0 }} 人完成</span>
              <n-button
                size="tiny"
                :type="item.isFavorited ? 'warning' : 'default'"
                quaternary
                @click.stop="toggleFavorite(item)"
              >
                {{ item.isFavorited ? '★ 已收藏' : '☆ 收藏' }}
              </n-button>
            </div>
          </div>
        </div>
      </div>
      <n-empty v-else :description="emptyText" />

      <!-- Pagination -->
      <div class="plb-pagination" v-if="total > 0">
        <n-pagination
          :page="currentPage"
          :page-size="pageSize"
          :item-count="total"
          @update:page="handlePageChange"
        />
      </div>
    </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { NTabs, NTabPane, NTag, NButton, NInput, NIcon, NPagination, NEmpty, useMessage } from 'naive-ui';
import { SearchOutline } from '@vicons/ionicons5';
import { get, post, del } from '@/utils/request';
import { searchProblemLists } from '@/api/search';
import { useGlobalSearch } from '@/composables/useGlobalSearch';
import { useUserStore } from '@/store/user';
import { useSearchStore } from '@/store/search';

const message = useMessage();
const userStore = useUserStore();
const route = useRoute();
const router = useRouter();
const searchStore = useSearchStore();
const { search: globalSearch, searching } = useGlobalSearch();

const activeType = ref('');
const problemLists = ref<any[]>([]);
const total = ref(0);
const currentPage = ref(1);
const pageSize = 12;

const keyword = computed(() => {
  const kw = route.query.keyword;
  return typeof kw === 'string' ? kw.trim() : '';
});

const pageTitle = computed(() => (keyword.value ? '题单搜索结果' : '题单列表'));

const searchPlaceholder = computed(() => '搜索题单...');

const emptyText = computed(() =>
  keyword.value ? `未找到与“${keyword.value}”相关的题单` : '暂无题单',
);

function typeTagColor(type: string) {
  const map: Record<string, 'info' | 'success' | 'warning' | 'error'> = {
    topic: 'info', interview: 'warning', sprint: 'success', daily: 'error',
  };
  return map[type] || 'info';
}

function typeLabel(type: string) {
  const map: Record<string, string> = {
    topic: '专题', interview: '面试', sprint: '冲刺', daily: '每日',
  };
  return map[type] || type;
}

async function loadProblemLists() {
  try {
    if (keyword.value) {
      const res = await searchProblemLists({
        keyword: keyword.value,
        type: activeType.value || undefined,
        pageNum: currentPage.value,
        pageSize,
      });
      problemLists.value = res?.list || [];
      total.value = res?.total || 0;
    } else {
      const res = await get<any>('/problem-list', {
        params: {
          page: currentPage.value,
          size: pageSize,
          type: activeType.value || undefined,
        },
      });
      problemLists.value = res?.records || [];
      total.value = res?.total || 0;
    }
  } catch {
    problemLists.value = [];
    total.value = 0;
  }
}

function handleTypeChange(type: string) {
  activeType.value = type;
  currentPage.value = 1;
  loadProblemLists();
}

function handlePageChange(page: number) {
  currentPage.value = page;
  loadProblemLists();
}

function handleSearch() {
  searchStore.mode = 'problem-list';
  globalSearch(searchStore.keyword);
}

function handleSearchClear() {
  searchStore.keyword = '';
  if (route.query.keyword) {
    router.push('/problem-lists');
  }
}

async function toggleFavorite(item: any) {
  if (!userStore.isLoggedIn) {
    message.warning('请先登录');
    return;
  }
  try {
    if (item.isFavorited) {
      await del(`/problem-list/${item.id}/favorite`);
      item.isFavorited = false;
    } else {
      await post(`/problem-list/${item.id}/favorite`);
      item.isFavorited = true;
    }
  } catch (e: any) {
    message.error(e.message || '操作失败');
  }
}

onMounted(() => {
  searchStore.mode = 'problem-list';
  searchStore.keyword = keyword.value;
  loadProblemLists();
});

watch(keyword, () => {
  searchStore.keyword = keyword.value;
  currentPage.value = 1;
  loadProblemLists();
});
</script>

<style scoped>
.plb-search {
  display: flex;
  align-items: center;
  gap: 8px;
  max-width: 480px;
  margin-bottom: 16px;
}

.plb-search .n-input {
  flex: 1;
}

.plb-result-info {
  margin: -8px 0 16px;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.plb-tabs {
  margin-bottom: 20px;
}

.plb-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 20px;
}

.plb-card {
  cursor: pointer;
  padding: 0;
  overflow: hidden;
  transition: transform 0.2s, box-shadow 0.2s;
}

.plb-card:hover {
  transform: translateY(-3px);
}

.plb-cover {
  height: 120px;
  background: var(--color-primary-light);
  display: flex;
  align-items: center;
  justify-content: center;
  background-size: cover;
  background-position: center;
}

.plb-cover-text {
  font-size: 40px;
  font-weight: 700;
  color: var(--color-primary);
}

.plb-card-body {
  padding: 16px;
}

.plb-name {
  font-size: var(--font-size-md);
  font-weight: 600;
  margin-bottom: 6px;
}

.plb-desc {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  margin: 8px 0;
  line-height: 1.5;
}

.plb-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid var(--color-border-light);
}

.plb-count {
  font-size: var(--font-size-xs);
  color: var(--color-text-muted);
}

.plb-pagination {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}
</style>
