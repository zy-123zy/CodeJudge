<template>
  <div class="leaderboard-page">
      <h1 class="page-title page-header">排行榜</h1>

      <!-- Tabs -->
      <div class="lb-tabs">
        <n-tabs v-model:value="activeTab" type="bar" @update:value="handleTabChange">
          <n-tab-pane name="all" tab="全站排行" />
          <n-tab-pane name="week" tab="周榜" />
          <n-tab-pane name="month" tab="月榜" />
        </n-tabs>
      </div>

      <!-- Rank Table -->
      <div class="card">
        <n-data-table
          :columns="rankColumns"
          :data="rankList"
          :bordered="false"
          :single-line="false"
          :loading="loading"
          v-if="rankList.length > 0"
        />
        <n-empty v-else description="暂无排行数据" />
      </div>

      <!-- Self Rank -->
      <div class="card self-rank-card" v-if="currentSelfRank && userStore.isLoggedIn">
        <h3 class="card-subtitle">我的排名</h3>
        <div class="self-rank-row">
          <span class="self-rank-pos">
            {{ currentSelfRank.rank > 0 ? renderRankIcon(currentSelfRank.rank) : '' }}
            #{{ currentSelfRank.rank > 0 ? currentSelfRank.rank : '未上榜' }}
          </span>
          <span class="self-rank-name">{{ userStore.userInfo.nickname }}</span>
          <span class="self-rank-score">{{ currentSelfRank.score || 0 }} 分</span>
          <span class="self-rank-pct">击败 {{ currentSelfRank.defeatPercent || 0 }}% 用户</span>
        </div>
      </div>
    </div>
</template>

<script setup lang="ts">
import { ref, h, computed, onMounted } from 'vue';
import { NTabs, NTabPane, NDataTable, NAvatar, NEmpty, type DataTableColumn } from 'naive-ui';
import { getAllLeaderboard, getPeriodLeaderboard, getSelfRank } from '@/api/leaderboard';
import { useUserStore } from '@/store/user';

const userStore = useUserStore();

const activeTab = ref('all');
const rankList = ref<any[]>([]);
const selfRank = ref<any>(null);
const loading = ref(false);

const currentSelfRank = computed(() => {
  if (!selfRank.value) return null;
  return selfRank.value[activeTab.value] || null;
});

function renderRankIcon(rank: number) {
  if (rank === 1) return '🥇';
  if (rank === 2) return '🥈';
  if (rank === 3) return '🥉';
  return '';
}

const rankColumns: DataTableColumn[] = [
  {
    title: '排名',
    key: 'rank',
    width: 80,
    render(row: any, index: number) {
      const r = row.rank || (index + 1);
      const icon = renderRankIcon(r);
      return h('span', { style: { fontWeight: r <= 3 ? '700' : '400', fontSize: r <= 3 ? '18px' : '14px' } },
        icon ? `${icon} ${r}` : `${r}`);
    },
  },
  {
    title: '用户',
    key: 'nickname',
    render(row: any) {
      return h('div', { style: { display: 'flex', alignItems: 'center', gap: '8px' } }, [
        h(NAvatar, { src: row.avatarUrl || undefined, size: 32, round: true }, {
          default: () => (row.nickname || 'U').charAt(0),
        }),
        h('span', row.nickname || row.username || ''),
      ]);
    },
  },
  {
    title: '通过数',
    key: 'passCount',
    width: 100,
  },
  {
    title: '得分',
    key: 'score',
    width: 100,
    render(row: any) {
      return row.score || row.passCount || 0;
    },
  },
];

async function loadLeaderboard() {
  loading.value = true;
  try {
    if (activeTab.value === 'all') {
      rankList.value = (await getAllLeaderboard()) || [];
    } else {
      rankList.value = (await getPeriodLeaderboard(activeTab.value as 'week' | 'month')) || [];
    }
    // Add rank indices
    rankList.value = rankList.value.map((item: any, idx: number) => ({ ...item, rank: idx + 1 }));
  } catch {
    rankList.value = [];
  } finally {
    loading.value = false;
  }
}

async function loadSelfRank() {
  if (!userStore.isLoggedIn) return;
  try {
    selfRank.value = await getSelfRank();
  } catch {
    selfRank.value = null;
  }
}

function handleTabChange() {
  loadLeaderboard();
}

onMounted(() => {
  loadLeaderboard();
  loadSelfRank();
});
</script>

<style scoped>
.lb-tabs {
  margin-bottom: 20px;
}

.self-rank-card {
  margin-top: 20px;
}

.card-subtitle {
  font-size: var(--font-size-md);
  font-weight: 600;
  margin-bottom: 14px;
}

.self-rank-row {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 12px 16px;
  background: var(--color-primary-light);
  border: 1px solid var(--color-primary-light);
  border-radius: var(--radius-md);
  font-variant-numeric: tabular-nums;
}

.self-rank-pos {
  font-size: var(--font-size-md);
  font-weight: 600;
  color: var(--color-primary);
}

.self-rank-name {
  flex: 1;
  font-weight: 500;
}

.self-rank-score {
  font-weight: 600;
}

.self-rank-pct {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}
</style>
