<template>
  <div class="personal-center">
      <h1 class="page-title page-header">个人中心</h1>

      <div class="pc-grid">
        <!-- Profile Card -->
        <div class="card profile-card">
          <div class="profile-header">
            <!-- 头像上传暂未开放（OSS 配置完成后恢复 triggerUpload / handleAvatarChange） -->
            <div class="avatar-wrapper">
              <n-avatar :src="profile.avatarUrl || undefined" :size="80" round>
                {{ profile.nickname?.charAt(0) || 'U' }}
              </n-avatar>
              <!-- <div class="avatar-overlay">更换头像</div> -->
            </div>
            <!-- <input ref="fileInput" type="file" accept="image/*" hidden @change="handleAvatarChange" /> -->
            <div class="profile-info">
              <h3>{{ profile.nickname || '未设置昵称' }}</h3>
              <p class="profile-username">@{{ profile.username }}</p>
              <p class="profile-role">{{ profile.role === 'admin' ? '管理员' : '普通用户' }}</p>
            </div>
          </div>

          <n-form label-placement="top" class="profile-form">
            <n-form-item label="昵称">
              <n-input v-model:value="profile.nickname" placeholder="设置昵称" />
            </n-form-item>
            <n-form-item label="学校">
              <n-input v-model:value="profile.school" placeholder="填写学校" />
            </n-form-item>
            <n-form-item label="个人简介">
              <n-input v-model:value="profile.bio" type="textarea" placeholder="介绍一下自己..." :rows="3" />
            </n-form-item>
            <n-button type="primary" @click="saveProfile" :loading="saving">保存修改</n-button>
          </n-form>
        </div>

        <!-- Stats -->
        <div class="stats-section">
          <div class="card stats-card">
            <h3 class="card-title">刷题统计</h3>
            <div class="stats-row">
              <div class="stat-item">
                <span class="stat-value">{{ stats.passCount }}</span>
                <span class="stat-label">通过数</span>
              </div>
              <div class="stat-item">
                <span class="stat-value">{{ stats.submitCount }}</span>
                <span class="stat-label">提交数</span>
              </div>
              <div class="stat-item">
                <span class="stat-value">{{ stats.acRate?.toFixed(1) || 0 }}%</span>
                <span class="stat-label">AC 率</span>
              </div>
            </div>

            <!-- Difficulty Distribution Bar -->
            <div class="diff-dist" v-if="stats.difficultyDistribution">
              <div class="diff-row" v-for="(count, diff) in stats.difficultyDistribution" :key="diff">
                <span class="diff-label">{{ difficultyLabel(diff as string) }}</span>
                <div class="diff-bar-bg">
                  <div class="diff-bar" :class="diff" :style="{ width: barWidth(count) }"></div>
                </div>
                <span class="diff-count">{{ count }}</span>
              </div>
            </div>
          </div>

          <!-- Submissions Table -->
          <div class="card submissions-card">
            <div class="card-header">
              <h3 class="card-title">做题记录</h3>
              <n-select
                v-model:value="submissionFilter"
                :options="statusOptions"
                size="small"
                style="width: 140px"
                placeholder="全部状态"
                clearable
                @update:value="handleSubFilterChange"
              />
            </div>
            <n-data-table
              :columns="submissionColumns"
              :data="submissions"
              :bordered="false"
              :single-line="false"
              :loading="loadingSubs"
            />
            <div class="pagination-wrap" v-if="submissionTotal > 0">
              <n-pagination
                :page="submissionPage"
                :page-size="20"
                :item-count="submissionTotal"
                @update:page="handleSubPageChange"
              />
            </div>
          </div>
        </div>
      </div>
    </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, h } from 'vue';
import { NAvatar, NForm, NFormItem, NInput, NButton, NDataTable, NSelect, NPagination, NTag, useMessage, type DataTableColumn } from 'naive-ui';
import { getUserInfo, updateUserInfo, getSubmissions, getUserStats } from '@/api/user';
// import { uploadAvatar } from '@/api/user'; // 头像上传暂未开放
import { useUserStore } from '@/store/user';

const message = useMessage();
const userStore = useUserStore();
// const fileInput = ref<HTMLInputElement | null>(null); // 头像上传暂未开放
const saving = ref(false);

const profile = reactive({
  avatarUrl: '',
  nickname: '',
  username: '',
  role: 'user',
  school: '',
  bio: '',
});

const stats = reactive({
  passCount: 0,
  submitCount: 0,
  acRate: 0,
  difficultyDistribution: {} as Record<string, number>,
});

const submissions = ref<any[]>([]);
const submissionTotal = ref(0);
const submissionPage = ref(1);
const submissionFilter = ref<string | null>(null);
const loadingSubs = ref(false);

const statusOptions = [
  { label: '全部', value: '' },
  { label: '通过', value: 'accepted' },
  { label: '答案错误', value: 'wa' },
  { label: '超时', value: 'tle' },
  { label: '编译错误', value: 'ce' },
  { label: '运行错误', value: 're' },
  { label: '内存超限', value: 'mle' },
  { label: '等待中', value: 'pending' },
  { label: '判题中', value: 'running' },
];

const submissionColumns: DataTableColumn[] = [
  {
    title: '题目',
    key: 'problemTitle',
    ellipsis: { tooltip: true },
    render(row: any) {
      return row.problemTitle || row.problemId;
    },
  },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render(row: any) {
      const labels: Record<string, string> = { accepted: '通过', wa: '答案错误', tle: '超时', ce: '编译错误', re: '运行错误', mle: '内存超限', pending: '等待中', running: '判题中' };
      const colors: Record<string, 'success' | 'error' | 'warning' | 'info' | 'default'> = {
        accepted: 'success', wa: 'error', tle: 'warning', ce: 'info', pending: 'default', running: 'info',
      };
      return h(NTag, { bordered: false, size: 'small', type: colors[row.status] || 'default' },
        { default: () => labels[row.status] || row.status });
    },
  },
  { title: '耗时', key: 'timeUsed', width: 70, render(row: any) { return `${row.timeUsed || 0}ms`; } },
  { title: '语言', key: 'language', width: 70 },
];

// 头像上传暂未开放：OSS 配置完成后恢复以下两个函数
// function triggerUpload() {
//   fileInput.value?.click();
// }
//
// async function handleAvatarChange(e: Event) {
//   const target = e.target as HTMLInputElement;
//   const file = target.files?.[0];
//   if (!file) return;
//   try {
//     const url = await uploadAvatar(file);
//     profile.avatarUrl = url;
//     userStore.userInfo.avatarUrl = url;
//     message.success('头像已更新');
//   } catch (e: any) {
//     message.error(e.message || '头像上传失败');
//   }
// }

async function saveProfile() {
  saving.value = true;
  try {
    await updateUserInfo({
      nickname: profile.nickname || undefined,
      school: profile.school || undefined,
      bio: profile.bio || undefined,
    });
    userStore.userInfo.nickname = profile.nickname;
    message.success('保存成功');
  } catch (e: any) {
    message.error(e.message || '保存失败');
  } finally {
    saving.value = false;
  }
}

function handleSubFilterChange() {
  submissionPage.value = 1;
  loadSubmissions(1);
}

async function loadSubmissions(page: number = 1) {
  loadingSubs.value = true;
  try {
    const res = await getSubmissions({
      status: submissionFilter.value || undefined,
      pageNum: page,
      pageSize: 20,
    });
    submissions.value = res.records || [];
    submissionTotal.value = res.total || 0;
    submissionPage.value = page;
  } catch {
    // Silently handle
  } finally {
    loadingSubs.value = false;
  }
}

function handleSubPageChange(page: number) {
  loadSubmissions(page);
}

function difficultyLabel(diff: string) {
  const map: Record<string, string> = { easy: '简单', medium: '中等', hard: '困难' };
  return map[diff] || diff;
}

function barWidth(count: number) {
  const max = Math.max(...Object.values(stats.difficultyDistribution), 1);
  return `${(count / max) * 100}%`;
}

onMounted(async () => {
  try {
    const info = await getUserInfo();
    profile.avatarUrl = info.avatarUrl || '';
    profile.nickname = info.nickname || '';
    profile.username = info.username || '';
    profile.role = info.role || 'user';
  } catch {
    // Silently handle
  }
  try {
    const s = await getUserStats();
    Object.assign(stats, s);
  } catch {
    // Silently handle
  }
  loadSubmissions();
});
</script>
