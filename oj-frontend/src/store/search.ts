import { defineStore } from 'pinia';
import { ref } from 'vue';

export type SearchMode = 'problem' | 'problem-list';

export const useSearchStore = defineStore('search', () => {
  const keyword = ref('');
  const mode = ref<SearchMode>('problem');
  return { keyword, mode };
});
