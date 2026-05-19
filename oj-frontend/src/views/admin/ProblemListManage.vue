<template>
  <div class="admin-page">
      <h1 class="page-title page-header">题单管理</h1>

      <div class="admin-toolbar">
        <n-input v-model:value="searchName" placeholder="搜索题单名称..." clearable style="width: 240px" @keydown.enter="loadProblemLists()" />
        <n-select v-model:value="filterType" :options="typeOptions" placeholder="类型筛选" clearable style="width: 120px" />
        <n-button type="primary" @click="showCreateDialog">新建题单</n-button>
        <n-button @click="loadProblemLists()">刷新</n-button>
      </div>

      <div class="card">
        <n-data-table
          :columns="columns"
          :data="problemLists"
          :loading="loading"
          :bordered="false"
          :single-line="false"
        />
        <div class="admin-pagination" v-if="total > 0">
          <n-pagination :page="page" :page-size="size" :item-count="total" @update:page="handlePageChange" />
        </div>
      </div>

      <!-- Create/Edit Dialog -->
      <n-modal v-model:show="dialogVisible" :title="dialogTitle" preset="card" style="width: 600px" :mask-closable="false">
        <n-form :model="form" label-placement="top">
          <n-form-item label="题单名称" required>
            <n-input v-model:value="form.name" />
          </n-form-item>
          <n-form-item label="描述">
            <n-input v-model:value="form.description" type="textarea" :rows="3" />
          </n-form-item>
          <n-form-item label="封面图 URL">
            <n-input v-model:value="form.coverUrl" placeholder="输入封面图URL" />
          </n-form-item>
          <n-form-item label="类型">
            <n-select v-model:value="form.type" :options="typeOptions" />
          </n-form-item>
          <n-form-item label="题目列表">
            <n-select
              v-model:value="selectedProblemIds"
              multiple
              filterable
              :options="problemOptions"
              :loading="problemLoading"
              placeholder="选择要加入题单的题目"
            />
          </n-form-item>
        </n-form>
        <template #footer>
          <div class="dialog-footer">
            <n-button @click="dialogVisible = false">取消</n-button>
            <n-button type="primary" :loading="saving" @click="handleSave">保存</n-button>
          </div>
        </template>
      </n-modal>
    </div>
</template>

<script setup lang="ts">
import { ref, onMounted, h } from 'vue';
import {
  NInput, NSelect, NButton, NDataTable, NTag, NModal, NForm, NFormItem,
  NPagination, useMessage, useDialog, type DataTableColumn,
} from 'naive-ui';
import { get, post, put, del } from '@/utils/request';
import { getProblemList } from '@/api/problem';

const message = useMessage();
const dialog = useDialog();

const problemLists = ref<any[]>([]);
const loading = ref(false);
const total = ref(0);
const page = ref(1);
const size = 20;
const searchName = ref('');
const filterType = ref<string | null>(null);

const dialogVisible = ref(false);
const dialogTitle = ref('新建题单');
const editingId = ref<string | null>(null);
const saving = ref(false);

const form = ref({
  name: '',
  description: '',
  coverUrl: '',
  type: 'topic',
});

const problemOptions = ref<{ label: string; value: string }[]>([]);
const problemLoading = ref(false);
const selectedProblemIds = ref<string[]>([]);

const typeOptions = [
  { label: '专题', value: 'topic' },
  { label: '面试', value: 'interview' },
  { label: '冲刺', value: 'sprint' },
  { label: '每日', value: 'daily' },
];

const columns: DataTableColumn[] = [
  { title: '名称', key: 'name', ellipsis: { tooltip: true } },
  {
    title: '类型', key: 'type', width: 80,
    render(row: any) {
      const labels: Record<string, string> = { topic: '专题', interview: '面试', sprint: '冲刺', daily: '每日' };
      return h(NTag, { bordered: false, size: 'small' }, { default: () => labels[row.type] || row.type });
    },
  },
  { title: '题目数', key: 'problemCount', width: 80 },
  { title: '完成数', key: 'completeCount', width: 80 },
  {
    title: '操作', key: 'actions', width: 160,
    render(row: any) {
      return h('div', { style: { display: 'flex', gap: '8px' } }, [
        h(NButton, { size: 'tiny', onClick: () => showEditDialog(row) }, { default: () => '编辑' }),
        h(NButton, { size: 'tiny', type: 'error', onClick: () => handleDelete(row) }, { default: () => '删除' }),
      ]);
    },
  },
];

async function loadProblemLists(p: number = page.value) {
  loading.value = true;
  try {
    const res = await get<any>('/problem-list', {
      params: { page: p, size, type: filterType.value || undefined },
    });
    problemLists.value = res?.records || [];
    total.value = res?.total || 0;
    page.value = p;
  } catch { problemLists.value = []; }
  finally { loading.value = false; }
}

async function loadProblemOptions() {
  problemLoading.value = true;
  const options: { label: string; value: string }[] = [];
  try {
    for (let p = 1; p <= 10; p++) {
      const res = await getProblemList({ page: p, size: 100, orderBy: 'createTime', orderDir: 'DESC' });
      const records = res?.records || [];
      records.forEach((item: any) => {
        options.push({ label: item.title, value: item.id });
      });
      if (records.length < 100) break;
    }
    problemOptions.value = options;
  } catch {
    problemOptions.value = [];
  } finally {
    problemLoading.value = false;
  }
}

function showCreateDialog() {
  dialogTitle.value = '新建题单';
  editingId.value = null;
  Object.assign(form.value, { name: '', description: '', coverUrl: '', type: 'topic' });
  selectedProblemIds.value = [];
  dialogVisible.value = true;
}

async function showEditDialog(row: any) {
  dialogTitle.value = '编辑题单';
  editingId.value = row.id;
  Object.assign(form.value, {
    name: row.name || '',
    description: row.description || '',
    coverUrl: row.coverUrl || '',
    type: row.type || 'topic',
  });
  selectedProblemIds.value = [];
  try {
    const res = await get<any>(`/problem-list/${row.id}`);
    selectedProblemIds.value = (res?.problems || []).map((item: any) => item.problemId);
  } catch {
    selectedProblemIds.value = [];
  }
  dialogVisible.value = true;
}

async function handleSave() {
  saving.value = true;
  try {
    const data = {
      name: form.value.name,
      description: form.value.description,
      coverUrl: form.value.coverUrl,
      type: form.value.type,
      items: selectedProblemIds.value.map((problemId, index) => ({ problemId, sortOrder: index })),
    };
    if (editingId.value) {
      await put(`/problem-list/${editingId.value}`, data);
      message.success(`题单已更新，共 ${selectedProblemIds.value.length} 道题`);
    } else {
      await post('/problem-list', data);
      message.success(`题单已创建，共 ${selectedProblemIds.value.length} 道题`);
    }
    dialogVisible.value = false;
    loadProblemLists();
  } catch (e: any) { message.error(e.message || '操作失败'); }
  finally { saving.value = false; }
}

async function handleDelete(row: any) {
  dialog.warning({
    title: '确认删除',
    content: `确定要删除题单 "${row.name}" 吗？`,
    positiveText: '确认',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await del(`/problem-list/${row.id}`);
        message.success('已删除');
        loadProblemLists();
      } catch (e: any) { message.error(e.message || '删除失败'); }
    },
  });
}

function handlePageChange(p: number) { loadProblemLists(p); }

onMounted(() => {
  loadProblemLists();
  loadProblemOptions();
});
</script>

<style scoped>
.admin-page { max-width: 1200px; margin: 0 auto; }
.admin-toolbar { display: flex; gap: 12px; margin-bottom: 16px; align-items: center; }
.admin-pagination { display: flex; justify-content: flex-end; margin-top: 16px; }
.dialog-footer { display: flex; gap: 12px; justify-content: flex-end; }
</style>
