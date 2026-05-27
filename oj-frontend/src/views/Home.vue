<template>
  <div class="home-page">
      <!-- Hero / Search -->
      <section class="hero-section">
        <h1 class="hero-title">H-OJ 在线判题平台</h1>
        <p class="hero-desc">提升编程能力，挑战算法极限</p>
        <div class="hero-search">
          <n-radio-group v-model:value="searchStore.mode" size="large" class="search-mode">
            <n-radio-button value="problem">题目</n-radio-button>
            <n-radio-button value="problem-list">题单</n-radio-button>
          </n-radio-group>
          <n-input
            v-model:value="searchKeyword"
            size="large"
            :placeholder="searchPlaceholder"
            clearable
            @keydown.enter="goSearch"
          >
            <template #prefix>
              <n-icon :size="20"><SearchOutline /></n-icon>
            </template>
          </n-input>
          <n-button type="primary" size="large" :loading="searching" @click="goSearch">搜索</n-button>
        </div>
      </section>

      <!-- Hot Problem Lists -->
      <section class="section">
        <div class="section-header">
          <h2 class="section-title">热门题单</h2>
          <router-link to="/problem-lists" class="section-more">查看全部 →</router-link>
        </div>
        <div class="problem-list-grid" v-if="hotProblemLists.length > 0">
          <div
            v-for="item in hotProblemLists"
            :key="item.id"
            class="problem-list-card card"
            @click="$router.push(`/problem-list/${item.id}`)"
          >
            <div class="card-cover" :style="{ backgroundImage: item.coverUrl ? `url(${item.coverUrl})` : undefined }">
              <span v-if="!item.coverUrl" class="card-cover-placeholder">{{ item.name?.charAt(0) }}</span>
            </div>
            <div class="card-body">
              <h3 class="card-name">{{ item.name }}</h3>
              <p class="card-desc">{{ item.description?.slice(0, 60) }}{{ item.description?.length > 60 ? '...' : '' }}</p>
              <div class="card-meta">
                <n-tag :bordered="false" size="small" :type="typeColor(item.type)">{{ typeLabel(item.type) }}</n-tag>
                <span class="card-count">{{ item.completeCount || 0 }} 人完成</span>
              </div>
            </div>
          </div>
        </div>
        <n-empty v-else description="暂无热门题单" />
      </section>

      <!-- Hot Problems Top 10 -->
      <section class="section">
        <div class="section-header">
          <h2 class="section-title">热门题目 Top10</h2>
          <router-link to="/problems" class="section-more">查看全部 →</router-link>
        </div>
        <n-data-table
          :columns="problemColumns"
          :data="hotProblems"
          :bordered="false"
          :single-line="false"
          v-if="hotProblems.length > 0"
        />
        <n-empty v-else description="暂无热门题目" />
      </section>

      <!-- Leaderboard Top 5 Preview -->
      <section class="section">
        <div class="section-header">
          <h2 class="section-title">排行榜预览</h2>
          <router-link to="/leaderboard" class="section-more">查看完整排行 →</router-link>
        </div>
        <n-data-table
          :columns="rankColumns"
          :data="topRankUsers"
          :bordered="false"
          :single-line="false"
          v-if="topRankUsers.length > 0"
        />
        <n-empty v-else description="暂无排行数据" />
      </section>
    </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, h } from 'vue';
import { useRouter } from 'vue-router';
import { NInput, NIcon, NButton, NRadioGroup, NRadioButton, NTag, NDataTable, NEmpty, type DataTableColumn } from 'naive-ui';
import { SearchOutline } from '@vicons/ionicons5';
import { get } from '@/utils/request';
import { useGlobalSearch } from '@/composables/useGlobalSearch';
import { useSearchStore } from '@/store/search';

const router = useRouter();
const searchStore = useSearchStore();
const { search: globalSearch, searching } = useGlobalSearch();
const searchKeyword = ref('');

const searchPlaceholder = computed(() =>
  searchStore.mode === 'problem-list' ? '搜索题单...' : '搜索题目...',
);

const hotProblemLists = ref<any[]>([]);
const hotProblems = ref<any[]>([]);
const topRankUsers = ref<any[]>([]);

function typeColor(type: string) {
  const map: Record<string, 'info' | 'success' | 'warning' | 'error'> = {
    topic: 'info',
    interview: 'warning',
    sprint: 'success',
    daily: 'error',
  };
  return map[type] || 'info';
}

function typeLabel(type: string) {
  const map: Record<string, string> = {
    topic: '专题',
    interview: '面试',
    sprint: '冲刺',
    daily: '每日',
  };
  return map[type] || type;
}

const problemColumns: DataTableColumn[] = [
  {
    title: '题目标题',
    key: 'title',
    ellipsis: { tooltip: true },
    render(row: any) {
      return h('a', {
        href: 'javascript:void(0)',
        onClick: (e: Event) => { e.preventDefault(); router.push(`/problem/${row.id}`); },
        style: { color: 'var(--color-primary)', fontWeight: '500' },
      }, row.title);
    },
  },
  {
    title: '难度',
    key: 'difficulty',
    width: 80,
    render(row: any) {
      const labels: Record<string, string> = { easy: '简单', medium: '中等', hard: '困难' };
      return h(NTag, { bordered: false, size: 'small', type: row.difficulty === 'easy' ? 'success' : row.difficulty === 'medium' ? 'warning' : 'error' }, { default: () => labels[row.difficulty] || row.difficulty });
    },
  },
  {
    title: '通过率',
    key: 'passRate',
    width: 100,
    render(row: any) {
      const rate = row.submitCount > 0 ? ((row.passCount / row.submitCount) * 100).toFixed(1) : '0';
      return `${rate}%`;
    },
  },
];

const rankColumns: DataTableColumn[] = [
  { title: '排名', key: 'rank', width: 60 },
  { title: '用户', key: 'nickname' },
  { title: '通过数', key: 'passCount', width: 80 },
];

function goSearch() {
  globalSearch(searchKeyword.value);
}

onMounted(async () => {
  try {
    const [problemLists, problems, leaderboard] = await Promise.all([
      get<any[]>('/problem-list/hot'),
      get<any>('/problem/list?page=1&size=10&orderBy=submitCount&orderDir=DESC').then((r: any) => r?.records || []),
      get<any[]>('/leaderboard'),
    ]);
    hotProblemLists.value = problemLists || [];
    hotProblems.value = problems || [];
    topRankUsers.value = (leaderboard || []).slice(0, 5);
  } catch {
    // Silently handle errors
  }
});
</script>

<style scoped>
.home-page {
  max-width: 1180px;
  margin: 0 auto;
}

.hero-section {
  text-align: left;
  padding: 36px 0 32px;
}

.hero-title {
  font-size: var(--font-size-display);
  font-weight: 700;
  color: var(--color-text-primary);
  margin-bottom: 10px;
}

.hero-desc {
  max-width: 640px;
  font-size: var(--font-size-md);
  color: var(--color-text-secondary);
  line-height: 1.6;
  margin-bottom: 24px;
}

.hero-search {
  display: flex;
  gap: 12px;
  max-width: 760px;
  margin: 0;
}

.search-mode {
  flex-shrink: 0;
}

.hero-search .n-input {
  flex: 1;
}

.section {
  margin-bottom: 40px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.section-title {
  font-size: var(--font-size-lg);
  font-weight: 650;
}

.section-more {
  font-size: var(--font-size-sm);
  font-weight: 500;
  color: var(--color-primary);
}

.problem-list-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 18px;
}

.problem-list-card {
  cursor: pointer;
  padding: 0;
  overflow: hidden;
  transition: transform 0.2s;
}

.problem-list-card:hover {
  transform: translateY(-2px);
}

.card-cover {
  height: 110px;
  background: var(--color-primary-light);
  display: flex;
  align-items: center;
  justify-content: center;
  background-size: cover;
  background-position: center;
}

.card-cover-placeholder {
  font-size: 36px;
  font-weight: 700;
  color: var(--color-primary);
}

.card-body {
  padding: 16px;
}

.card-name {
  font-size: var(--font-size-md);
  font-weight: 600;
  margin-bottom: 4px;
}

.card-desc {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  line-height: 1.55;
  margin-bottom: 12px;
}

.card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-count {
  font-size: var(--font-size-xs);
  color: var(--color-text-muted);
}
</style>
