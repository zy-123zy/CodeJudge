<template>
  <div class="problem-detail-page" v-if="problem">
      <div class="pd-body">
        <!-- Left: Problem description (Markdown) -->
        <div class="pd-left">
          <div class="pd-header">
            <h1 class="pd-title">{{ problem.title }}</h1>
            <div class="pd-meta">
              <n-tag :bordered="false" :type="difficultyType" size="small">{{ difficultyLabel }}</n-tag>
              <span class="pd-limits">时间限制: {{ problem.timeLimit }}ms | 内存限制: {{ problem.memoryLimit }}KB</span>
              <span class="pd-pass-rate">
                通过率: {{ problem.submitCount > 0 ? ((problem.passCount / problem.submitCount) * 100).toFixed(1) : 0 }}%
              </span>
            </div>
            <div class="pd-tags" v-if="problem.tags && problem.tags.length > 0">
              <n-tag v-for="tag in problem.tags" :key="tag.id" size="tiny" :bordered="false" type="info">
                {{ tag.name }}
              </n-tag>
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
            <MonacoEditor v-model="code" :language="language" />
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
import { ref, computed, onMounted, onBeforeUnmount } from 'vue';
import { useRoute } from 'vue-router';
import { NTag, NSelect, NButton, NSpin, useMessage } from 'naive-ui';
import MarkdownIt from 'markdown-it';
import DOMPurify from 'dompurify';
import MonacoEditor from '@/components/MonacoEditor.vue';
import JudgeResultPanel from '@/components/JudgeResultPanel.vue';
import { getProblemDetail } from '@/api/problem';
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
    problem.value = await getProblemDetail(id);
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
  width: 480px;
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

.pd-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 8px;
}

.pd-limits {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}

.pd-pass-rate {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}

.pd-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 12px;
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
  font-size: var(--font-size-base);
  line-height: 1.7;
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
