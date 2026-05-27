<template>
  <div class="tag-tree">
    <div class="tag-category" v-for="(tags, category) in visibleCategories" :key="category">
      <div class="category-header" @click="toggleCategory(category)">
        <span class="category-icon">{{ expandedCategories.has(category) ? '&#9660;' : '&#9654;' }}</span>
        <span class="category-name">{{ categoryLabel(category) }}</span>
        <span class="category-count">{{ tags.length }}</span>
      </div>
      <div v-show="expandedCategories.has(category)" class="category-items">
        <n-checkbox-group :value="selectedTags" @update:value="handleChange">
          <div
            v-for="tag in tags"
            :key="tag.id"
            class="tag-item"
          >
            <n-checkbox :value="tag.id" :label="tag.name" />
          </div>
        </n-checkbox-group>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from 'vue';
import { NCheckbox, NCheckboxGroup } from 'naive-ui';
import { listTags } from '@/api/problem';

const props = defineProps<{
  modelValue: string[];
}>();

const emit = defineEmits<{
  'update:modelValue': [value: string[]];
}>();

const groupedTags = reactive<Record<string, any[]>>({});
const selectedTags = ref<string[]>([...props.modelValue]);
const expandedCategories = ref<Set<string>>(new Set(['algorithm', 'source']));

const visibleCategories = computed(() =>
  Object.fromEntries(
    Object.entries(groupedTags).filter(([category]) => category !== 'difficulty'),
  ),
);

function categoryLabel(category: string) {
  const map: Record<string, string> = {
    algorithm: '算法标签',
    difficulty: '难度标签',
    source: '来源标签',
  };
  return map[category] || category;
}

function toggleCategory(category: string) {
  if (expandedCategories.value.has(category)) {
    expandedCategories.value.delete(category);
  } else {
    expandedCategories.value.add(category);
  }
}

function handleChange(val: string[]) {
  emit('update:modelValue', val);
}

watch(() => props.modelValue, (val) => {
  selectedTags.value = [...val];
});

onMounted(async () => {
  try {
    const tags = await listTags();
    Object.assign(groupedTags, tags);
  } catch {
    // Silently handle
  }
});
</script>

<style scoped>
.tag-tree {
  max-height: 100%;
  overflow-y: auto;
}

.category-header {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 0;
  cursor: pointer;
  user-select: none;
  border-bottom: 1px solid var(--color-border-light);
}

.category-header:hover {
  color: var(--color-primary);
}

.category-icon {
  font-size: 10px;
  width: 14px;
}

.category-name {
  flex: 1;
  font-size: var(--font-size-sm);
  font-weight: 600;
}

.category-count {
  font-size: var(--font-size-xs);
  color: var(--color-text-muted);
}

.category-items {
  padding: 6px 0 6px 10px;
}

.tag-item {
  padding: 2px 0;
}
</style>
