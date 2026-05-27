import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { useDialog } from 'naive-ui';
import { searchProblems, searchProblemLists } from '@/api/search';
import { useSearchStore } from '@/store/search';

export function useGlobalSearch() {
  const router = useRouter();
  const dialog = useDialog();
  const searchStore = useSearchStore();
  const searching = ref(false);

  async function search(keyword: string) {
    const kw = keyword.trim();
    if (!kw || searching.value) return;

    searching.value = true;
    try {
      const isListMode = searchStore.mode === 'problem-list';
      const result = isListMode
        ? await searchProblemLists({ keyword: kw, pageNum: 1, pageSize: 1 })
        : await searchProblems({ keyword: kw, pageNum: 1, pageSize: 1 });

      if ((result?.total ?? 0) > 0) {
        router.push(isListMode
          ? { path: '/problem-lists', query: { keyword: kw } }
          : { path: '/problems', query: { keyword: kw } });
      } else {
        dialog.error({
          title: '搜索提示',
          content: isListMode ? '输入有误，未找到相关题单' : '输入有误，未找到相关题目',
          positiveText: '知道了',
        });
      }
    } catch {
      dialog.error({
        title: '搜索提示',
        content: '搜索服务异常，请稍后重试',
        positiveText: '知道了',
      });
    } finally {
      searching.value = false;
    }
  }

  return { search, searching };
}
