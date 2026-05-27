<template>
  <div class="problem-list-page">
      <h1 class="page-title page-header">题目列表</h1>

      <div class="pl-body">
        <!-- Sidebar: Tag Tree -->
        <aside class="pl-sidebar">
          <TagTree v-model="selectedTags" @update:model-value="handleTagChange" />
        </aside>

        <!-- Main -->
        <div class="pl-main">
          <!-- Search & Filters -->
          <div class="pl-toolbar">
            <div class="pl-search">
              <SearchBar v-model="searchKeyword" placeholder="搜索题目..." @search="handleSearch" />
            </div>
            <n-select
              v-model:value="difficultyFilter"
              :options="difficultyOptions"
              placeholder="难度筛选"
              clearable
              size="small"
              style="width: 130px"
              @update:value="handleFilterChange"
            />
          </div>

          <!-- Problem Table -->
          <ProblemTable
            :data="problems"
            :loading="loading"
            @update:sorter="handleSorterChange"
          />

          <!-- Pagination -->
          <div class="pl-pagination" v-if="total > 0">
            <n-pagination
              :page="currentPage"
              :page-size="pageSize"
              :item-count="total"
              @update:page="handlePageChange"
            />
          </div>
        </div>
      </div>
    </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue';
import { useRoute } from 'vue-router';
import { NSelect, NPagination } from 'naive-ui';
import TagTree from '@/components/TagTree.vue';
import SearchBar from '@/components/SearchBar.vue';
import ProblemTable from '@/components/ProblemTable.vue';
import { getProblemList } from '@/api/problem';
import { useSearchStore } from '@/store/search';

const route = useRoute();

const searchStore = useSearchStore();
const searchKeyword = computed({
  get: () => searchStore.keyword,
  set: (value: string) => {
    searchStore.keyword = value;
  },
});
const difficultyFilter = ref<string | null>(null);
const selectedTags = ref<string[]>([]);
const problems = ref<any[]>([]);
const loading = ref(false);
const total = ref(0);
const currentPage = ref(1);
const pageSize = 20;
const orderBy = ref('createTime');
const orderDir = ref('DESC');

const difficultyOptions = [
  { label: '简单', value: 'easy' },
  { label: '中等', value: 'medium' },
  { label: '困难', value: 'hard' },
];

let debounceTimer: number | null = null;

async function loadProblems() {
  loading.value = true;
  try {
    const res = await getProblemList({
      page: currentPage.value,
      size: pageSize,
      title: searchKeyword.value || undefined,
      difficulty: difficultyFilter.value || undefined,
      tagIds: selectedTags.value.length > 0 ? selectedTags.value : undefined,
      orderBy: orderBy.value,
      orderDir: orderDir.value,
    });
    problems.value = res?.records || [];
    total.value = res?.total || 0;
  } catch {
    problems.value = [];
  } finally {
    loading.value = false;
  }
}

function handleSearch(keyword: string) {
  searchKeyword.value = keyword;
  currentPage.value = 1;
  debouncedLoad();
}

function handleTagChange(tags: string[]) {
  selectedTags.value = tags;
  currentPage.value = 1;
  debouncedLoad();
}

function handleFilterChange() {
  currentPage.value = 1;
  debouncedLoad();
}

function handleSorterChange(sorter: { orderBy: string; orderDir: string }) {
  orderBy.value = sorter.orderBy;
  orderDir.value = sorter.orderDir;
  currentPage.value = 1;
  debouncedLoad();
}

function handlePageChange(page: number) {
  currentPage.value = page;
  loadProblems();
}

function debouncedLoad() {
  if (debounceTimer) clearTimeout(debounceTimer);
  debounceTimer = window.setTimeout(loadProblems, 300);
}

onMounted(() => {
  searchKeyword.value = typeof route.query.keyword === 'string' ? route.query.keyword : '';
  loadProblems();
});

watch(() => route.query.keyword, (kw) => {
  searchKeyword.value = typeof kw === 'string' ? kw : '';
});

watch(searchKeyword, () => {
  currentPage.value = 1;
  debouncedLoad();
});
</script>

<style scoped>
.pl-body {
  display: flex;
  gap: 24px;
}

.pl-sidebar {
  width: 200px;
  flex-shrink: 0;
}

.pl-main {
  flex: 1;
}

.pl-toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  align-items: center;
}

.pl-search {
  flex: 1;
}

.pl-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
