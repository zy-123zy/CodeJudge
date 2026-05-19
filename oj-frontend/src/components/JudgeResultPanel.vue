<template>
  <div class="judge-result-panel">
    <div v-if="!result" class="result-empty">
      提交代码后，判题结果将在此显示
    </div>
    <div v-else class="result-content">
      <!-- Status -->
      <div class="result-status">
        <n-tag :bordered="false" :type="statusType" size="large">
          <template #icon>
            <n-spin v-if="result.status === 'pending' || result.status === 'running'" :size="14" />
          </template>
          {{ statusLabel }}
        </n-tag>
      </div>

      <!-- Detail -->
      <div class="result-details" v-if="result.status !== 'pending' && result.status !== 'running'">
        <div class="detail-grid">
          <div class="detail-item">
            <span class="detail-label">通过用例</span>
            <span class="detail-value">{{ result.passedCases || 0 }} / {{ result.totalCases || 0 }}</span>
          </div>
          <div class="detail-item">
            <span class="detail-label">耗时</span>
            <span class="detail-value">{{ result.timeUsed || 0 }} ms</span>
          </div>
          <div class="detail-item">
            <span class="detail-label">内存</span>
            <span class="detail-value">{{ result.memoryUsed || 0 }} KB</span>
          </div>
        </div>
      </div>

      <!-- Error info -->
      <div v-if="result.errorInfo" class="result-error">
        <pre>{{ result.errorInfo }}</pre>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { NTag, NSpin } from 'naive-ui';

const props = defineProps<{
  result: {
    status: string;
    passedCases?: number;
    totalCases?: number;
    timeUsed?: number;
    memoryUsed?: number;
    errorInfo?: string;
  } | null;
}>();

const statusLabel = computed(() => {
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
  return map[props.result?.status || ''] || props.result?.status || '未知';
});

const statusType = computed(() => {
  const map: Record<string, 'info' | 'success' | 'error' | 'warning' | 'default'> = {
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
  return map[props.result?.status || ''] || 'default';
});
</script>

<style scoped>
.judge-result-panel {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  padding: 20px;
  background: var(--color-bg-primary);
  box-shadow: var(--shadow-sm);
  min-height: 60px;
}

.result-empty {
  color: var(--color-text-muted);
  font-size: var(--font-size-sm);
  text-align: center;
}

.result-status {
  text-align: center;
  margin-bottom: 12px;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.detail-item {
  text-align: center;
  padding: 10px 8px;
  background: var(--color-bg-secondary);
  border-radius: var(--radius-sm);
}

.detail-label {
  display: block;
  font-size: var(--font-size-xs);
  color: var(--color-text-muted);
  margin-bottom: 2px;
}

.detail-value {
  font-size: var(--font-size-md);
  font-weight: 600;
  color: var(--color-text-primary);
  font-family: var(--font-family-mono);
  font-variant-numeric: tabular-nums;
}

.result-error {
  margin-top: 12px;
  padding: 10px;
  background: var(--color-danger-light);
  border-radius: var(--radius-sm);
}

.result-error pre {
  font-size: var(--font-size-sm);
  color: var(--color-danger);
  white-space: pre-wrap;
  word-break: break-all;
  font-family: var(--font-family-mono);
}
</style>
