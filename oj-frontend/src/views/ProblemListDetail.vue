<template>
  <div class="pld-page" v-if="problemList">
      <!-- Header -->
      <div class="pld-header card">
        <div class="pld-hd-left">
          <div class="pld-cover-sm" :style="{ backgroundImage: problemList.coverUrl ? `url(${problemList.coverUrl})` : undefined }">
            <span v-if="!problemList.coverUrl">{{ problemList.name?.charAt(0) }}</span>
          </div>
          <div class="pld-hd-info">
            <h1 class="pld-hd-name">{{ problemList.name }}</h1>
            <n-tag :bordered="false" size="small" :type="typeColor(problemList.type)">{{ typeLabel(problemList.type) }}</n-tag>
            <p class="pld-hd-desc">{{ problemList.description }}</p>
          </div>
        </div>
        <div class="pld-hd-right">
          <span class="pld-hd-count">{{ problemList.completeCount || 0 }} 人完成</span>
          <n-button
            :type="isFavorited ? 'warning' : 'default'"
            @click="toggleFavorite"
            :disabled="!userStore.isLoggedIn"
          >
            {{ isFavorited ? '★ 已收藏' : '☆ 收藏' }}
          </n-button>
        </div>
      </div>

      <!-- Progress Bar -->
      <div class="pld-progress card" v-if="progress">
        <div class="progress-info">
          <span class="progress-label">完成进度</span>
          <span class="progress-text">{{ progress.passedCount || 0 }} / {{ progress.totalCount || 0 }}</span>
          <n-tag v-if="isCompleted" :bordered="false" size="small" type="success">已完成</n-tag>
        </div>
        <div class="progress-bar-bg">
          <div
            class="progress-bar-fill"
            :style="{
              width: progressPercentage + '%',
            }"
          ></div>
        </div>
        <span class="progress-pct">{{ progressPercentage }}%</span>
      </div>

      <!-- Problem Table -->
      <div class="card">
        <h3 class="card-subtitle">题目列表</h3>
        <n-data-table
          :columns="problemColumns"
          :data="problems"
          :row-key="problemRowKey"
          :bordered="false"
          :single-line="false"
          v-if="problems.length > 0"
        />
        <n-empty v-else description="暂无题目" />
      </div>
    </div>

    <div v-else-if="loading" class="pld-loading">
      <n-spin size="large" />
    </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, h } from 'vue';
import { useRoute } from 'vue-router';
import { NTag, NButton, NDataTable, NEmpty, NSpin, useMessage, type DataTableColumn } from 'naive-ui';
import { get, post, del } from '@/utils/request';
import { useUserStore } from '@/store/user';

const route = useRoute();
const message = useMessage();
const userStore = useUserStore();

const problemList = ref<any>(null);
const problems = ref<any[]>([]);
const progress = ref<any>(null);
const isFavorited = ref(false);
const loading = ref(true);

const progressPercentage = computed(() => {
  if (!progress.value || !progress.value.totalCount || progress.value.totalCount === 0) return 0;
  return Math.round((progress.value.passedCount / progress.value.totalCount) * 100);
});

const isCompleted = computed(() => !!progress.value
  && progress.value.totalCount > 0
  && progress.value.passedCount >= progress.value.totalCount);

function problemRowKey(row: any) {
  return row.problemId || row.id || row.title;
}

function typeColor(type: string) {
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

const problemColumns: DataTableColumn[] = [
  {
    type: 'expand',
    renderExpand: renderProblemExpand,
  },
  {
    title: '状态',
    key: 'hasSolved',
    width: 50,
    render(row: any) {
      return row.hasSolved
        ? h('span', { style: { color: 'var(--color-success)', fontSize: '16px' } }, '✓')
        : h('span', { style: { color: 'var(--color-text-muted)', fontSize: '16px' } }, '○');
    },
  },
  {
    title: '题目',
    key: 'title',
    ellipsis: { tooltip: true },
    render(row: any) {
      return h('a', {
        href: 'javascript:void(0)',
        onClick: (e: Event) => { e.preventDefault(); window.open(`/problem/${row.problemId || row.id}`, '_blank'); },
        style: { color: 'var(--color-primary)' },
      }, row.title || row.problemId);
    },
  },
  {
    title: '难度',
    key: 'difficulty',
    width: 80,
    render(row: any) {
      const labels: Record<string, string> = { easy: '简单', medium: '中等', hard: '困难' };
      const types: Record<string, 'success' | 'warning' | 'error'> = { easy: 'success', medium: 'warning', hard: 'error' };
      return h(NTag, { bordered: false, size: 'small', type: types[row.difficulty] || 'default' },
        { default: () => labels[row.difficulty] || row.difficulty || '-' });
    },
  },
  {
    title: '通过率',
    key: 'passRate',
    width: 90,
    render: renderPassRate,
  },
  {
    title: '提交数',
    key: 'submitCount',
    width: 80,
  },
];

function renderPassRate(row: any) {
  const rate = row.passRate != null
    ? row.passRate
    : row.submitCount > 0
      ? ((row.passCount / row.submitCount) * 100).toFixed(1)
      : 0;
  return `${rate}%`;
}

function renderProblemExpand(row: any) {
  const children: any[] = [];

  if (row.description) {
    children.push(h('div', { class: 'pd-expand-section' }, [
      h('span', { class: 'pd-expand-label' }, '题目描述'),
      h('p', { class: 'pd-expand-text' }, row.description),
    ]));
  }

  if (row.tags && row.tags.length > 0) {
    children.push(h('div', { class: 'pd-expand-tags' }, (row.tags as any[]).map((tag: any) =>
      h(NTag, { bordered: false, size: 'tiny', type: 'info' }, { default: () => tag.name }))));
  }

  if (children.length === 0) {
    return h('div', { class: 'pd-problem-expand' }, '暂无详细信息');
  }
  return h('div', { class: 'pd-problem-expand' }, children);
}

async function toggleFavorite() {
  if (!userStore.isLoggedIn) {
    message.warning('请先登录');
    return;
  }
  try {
    if (isFavorited.value) {
      await del(`/problem-list/${problemList.value.id}/favorite`);
      isFavorited.value = false;
      message.success('已取消收藏');
    } else {
      await post(`/problem-list/${problemList.value.id}/favorite`);
      isFavorited.value = true;
      message.success('已收藏');
    }
  } catch (e: any) {
    message.error(e.message || '操作失败');
  }
}

async function loadDetail() {
  const id = route.params.id as string;
  loading.value = true;
  try {
    const res = await get<any>(`/problem-list/${id}`);
    problemList.value = res?.problemList;
    problems.value = res?.problems || [];
    progress.value = res?.progress;
    isFavorited.value = res?.problemList?.isFavorited || false;
  } catch {
    // Silently handle
  } finally {
    loading.value = false;
  }
}

onMounted(() => {
  loadDetail();
  // 从题目页做题返回时自动刷新进度
  window.addEventListener('focus', loadDetail);
});

onUnmounted(() => {
  window.removeEventListener('focus', loadDetail);
});
</script>

<style scoped>
.pld-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 20px;
}

.pld-hd-left {
  display: flex;
  gap: 16px;
}

.pld-cover-sm {
  width: 80px;
  height: 80px;
  border-radius: var(--radius-md);
  background: var(--color-primary-light);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30px;
  font-weight: 700;
  color: var(--color-primary);
  flex-shrink: 0;
  background-size: cover;
  background-position: center;
}

.pld-hd-info {
  flex: 1;
}

.pld-hd-name {
  font-size: var(--font-size-lg);
  font-weight: 600;
  margin-bottom: 6px;
}

.pld-hd-desc {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  margin-top: 8px;
  line-height: 1.5;
}

.pld-hd-right {
  text-align: right;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: flex-end;
}

.pld-hd-count {
  font-size: var(--font-size-sm);
  color: var(--color-text-muted);
}

.pld-progress {
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.progress-info {
  display: flex;
  gap: 8px;
}

.progress-label {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}

.progress-text {
  font-size: var(--font-size-sm);
  font-weight: 600;
}

.progress-bar-bg {
  flex: 1;
  height: 8px;
  background: var(--color-bg-secondary);
  border-radius: 4px;
  overflow: hidden;
}

.progress-bar-fill {
  height: 100%;
  background: var(--color-primary);
  border-radius: 4px;
  transition: width 0.3s;
}

.progress-pct {
  font-size: var(--font-size-sm);
  font-weight: 600;
  color: var(--color-primary);
  min-width: 40px;
  text-align: right;
}

.card-subtitle {
  font-size: var(--font-size-md);
  font-weight: 600;
  margin-bottom: 12px;
}

.pd-problem-expand {
  padding: 8px 12px;
}

.pd-expand-section {
  margin-bottom: 12px;
}

.pd-expand-label {
  display: block;
  font-size: var(--font-size-sm);
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 4px;
}

.pd-expand-text {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
  margin: 0;
}

.pd-expand-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.pld-loading {
  display: flex;
  justify-content: center;
  padding: 100px;
}
</style>
