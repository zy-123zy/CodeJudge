<template>
  <div class="personal-center">
      <h1 class="page-title page-header">个人中心</h1>

      <div class="pc-grid">
        <!-- Profile Card -->
        <div class="card profile-card">
          <div class="profile-cover"></div>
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

          <div v-if="!editingProfile" class="profile-display">
            <div class="profile-line">
              <n-icon><SchoolOutline /></n-icon>
              <span>{{ profile.school || '未填写学校' }}</span>
            </div>
            <div class="profile-line bio">
              <n-icon><CreateOutline /></n-icon>
              <p>{{ profile.bio || '未填写个人简介' }}</p>
            </div>
            <n-button secondary type="primary" @click="editingProfile = true">修改信息</n-button>
          </div>

          <n-form v-else label-placement="top" class="profile-form">
            <n-form-item label="昵称">
              <n-input v-model:value="profile.nickname" placeholder="设置昵称">
                <template #prefix><n-icon><PersonCircleOutline /></n-icon></template>
              </n-input>
            </n-form-item>
            <n-form-item label="学校">
              <n-input v-model:value="profile.school" placeholder="填写学校">
                <template #prefix><n-icon><SchoolOutline /></n-icon></template>
              </n-input>
            </n-form-item>
            <n-form-item label="个人简介">
              <n-input v-model:value="profile.bio" type="textarea" placeholder="介绍一下自己..." :rows="3">
                <template #prefix><n-icon><CreateOutline /></n-icon></template>
              </n-input>
            </n-form-item>
            <div class="form-actions">
              <n-button @click="editingProfile = false">取消</n-button>
              <n-button type="primary" @click="saveProfile" :loading="saving">保存修改</n-button>
            </div>
          </n-form>
        </div>

        <!-- Stats -->
        <div class="stats-section">
          <div class="card stats-card">
            <h3 class="card-title">刷题统计</h3>
            <div class="stats-row">
              <div class="stat-item">
                <div class="stat-icon">
                  <n-icon><CheckmarkCircleOutline /></n-icon>
                </div>
                <div class="stat-meta">
                  <span class="stat-value">{{ stats.passCount }}</span>
                  <span class="stat-label">通过数</span>
                </div>
              </div>
              <div class="stat-item">
                <div class="stat-icon">
                  <n-icon><DocumentTextOutline /></n-icon>
                </div>
                <div class="stat-meta">
                  <span class="stat-value">{{ stats.submitCount }}</span>
                  <span class="stat-label">提交数</span>
                </div>
              </div>
              <div class="stat-item">
                <div class="stat-icon">
                  <n-icon><StatsChartOutline /></n-icon>
                </div>
                <div class="stat-meta">
                  <span class="stat-value">{{ stats.acRate?.toFixed(1) || 0 }}%</span>
                  <span class="stat-label">AC 率</span>
                </div>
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
              v-if="submissions.length > 0 || loadingSubs"
            />
            <n-empty v-else description="暂无做题记录" class="sub-empty" />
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
import { NAvatar, NForm, NFormItem, NInput, NButton, NDataTable, NSelect, NPagination, NTag, NEmpty, NIcon, useMessage, type DataTableColumn } from 'naive-ui';
import {
  CheckmarkCircleOutline,
  DocumentTextOutline,
  StatsChartOutline,
  PersonCircleOutline,
  SchoolOutline,
  CreateOutline,
} from '@vicons/ionicons5';
import { getUserInfo, updateUserInfo, getSubmissions, getUserStats } from '@/api/user';
// import { uploadAvatar } from '@/api/user'; // 头像上传暂未开放
import { useUserStore } from '@/store/user';

const message = useMessage();
const userStore = useUserStore();
// const fileInput = ref<HTMLInputElement | null>(null); // 头像上传暂未开放
const saving = ref(false);
const editingProfile = ref(false);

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
    userStore.userInfo.school = profile.school;
    userStore.userInfo.bio = profile.bio;
    editingProfile.value = false;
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
    profile.school = info.school || '';
    profile.bio = info.bio || '';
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

<style scoped>
.personal-center {
  max-width: 1180px;
  margin: 0 auto;
}

.pc-grid {
  display: grid;
  grid-template-columns: 340px minmax(0, 1fr);
  gap: 22px;
  align-items: start;
}

.profile-card {
  padding: 0;
  overflow: hidden;
  position: sticky;
  top: 0;
}

.profile-cover {
  position: relative;
  height: 92px;
  background: linear-gradient(135deg, #0f766e 0%, #134e4a 100%);
}

.profile-cover::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.09) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.09) 1px, transparent 1px);
  background-size: 24px 24px;
}

.profile-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 0 22px 18px;
  margin-top: -34px;
}

.profile-header :deep(.n-avatar) {
  border: 3px solid var(--color-bg-primary);
  box-shadow: var(--shadow-md);
}

.profile-info {
  min-width: 0;
}

.profile-info h3 {
  font-size: var(--font-size-lg);
  font-weight: 650;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-username {
  margin-top: 2px;
  font-size: var(--font-size-sm);
  color: var(--color-text-muted);
}

.profile-role {
  display: inline-block;
  margin-top: 6px;
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  background: var(--color-primary-light);
  color: var(--color-primary);
  font-size: var(--font-size-xs);
  font-weight: 600;
}

.profile-form {
  padding: 18px 22px 22px;
  border-top: 1px solid var(--color-border-light);
}

.profile-display {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 18px 22px 22px;
  border-top: 1px solid var(--color-border-light);
}

.profile-line {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
  line-height: 1.55;
}

.profile-line .n-icon {
  margin-top: 2px;
  color: var(--color-primary);
  flex-shrink: 0;
}

.profile-line p {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
}

.profile-empty {
  color: var(--color-text-muted);
}

.profile-display .n-button {
  align-self: flex-start;
  margin-top: 4px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.stats-section {
  display: flex;
  flex-direction: column;
  gap: 22px;
  min-width: 0;
}

.card-title {
  font-size: var(--font-size-md);
  font-weight: 650;
  color: var(--color-text-primary);
}

.stats-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin: 16px 0 22px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px;
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
}

.stat-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: var(--radius-md);
  background: var(--color-primary-light);
  color: var(--color-primary);
  font-size: 20px;
}

.stat-meta {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.stat-value {
  font-family: var(--font-family-mono);
  font-size: var(--font-size-xl);
  font-weight: 700;
  color: var(--color-text-primary);
  font-variant-numeric: tabular-nums;
}

.stat-label {
  font-size: var(--font-size-xs);
  color: var(--color-text-secondary);
}

.diff-dist {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.diff-row {
  display: grid;
  grid-template-columns: 64px minmax(0, 1fr) 36px;
  align-items: center;
  gap: 10px;
}

.diff-label {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}

.diff-bar-bg {
  height: 8px;
  border-radius: 999px;
  background: var(--color-bg-secondary);
  overflow: hidden;
}

.diff-bar {
  height: 100%;
  border-radius: 999px;
  transition: width 0.3s ease;
}

.diff-bar.easy {
  background: var(--color-success);
}

.diff-bar.medium {
  background: var(--color-warning);
}

.diff-bar.hard {
  background: var(--color-danger);
}

.diff-count {
  font-family: var(--font-family-mono);
  font-size: var(--font-size-sm);
  font-weight: 600;
  color: var(--color-text-primary);
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.submissions-card {
  min-width: 0;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.sub-empty {
  padding: 36px 0;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

@media (max-width: 900px) {
  .pc-grid {
    grid-template-columns: 1fr;
  }

  .profile-card {
    position: static;
  }

  .stats-row {
    grid-template-columns: 1fr;
  }

  .diff-row {
    grid-template-columns: 56px minmax(0, 1fr) 32px;
  }
}
</style>
