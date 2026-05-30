<template>
  <div class="problem-detail-page" v-if="problem">
      <div class="pd-body">
        <!-- Left: Problem description (Markdown) -->
        <div class="pd-left">
          <div class="pd-header">
            <h1 class="pd-title">{{ problem.title }}</h1>
            <div class="pd-tags">
              <n-tag :bordered="false" :type="difficultyType" size="small">{{ difficultyLabel }}</n-tag>
              <template v-if="problem.tags && problem.tags.length > 0">
                <n-tag v-for="tag in problem.tags" :key="tag.id" size="tiny" :bordered="false" type="info">
                  {{ tag.name }}
                </n-tag>
              </template>
            </div>
            <div class="pd-stats">
              <div class="pd-stat">
                <span class="pd-stat-label">通过率</span>
                <span class="pd-stat-value">{{ passRate }}%</span>
              </div>
              <div class="pd-stat">
                <span class="pd-stat-label">通过数</span>
                <span class="pd-stat-value">{{ problem.passCount || 0 }}</span>
              </div>
              <div class="pd-stat">
                <span class="pd-stat-label">提交数</span>
                <span class="pd-stat-value">{{ problem.submitCount || 0 }}</span>
              </div>
              <div class="pd-stat">
                <span class="pd-stat-label">时间限制</span>
                <span class="pd-stat-value">{{ problem.timeLimit }} ms</span>
              </div>
              <div class="pd-stat">
                <span class="pd-stat-label">内存限制</span>
                <span class="pd-stat-value">{{ memoryLimitLabel }}</span>
              </div>
            </div>
          </div>

          <div class="pd-content markdown-body">
            <h2>题目描述</h2>
            <div v-html="renderedDescription"></div>

            <h2 v-if="problem.inputDesc">输入描述</h2>
            <div v-if="problem.inputDesc" v-html="renderMarkdown(problem.inputDesc)"></div>

            <h2 v-if="problem.outputDesc">输出描述</h2>
            <div v-if="problem.outputDesc" v-html="renderMarkdown(problem.outputDesc)"></div>

            <div v-if="problem.hint" class="pd-hint">
              <h2>提示</h2>
              <div v-html="renderMarkdown(problem.hint)"></div>
            </div>
          </div>

          <div v-if="recentSubmissions.length > 0" class="pd-submissions card">
            <h2 class="pd-sub-title">最近提交</h2>
            <n-data-table
              :columns="submissionColumns"
              :data="recentSubmissions"
              :bordered="false"
              :single-line="false"
              size="small"
            />
          </div>
        </div>

        <!-- Right: Code Editor + Submit -->
        <div class="pd-right">
          <div class="editor-card">
            <div class="editor-toolbar">
              <n-select
                v-model:value="language"
                :options="languageOptions"
                size="small"
                style="width: 120px"
              />
              <n-button type="primary" @click="handleSubmit" :loading="submitting">
                提交代码
              </n-button>
            </div>
            <MonacoEditor v-model="code" :language="language" height="640px" />
          </div>

          <!-- Judge Result Panel -->
          <JudgeResultPanel :result="judgeResult" />
        </div>
      </div>
    </div>

    <div v-else-if="loading" class="pd-loading">
      <n-spin size="large" />
    </div>
</template>

<script setup lang="ts">
import { ref, computed, h, onMounted, onBeforeUnmount } from 'vue';
import { useRoute } from 'vue-router';
import { NTag, NSelect, NButton, NSpin, NDataTable, useMessage, type DataTableColumn } from 'naive-ui';
import MarkdownIt from 'markdown-it';
import DOMPurify from 'dompurify';
import MonacoEditor from '@/components/MonacoEditor.vue';
import JudgeResultPanel from '@/components/JudgeResultPanel.vue';
import { getProblemById, getProblemDetail } from '@/api/problem';
import { post } from '@/utils/request';
import { useUserStore } from '@/store/user';
import { createJudgeWebSocket } from '@/utils/websocket';

const route = useRoute();
const message = useMessage();
const userStore = useUserStore();

const md = new MarkdownIt({ breaks: true, html: false });

const problem = ref<any>(null);
const loading = ref(true);
const code = ref('');
const language = ref('java');
const submitting = ref(false);
const judgeResult = ref<any>(null);

const languageOptions = [
  { label: 'Java', value: 'java' },
  { label: 'C++', value: 'cpp' },
  { label: 'Python3', value: 'python3' },
];

const difficultyType = computed(() => {
  const map: Record<string, 'success' | 'warning' | 'error'> = { easy: 'success', medium: 'warning', hard: 'error' };
  return map[problem.value?.difficulty] || 'default';
});

const difficultyLabel = computed(() => {
  const map: Record<string, string> = { easy: '简单', medium: '中等', hard: '困难' };
  return map[problem.value?.difficulty] || problem.value?.difficulty || '';
});

const passRate = computed(() => {
  const p = problem.value;
  if (!p || !p.submitCount) return '0';
  return ((p.passCount / p.submitCount) * 100).toFixed(1);
});

const memoryLimitLabel = computed(() => {
  const ml = problem.value?.memoryLimit;
  if (!ml) return '-';
  return ml >= 1024 ? `${(ml / 1024).toFixed(0)} MB` : `${ml} KB`;
});

const recentSubmissions = computed(() => problem.value?.recentSubmissions || []);

const submissionColumns: DataTableColumn[] = [
  {
    title: '状态',
    key: 'status',
    width: 110,
    render(row: any) {
      return h(NTag, {
        bordered: false,
        size: 'small',
        type: submissionStatusType(row.status),
      }, { default: () => submissionStatusLabel(row.status) });
    },
  },
  {
    title: '耗时',
    key: 'timeUsed',
    width: 90,
    render(row: any) {
      return row.timeUsed != null ? `${row.timeUsed} ms` : '-';
    },
  },
  {
    title: '提交时间',
    key: 'createTime',
    render(row: any) {
      return (row.createTime || '').replace('T', ' ').slice(0, 16);
    },
  },
];

function submissionStatusLabel(status: string) {
  const map: Record<string, string> = {
    pending: '等待判题',
    running: '判题中',
    accepted: '通过',
    wa: '答案错误',
    tle: '运行超时',
    mle: '内存超限',
    re: '运行错误',
    ce: '编译错误',
    error: '系统错误',
  };
  return map[status] || status;
}

function submissionStatusType(status: string): 'success' | 'warning' | 'error' | 'info' | 'default' {
  const map: Record<string, 'success' | 'warning' | 'error' | 'info' | 'default'> = {
    pending: 'info',
    running: 'info',
    accepted: 'success',
    wa: 'error',
    tle: 'warning',
    mle: 'warning',
    re: 'error',
    ce: 'warning',
    error: 'error',
  };
  return map[status] || 'default';
}

const renderedDescription = computed(() => {
  return renderMarkdown(problem.value?.description || '');
});

// ISSUE-004: Sanitize markdown-rendered HTML with DOMPurify to prevent XSS
// (e.g., javascript: URLs in markdown links)
function renderMarkdown(text: string) {
  const rawHtml = md.render(text || '');
  return DOMPurify.sanitize(rawHtml, {
    ALLOWED_URI_REGEXP: /^(?:(?:(?:f|ht)tps?|mailto|tel|callto|sms|cid|xmpp):|[^a-z]|[a-z+.\-]+(?:[^a-z+.\-:]|$))/i,
  });
}

let ws: ReturnType<typeof createJudgeWebSocket> | null = null;

async function handleSubmit() {
  if (!code.value.trim()) {
    message.warning('请输入代码');
    return;
  }
  if (!userStore.isLoggedIn) {
    message.warning('请先登录');
    return;
  }

  submitting.value = true;
  judgeResult.value = { status: 'pending' };

  try {
    const resp = await post<{ submissionId: string }>('/judge/submit', {
      problemId: problem.value.id,
      language: language.value,
      code: code.value,
    });

    const submissionId = resp.submissionId;

    // Connect WebSocket for real-time judge results
    // ISSUE-001: Token is sent via handshake auth message, NOT in URL query string
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const host = window.location.host;
    const wsUrl = `${protocol}//${host}/ws/judge/${submissionId}`;

    ws = createJudgeWebSocket();
    ws.setToken(userStore.token);
    ws.onMessage((data: any) => {
      if (data && data !== 'PONG') {
        judgeResult.value = {
          status: data.status,
          passedCases: data.passedCases,
          totalCases: data.totalCases,
          timeUsed: data.timeUsed,
          memoryUsed: data.memoryUsed,
          errorInfo: data.errorInfo,
        };
        // Disconnect when the judge is complete
        if (['accepted', 'wa', 'tle', 'mle', 're', 'ce', 'error'].includes(data.status)) {
          ws?.disconnect();
        }
      }
    });
    // ISSUE-005: Handle reconnect failure (auth or max retries)
    ws.onReconnectFailed((reason: string) => {
      if (reason === 'auth_failed') {
        message.error('WebSocket 认证失败，请重新登录');
      } else {
        message.warning('判题结果推送连接已断开，请刷新页面后重试');
      }
    });
    ws.connect(wsUrl);

  } catch (e: any) {
    message.error(e.message || '提交失败');
    judgeResult.value = null;
  } finally {
    submitting.value = false;
  }
}

onMounted(async () => {
  const id = route.params.id as string;
  try {
    if (!userStore.isLoggedIn) {
      problem.value = await getProblemById(id);
    } else {
      try {
        problem.value = await getProblemDetail(id);
      } catch (error: unknown) {
        const status = (error as { response?: { status?: number } })?.response?.status;
        // An expired session should still allow browsing the public problem.
        if (status !== 401 && status !== 403) throw error;
        problem.value = await getProblemById(id);
      }
    }
  } catch (e: any) {
    message.error(e.message || '加载题目失败');
  } finally {
    loading.value = false;
  }

  // Set default code template
  code.value = '// Write your solution here\n';
});

onBeforeUnmount(() => {
  ws?.disconnect();
});
</script>

<style scoped>
.pd-body {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}

.pd-left {
  flex: 1;
  min-width: 0;
  padding-right: 16px;
}

.pd-right {
  width: 760px;
  flex-shrink: 0;
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-height: calc(100dvh - 130px);
  overflow-y: auto;
}

.pd-header {
  margin-bottom: 20px;
}

.pd-title {
  font-size: var(--font-size-xxl);
  font-weight: 700;
  margin-bottom: 10px;
}

.pd-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.pd-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(130px, 1fr));
  gap: 12px;
  margin-bottom: 24px;
}

.pd-stat {
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-sm);
  padding: 12px 14px;
}

.pd-stat-label {
  display: block;
  font-size: var(--font-size-xs);
  color: var(--color-text-muted);
  margin-bottom: 4px;
}

.pd-stat-value {
  font-size: var(--font-size-md);
  font-weight: 650;
  color: var(--color-text-primary);
  font-variant-numeric: tabular-nums;
}

.editor-card {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}

.editor-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background: var(--color-bg-secondary);
  border-bottom: 1px solid var(--color-border);
}

.pd-content {
  font-size: 15px;
  line-height: 1.7;
}

.pd-submissions {
  margin-top: 24px;
  padding: 18px;
}

.pd-sub-title {
  font-size: var(--font-size-md);
  font-weight: 600;
  margin-bottom: 12px;
}

.pd-content :deep(h2) {
  font-size: var(--font-size-md);
  font-weight: 600;
  margin: 20px 0 8px;
}

.pd-content :deep(pre) {
  background: var(--color-bg-hover);
  border: 1px solid var(--color-border);
  padding: 14px;
  border-radius: var(--radius-sm);
  overflow-x: auto;
  font-size: var(--font-size-sm);
  font-family: var(--font-family-mono);
}

.pd-content :deep(code) {
  font-family: var(--font-family-mono);
  font-size: var(--font-size-xs);
}

.pd-hint {
  margin-top: 16px;
  padding: 12px;
  background: var(--color-warning-light);
  border-radius: var(--radius-sm);
  border-left: 3px solid var(--color-warning);
}

.pd-loading {
  display: flex;
  justify-content: center;
  padding: 100px;
}

.markdown-body h2 {
  font-size: var(--font-size-md);
  font-weight: 600;
  margin: 20px 0 8px;
}

.markdown-body pre {
  background: var(--color-bg-hover);
  border: 1px solid var(--color-border);
  padding: 14px;
  border-radius: var(--radius-sm);
  overflow-x: auto;
  font-size: var(--font-size-sm);
  font-family: var(--font-family-mono);
}

.markdown-body code {
  font-family: var(--font-family-mono);
  font-size: var(--font-size-xs);
}
</style>
