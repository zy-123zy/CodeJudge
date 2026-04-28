import { get } from '@/utils/request';

interface SearchProblemsParams {
  keyword?: string;
  difficulty?: string;
  tags?: string[];
  pageNum?: number;
  pageSize?: number;
  sortBy?: string;
}

interface SearchProblemListsParams {
  keyword?: string;
  type?: string;
  pageNum?: number;
  pageSize?: number;
}

/** 搜索题目 */
export function searchProblems(params: SearchProblemsParams): Promise<any> {
  return get('/search/problem', { params });
}

/** 搜索建议词 */
export function searchSuggest(keyword: string): Promise<string[]> {
  return get('/search/suggest', { params: { keyword } });
}

/** 搜索题单 */
export function searchProblemLists(params: SearchProblemListsParams): Promise<any> {
  return get('/search/problem-list', { params });
}
