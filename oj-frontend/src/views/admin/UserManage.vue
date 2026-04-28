<template>
  <Layout>
    <div class="admin-page">
      <h1 class="page-title page-header">用户管理</h1>

      <div class="admin-toolbar">
        <n-input v-model:value="searchUsername" placeholder="搜索用户名..." clearable style="width: 200px" @keydown.enter="loadUsers" />
        <n-select v-model:value="filterRole" :options="roleOptions" placeholder="角色筛选" clearable style="width: 120px" />
        <n-select v-model:value="filterStatus" :options="statusOptions" placeholder="状态筛选" clearable style="width: 120px" />
        <n-button @click="loadUsers">刷新</n-button>
      </div>

      <div class="card">
        <n-data-table
          :columns="columns"
          :data="users"
          :loading="loading"
          :bordered="false"
          :single-line="false"
        />
        <div class="admin-pagination" v-if="total > 0">
          <n-pagination :page="page" :page-size="size" :item-count="total" @update:page="handlePageChange" />
        </div>
      </div>

      <!-- Detail side panel -->
      <n-drawer v-model:show="detailVisible" :width="400">
        <n-drawer-content title="用户详情" closable>
          <div v-if="selectedUser" class="user-detail">
            <div class="ud-avatar">
              <n-avatar :src="selectedUser.avatarUrl || undefined" :size="64" round>
                {{ (selectedUser.nickname || 'U').charAt(0) }}
              </n-avatar>
            </div>
            <div class="ud-field"><span class="ud-label">用户名</span><span>{{ selectedUser.username }}</span></div>
            <div class="ud-field"><span class="ud-label">昵称</span><span>{{ selectedUser.nickname }}</span></div>
            <div class="ud-field"><span class="ud-label">角色</span><span>{{ selectedUser.role === 'admin' ? '管理员' : '普通用户' }}</span></div>
            <div class="ud-field"><span class="ud-label">状态</span>
              <n-tag :bordered="false" size="small" :type="selectedUser.status === 1 ? 'success' : 'error'">
                {{ selectedUser.status === 1 ? '正常' : '禁用' }}
              </n-tag>
            </div>
            <div class="ud-field"><span class="ud-label">学校</span><span>{{ selectedUser.school || '-' }}</span></div>
            <div class="ud-field"><span class="ud-label">简介</span><span>{{ selectedUser.bio || '-' }}</span></div>
            <div class="ud-field"><span class="ud-label">通过数</span><span>{{ selectedUser.passCount }}</span></div>
            <div class="ud-field"><span class="ud-label">提交数</span><span>{{ selectedUser.submitCount }}</span></div>
            <div class="ud-field"><span class="ud-label">注册时间</span><span>{{ selectedUser.createTime }}</span></div>
          </div>
        </n-drawer-content>
      </n-drawer>
    </div>
  </Layout>
</template>

<script setup lang="ts">
import { ref, onMounted, h } from 'vue';
import {
  NInput, NSelect, NButton, NDataTable, NTag, NPagination, NAvatar,
  NDrawer, NDrawerContent, useMessage, useDialog, type DataTableColumn,
} from 'naive-ui';
import Layout from '@/components/Layout.vue';
import { get, put } from '@/utils/request';

const message = useMessage();
const dialog = useDialog();

const users = ref<any[]>([]);
const loading = ref(false);
const total = ref(0);
const page = ref(1);
const size = 20;
const searchUsername = ref('');
const filterRole = ref<string | null>(null);
const filterStatus = ref<number | null>(null);

const detailVisible = ref(false);
const selectedUser = ref<any>(null);

const roleOptions = [
  { label: '管理员', value: 'admin' },
  { label: '普通用户', value: 'user' },
];

const statusOptions = [
  { label: '正常', value: 1 },
  { label: '禁用', value: 0 },
];

const columns: DataTableColumn[] = [
  { title: '用户名', key: 'username' },
  { title: '昵称', key: 'nickname' },
  {
    title: '角色', key: 'role', width: 80,
    render(row: any) { return row.role === 'admin' ? '管理员' : '用户'; },
  },
  {
    title: '状态', key: 'status', width: 80,
    render(row: any) {
      return h(NTag, { bordered: false, size: 'small', type: row.status === 1 ? 'success' : 'error' },
        { default: () => row.status === 1 ? '正常' : '禁用' });
    },
  },
  { title: '通过数', key: 'passCount', width: 80 },
  {
    title: '操作', key: 'actions', width: 180,
    render(row: any) {
      return h('div', { style: { display: 'flex', gap: '8px' } }, [
        h(NButton, { size: 'tiny', onClick: () => showDetail(row) }, { default: () => '详情' }),
        h(NButton, {
          size: 'tiny',
          type: row.status === 1 ? 'warning' : 'success',
          onClick: () => handleToggleStatus(row),
        }, { default: () => row.status === 1 ? '禁用' : '启用' }),
      ]);
    },
  },
];

async function loadUsers(p: number = page.value) {
  loading.value = true;
  try {
    const res = await get<any>('/admin/users', {
      params: {
        username: searchUsername.value || undefined,
        role: filterRole.value || undefined,
        status: filterStatus.value !== null ? filterStatus.value : undefined,
        pageNum: p,
        pageSize: size,
      },
    });
    users.value = res?.records || [];
    total.value = res?.total || 0;
    page.value = p;
  } catch { users.value = []; }
  finally { loading.value = false; }
}

function showDetail(row: any) {
  selectedUser.value = row;
  detailVisible.value = true;
}

async function handleToggleStatus(row: any) {
  const newStatus = row.status === 1 ? 0 : 1;
  const action = newStatus === 0 ? '禁用' : '启用';
  dialog.warning({
    title: '确认操作',
    content: `确定要${action}用户 "${row.username}" 吗？`,
    positiveText: '确认',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await put(`/admin/users/${row.id}/status?status=${newStatus}`);
        row.status = newStatus;
        message.success(`已${action}`);
      } catch (e: any) { message.error(e.message || '操作失败'); }
    },
  });
}

function handlePageChange(p: number) { loadUsers(p); }

onMounted(() => loadUsers());
</script>

<style scoped>
.admin-page { max-width: 1200px; margin: 0 auto; }
.admin-toolbar { display: flex; gap: 12px; margin-bottom: 16px; align-items: center; }
.admin-pagination { display: flex; justify-content: flex-end; margin-top: 16px; }
.user-detail { padding: 16px 0; }
.ud-avatar { text-align: center; margin-bottom: 20px; }
.ud-field { display: flex; padding: 8px 0; border-bottom: 1px solid var(--color-border-light); }
.ud-label { width: 80px; color: var(--color-text-secondary); font-size: var(--font-size-sm); flex-shrink: 0; }
</style>
