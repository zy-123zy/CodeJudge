<template>
  <div class="admin-page">
      <h1 class="page-title page-header">题目管理</h1>

      <!-- Toolbar -->
      <div class="admin-toolbar">
        <n-input v-model:value="searchTitle" placeholder="搜索题目标题..." clearable style="width: 240px" @keydown.enter="loadProblems()" />
        <n-select v-model:value="filterDifficulty" :options="diffOptions" placeholder="难度筛选" clearable style="width: 120px" />
        <n-button type="primary" @click="showCreateDialog">新建题目</n-button>
        <n-button @click="loadProblems()">刷新</n-button>
      </div>

      <!-- Table -->
      <div class="card">
        <n-data-table
          :columns="problemColumns"
          :data="problems"
          :loading="loading"
          :bordered="false"
          :single-line="false"
        />
        <div class="admin-pagination" v-if="total > 0">
          <n-pagination :page="page" :page-size="size" :item-count="total" @update:page="handlePageChange" />
        </div>
      </div>

      <!-- Create/Edit Dialog -->
      <n-modal v-model:show="dialogVisible" :title="dialogTitle" preset="card" style="width: 800px" :mask-closable="false">
        <n-form :model="form" label-placement="top">
          <n-form-item label="标题" required>
            <n-input v-model:value="form.title" />
          </n-form-item>
          <n-form-item label="题目描述 (Markdown)" required>
            <n-input v-model:value="form.description" type="textarea" :rows="6" />
          </n-form-item>
          <n-form-item label="输入描述">
            <n-input v-model:value="form.inputDesc" type="textarea" :rows="2" />
          </n-form-item>
          <n-form-item label="输出描述">
            <n-input v-model:value="form.outputDesc" type="textarea" :rows="2" />
          </n-form-item>
          <n-form-item label="提示">
            <n-input v-model:value="form.hint" type="textarea" :rows="2" />
          </n-form-item>
          <n-grid :cols="2" :x-gap="12">
            <n-form-item-gi label="时间限制(ms)">
              <n-input-number v-model:value="form.timeLimit" :min="100" :max="30000" />
            </n-form-item-gi>
            <n-form-item-gi label="内存限制(KB)">
              <n-input-number v-model:value="form.memoryLimit" :min="1024" :max="1048576" />
            </n-form-item-gi>
          </n-grid>
          <n-grid :cols="2" :x-gap="12">
            <n-form-item-gi label="难度">
              <n-select v-model:value="form.difficulty" :options="diffOptions" />
            </n-form-item-gi>
            <n-form-item-gi label="公开/私有">
              <n-switch v-model:value="form.isPublic" :checked-value="1" :unchecked-value="0">
                <template #checked>公开</template>
                <template #unchecked>私有</template>
              </n-switch>
            </n-form-item-gi>
          </n-grid>
          <n-form-item label="标签">
            <n-select
              v-model:value="selectedTagIds"
              multiple
              clearable
              :options="tagOptions"
              placeholder="选择标签（可多选）"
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

      <!-- Test Cases Dialog -->
      <n-modal v-model:show="testCasesVisible" :title="'测试用例 - ' + editingProblem?.title" preset="card" style="width: 700px" :mask-closable="false">
        <div class="tc-toolbar">
          <n-button size="small" @click="showAddTestCase">新增用例</n-button>
          <n-button size="small" @click="loadTestCases">刷新</n-button>
        </div>
        <n-data-table
          :columns="tcColumns"
          :data="testCases"
          :bordered="false"
          :single-line="false"
        />
        <template #footer>
          <n-button @click="testCasesVisible = false">关闭</n-button>
        </template>
      </n-modal>

      <!-- Test Case Add/Edit Dialog -->
      <n-modal v-model:show="tcDialogVisible" title="测试用例" preset="card" style="width: 600px">
        <n-form label-placement="top">
          <n-form-item label="输入数据">
            <n-input v-model:value="tcForm.input" type="textarea" :rows="4" />
          </n-form-item>
          <n-form-item label="预期输出">
            <n-input v-model:value="tcForm.expectedOutput" type="textarea" :rows="4" />
          </n-form-item>
        </n-form>
        <template #footer>
          <div class="dialog-footer">
            <n-button @click="tcDialogVisible = false">取消</n-button>
            <n-button type="primary" :loading="savingTc" @click="handleSaveTestCase">保存</n-button>
          </div>
        </template>
      </n-modal>
    </div>
</template>

<script setup lang="ts">
import { ref, onMounted, h } from 'vue';
import {
  NInput, NSelect, NButton, NDataTable, NTag, NPagination, NModal, NForm, NFormItem, NFormItemGi,
  NGrid, NInputNumber, NSwitch, useMessage, useDialog, type DataTableColumn,
} from 'naive-ui';
import { getProblemList, getProblemById, createProblem, updateProblem, deleteProblem, getTestCases, addTestCase, updateTestCase, deleteTestCase, listTags } from '@/api/problem';

const message = useMessage();
const dialog = useDialog();

const problems = ref<any[]>([]);
const loading = ref(false);
const total = ref(0);
const page = ref(1);
const size = 20;
const searchTitle = ref('');
const filterDifficulty = ref<string | null>(null);

const dialogVisible = ref(false);
const dialogTitle = ref('新建题目');
const editingId = ref<string | null>(null);
const saving = ref(false);

const testCasesVisible = ref(false);
const tcDialogVisible = ref(false);
const editingProblem = ref<any>(null);
const testCases = ref<any[]>([]);
const savingTc = ref(false);
const editingTc = ref<any>(null);

const form = ref({
  title: '',
  description: '',
  inputDesc: '',
  outputDesc: '',
  hint: '',
  timeLimit: 1000,
  memoryLimit: 262144,
  difficulty: 'easy',
  isPublic: 1,
});

const selectedTagIds = ref<string[]>([]);
const tagOptions = ref<any[]>([]);

const tcForm = ref({
  input: '',
  expectedOutput: '',
});

const diffOptions = [
  { label: '简单', value: 'easy' },
  { label: '中等', value: 'medium' },
  { label: '困难', value: 'hard' },
];

const problemColumns: DataTableColumn[] = [
  { title: '标题', key: 'title', ellipsis: { tooltip: true } },
  {
    title: '难度', key: 'difficulty', width: 80,
    render(row: any) {
      const m: Record<string, string> = { easy: '简单', medium: '中等', hard: '困难' };
      const t: Record<string, 'success' | 'warning' | 'error'> = { easy: 'success', medium: 'warning', hard: 'error' };
      return h(NTag, { bordered: false, size: 'small', type: t[row.difficulty] || 'default' }, { default: () => m[row.difficulty] || row.difficulty });
    },
  },
  { title: '通过数', key: 'passCount', width: 80 },
  { title: '提交数', key: 'submitCount', width: 80 },
  {
    title: '操作', key: 'actions', width: 240,
    render(row: any) {
      return h('div', { style: { display: 'flex', gap: '8px' } }, [
        h(NButton, { size: 'tiny', onClick: () => showEditDialog(row) }, { default: () => '编辑' }),
        h(NButton, { size: 'tiny', onClick: () => openTestCases(row) }, { default: () => '测试用例' }),
        h(NButton, { size: 'tiny', type: 'error', onClick: () => handleDelete(row) }, { default: () => '删除' }),
      ]);
    },
  },
];

const tcColumns: DataTableColumn[] = [
  { title: '输入', key: 'input', ellipsis: { tooltip: true }, width: 100 },
  { title: '预期输出', key: 'expectedOutput', ellipsis: { tooltip: true }, width: 100 },
  {
    title: '操作', key: 'actions', width: 100,
    render(row: any) {
      return h('div', { style: { display: 'flex', gap: '4px' } }, [
        h(NButton, { size: 'tiny', onClick: () => showEditTestCase(row) }, { default: () => '编辑' }),
        h(NButton, { size: 'tiny', type: 'error', onClick: () => handleDeleteTestCase(row) }, { default: () => '删除' }),
      ]);
    },
  },
];

async function loadProblems(p: number = page.value) {
  loading.value = true;
  try {
    const res = await getProblemList({
      page: p, size,
      title: searchTitle.value || undefined,
      difficulty: filterDifficulty.value || undefined,
    });
    problems.value = res?.records || [];
    total.value = res?.total || 0;
    page.value = p;
  } catch (e: any) {
    message.error(e?.response?.data?.message || e?.message || '加载题目失败');
    problems.value = [];
  }
  finally { loading.value = false; }
}

async function loadTagOptions() {
  try {
    const grouped = await listTags();
    const flatOptions: { label: string; value: string }[] = [];
    Object.entries(grouped || {}).forEach(([, tags]) => {
      (tags || []).forEach((tag: any) => {
        flatOptions.push({ label: tag.name, value: tag.id });
      });
    });
    tagOptions.value = flatOptions;
  } catch {
    tagOptions.value = [];
  }
}

function showCreateDialog() {
  dialogTitle.value = '新建题目';
  editingId.value = null;
  Object.assign(form.value, {
    title: '', description: '', inputDesc: '', outputDesc: '', hint: '',
    timeLimit: 1000, memoryLimit: 262144, difficulty: 'easy', isPublic: 1,
  });
  selectedTagIds.value = [];
  dialogVisible.value = true;
}

async function showEditDialog(row: any) {
  dialogTitle.value = '编辑题目';
  editingId.value = row.id;
  Object.assign(form.value, {
    title: row.title || '', description: row.description || '', inputDesc: row.inputDesc || '',
    outputDesc: row.outputDesc || '', hint: row.hint || '',
    timeLimit: row.timeLimit || 1000, memoryLimit: row.memoryLimit || 262144,
    difficulty: row.difficulty || 'easy', isPublic: row.isPublic ?? 1,
  });
  selectedTagIds.value = [];
  try {
    const detail = await getProblemById(row.id);
    selectedTagIds.value = (detail?.tags || []).map((tag: any) => tag.id);
  } catch {
    // 标签加载失败不阻塞编辑，可重新选择
  }
  dialogVisible.value = true;
}

async function handleSave() {
  saving.value = true;
  try {
    const data = {
      title: form.value.title,
      description: form.value.description,
      inputDesc: form.value.inputDesc,
      outputDesc: form.value.outputDesc,
      hint: form.value.hint || undefined,
      timeLimit: form.value.timeLimit,
      memoryLimit: form.value.memoryLimit,
      difficulty: form.value.difficulty,
      isPublic: form.value.isPublic,
      tagIds: selectedTagIds.value,
    };

    if (editingId.value) {
      await updateProblem(editingId.value, data);
      message.success('题目已更新');
    } else {
      await createProblem(data);
      message.success('题目已创建');
    }
    dialogVisible.value = false;
    loadProblems();
  } catch (e: any) {
    message.error(e.message || '操作失败');
  } finally { saving.value = false; }
}

async function handleDelete(row: any) {
  dialog.warning({
    title: '确认删除',
    content: `确定要删除题目 "${row.title}" 吗？`,
    positiveText: '确认',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteProblem(row.id);
        message.success('已删除');
        loadProblems();
      } catch (e: any) { message.error(e.message || '删除失败'); }
    },
  });
}

function openTestCases(row: any) {
  editingProblem.value = row;
  testCasesVisible.value = true;
  loadTestCases();
}

async function loadTestCases() {
  try {
    testCases.value = await getTestCases(editingProblem.value.id) || [];
  } catch { testCases.value = []; }
}

function showAddTestCase() {
  editingTc.value = null;
  tcForm.value = { input: '', expectedOutput: '' };
  tcDialogVisible.value = true;
}

function showEditTestCase(row: any) {
  editingTc.value = row;
  tcForm.value = { input: row.input || '', expectedOutput: row.expectedOutput || '' };
  tcDialogVisible.value = true;
}

async function handleSaveTestCase() {
  savingTc.value = true;
  try {
    if (editingTc.value) {
      await updateTestCase(editingTc.value.id, tcForm.value as any);
    } else {
      await addTestCase(editingProblem.value.id, tcForm.value as any);
    }
    message.success('保存成功');
    tcDialogVisible.value = false;
    loadTestCases();
  } catch (e: any) { message.error(e.message || '保存失败'); }
  finally { savingTc.value = false; }
}

async function handleDeleteTestCase(row: any) {
  try {
    await deleteTestCase(row.id);
    message.success('已删除');
    loadTestCases();
  } catch (e: any) { message.error(e.message || '删除失败'); }
}

function handlePageChange(p: number) { loadProblems(p); }

onMounted(() => {
  loadProblems();
  loadTagOptions();
});
</script>

<style scoped>
.admin-page { max-width: 1200px; margin: 0 auto; }
.admin-toolbar { display: flex; gap: 12px; margin-bottom: 16px; align-items: center; flex-wrap: wrap; }
.admin-pagination { display: flex; justify-content: flex-end; margin-top: 16px; }
.dialog-footer { display: flex; gap: 12px; justify-content: flex-end; }
.tc-toolbar { display: flex; gap: 8px; margin-bottom: 12px; }
</style>
