import { get, post, put, del } from '@/utils/request';

interface ProblemListParams {
  page?: number;
  size?: number;
  title?: string;
  difficulty?: string;
  tagIds?: string[];
  orderBy?: string;
  orderDir?: string;
}

interface ProblemCreateReq {
  title: string;
  description: string;
  inputDesc: string;
  outputDesc: string;
  hint?: string;
  timeLimit: number;
  memoryLimit: number;
  difficulty: string;
  isPublic: number;
  tagIds?: string[];
}

interface ProblemUpdateReq extends ProblemCreateReq {}

interface TestCase {
  id?: string;
  problemId?: string;
  input: string;
  expectedOutput: string;
  sortOrder?: number;
  source?: string;
}

interface Tag {
  id: string;
  name: string;
  category: string;
}

/** 题目列表 */
export function getProblemList(params: ProblemListParams): Promise<any> {
  return get('/problem/list', { params });
}

/** 题目详情（公开） */
export function getProblemById(id: string): Promise<any> {
  return get(`/problem/${id}`);
}

/** 题目详情（含用户提交摘要） */
export function getProblemDetail(id: string): Promise<any> {
  return get(`/problem/${id}/detail`);
}

/** 管理员创建题目 */
export function createProblem(data: ProblemCreateReq): Promise<any> {
  return post('/problem', data);
}

/** 管理员编辑题目 */
export function updateProblem(id: string, data: ProblemUpdateReq): Promise<any> {
  return put(`/problem/${id}`, data);
}

/** 管理员删除题目 */
export function deleteProblem(id: string): Promise<void> {
  return del(`/problem/${id}`);
}

/** 获取测试用例列表 */
export function getTestCases(problemId: string): Promise<TestCase[]> {
  return get(`/problem/${problemId}/test-cases`);
}

/** 新增测试用例 */
export function addTestCase(problemId: string, data: TestCase): Promise<TestCase> {
  return post(`/problem/${problemId}/test-case`, data);
}

/** 编辑测试用例 */
export function updateTestCase(id: string, data: TestCase): Promise<TestCase> {
  return put(`/problem/test-case/${id}`, data);
}

/** 删除测试用例 */
export function deleteTestCase(id: string): Promise<void> {
  return del(`/problem/test-case/${id}`);
}

/** 批量上传测试用例 */
export function batchUploadTestCases(problemId: string, testCases: { input: string; expectedOutput: string }[]): Promise<number> {
  return post(`/problem/${problemId}/test-cases/batch`, { testCases });
}

/** 获取所有标签（按 category 分组） */
export function listTags(): Promise<Record<string, Tag[]>> {
  return get('/tag/tags');
}

/** 管理员创建标签 */
export function createTag(name: string, category: string): Promise<Tag> {
  return post('/tag', { name, category });
}

/** 管理员删除标签 */
export function deleteTag(id: string): Promise<void> {
  return del(`/tag/${id}`);
}
