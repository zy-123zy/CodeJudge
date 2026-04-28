<template>
  <Layout>
    <div class="admin-page">
      <h1 class="page-title page-header">标签管理</h1>

      <div class="admin-toolbar">
        <n-button type="primary" @click="showCreateDialog">新建标签</n-button>
      </div>

      <!-- Tags by category -->
      <div class="tag-categories">
        <div class="card" v-for="(tags, category) in groupedTags" :key="category">
          <h3 class="card-subtitle">{{ categoryLabel(category) }} ({{ tags.length }})</h3>
          <div class="tag-list">
            <n-tag
              v-for="tag in tags"
              :key="tag.id"
              :bordered="false"
              type="info"
              closable
              @close="handleDeleteTag(tag)"
            >
              {{ tag.name }}
            </n-tag>
          </div>
        </div>
      </div>

      <!-- Create Dialog -->
      <n-modal v-model:show="dialogVisible" title="新建标签" preset="card" style="width: 400px" :mask-closable="false">
        <n-form :model="form" label-placement="top">
          <n-form-item label="标签名称" required>
            <n-input v-model:value="form.name" placeholder="请输入标签名称" />
          </n-form-item>
          <n-form-item label="分类" required>
            <n-select v-model:value="form.category" :options="categoryOptions" placeholder="选择分类" />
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
  </Layout>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue';
import { NButton, NTag, NModal, NForm, NFormItem, NInput, NSelect, useMessage, useDialog } from 'naive-ui';
import Layout from '@/components/Layout.vue';
import { listTags, createTag, deleteTag } from '@/api/problem';

const message = useMessage();
const dialog = useDialog();

const groupedTags = reactive<Record<string, any[]>>({});
const dialogVisible = ref(false);
const saving = ref(false);

const form = ref({ name: '', category: 'algorithm' });

const categoryOptions = [
  { label: '算法标签', value: 'algorithm' },
  { label: '难度标签', value: 'difficulty' },
  { label: '来源标签', value: 'source' },
];

function categoryLabel(cat: string) {
  const map: Record<string, string> = { algorithm: '算法标签', difficulty: '难度标签', source: '来源标签' };
  return map[cat] || cat;
}

async function loadTags() {
  try {
    const tags = await listTags();
    Object.keys(groupedTags).forEach(k => delete groupedTags[k]);
    Object.assign(groupedTags, tags);
  } catch {}
}

function showCreateDialog() {
  form.value = { name: '', category: 'algorithm' };
  dialogVisible.value = true;
}

async function handleSave() {
  if (!form.value.name.trim()) { message.warning('请输入标签名称'); return; }
  saving.value = true;
  try {
    await createTag(form.value.name, form.value.category);
    message.success('标签已创建');
    dialogVisible.value = false;
    loadTags();
  } catch (e: any) { message.error(e.message || '创建失败'); }
  finally { saving.value = false; }
}

async function handleDeleteTag(tag: any) {
  dialog.warning({
    title: '确认删除',
    content: `确定要删除标签 "${tag.name}" 吗？`,
    positiveText: '确认',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteTag(tag.id);
        message.success('已删除');
        loadTags();
      } catch (e: any) { message.error(e.message || '删除失败'); }
    },
  });
}

onMounted(() => loadTags());
</script>

<style scoped>
.admin-page { max-width: 1000px; margin: 0 auto; }
.admin-toolbar { margin-bottom: 20px; }
.tag-categories { display: flex; flex-direction: column; gap: 16px; }
.card-subtitle { font-size: var(--font-size-md); font-weight: 600; margin-bottom: 12px; }
.tag-list { display: flex; flex-wrap: wrap; gap: 8px; }
.dialog-footer { display: flex; gap: 12px; justify-content: flex-end; }
</style>
