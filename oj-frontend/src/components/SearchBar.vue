<template>
  <div class="search-bar">
    <n-auto-complete
      :value="modelValue"
      :options="suggestions"
      :placeholder="placeholder"
      :loading="loading"
      :clearable="true"
      @update:value="handleInput"
      @select="handleSelect"
    >
      <template #default="{ handleInput: handleAutoInput, handleBlur, handleFocus }">
        <n-input
          :value="modelValue"
          :placeholder="placeholder"
          clearable
          @update:value="handleInput"
          @focus="handleFocus"
          @blur="handleBlur"
        >
          <template #prefix>
            <n-icon><SearchOutline /></n-icon>
          </template>
        </n-input>
      </template>
    </n-auto-complete>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue';
import { NAutoComplete, NInput, NIcon } from 'naive-ui';
import { SearchOutline } from '@vicons/ionicons5';
import { get } from '@/utils/request';

const props = defineProps<{
  modelValue: string;
  placeholder?: string;
}>();

const emit = defineEmits<{
  'update:modelValue': [value: string];
  search: [keyword: string];
}>();

let debounceTimer: number | null = null;
const loading = ref(false);
const suggestions = ref<{ label: string; value: string }[]>([]);

function handleInput(value: string) {
  emit('update:modelValue', value);
  if (debounceTimer) clearTimeout(debounceTimer);
  debounceTimer = window.setTimeout(async () => {
    if (value.trim().length >= 2) {
      loading.value = true;
      try {
        const list = await get<string[]>('/search/suggest', { params: { keyword: value } });
        suggestions.value = (list || []).map((s: string) => ({ label: s, value: s }));
      } catch {
        suggestions.value = [];
      } finally {
        loading.value = false;
      }
    } else {
      suggestions.value = [];
    }
  }, 300);
}

function handleSelect(value: string) {
  emit('update:modelValue', value);
  emit('search', value);
}
</script>

<style scoped>
.search-bar {
  width: 100%;
}
</style>
