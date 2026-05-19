import { post, get, put } from '@/utils/request';

interface LoginReq {
  username: string;
  password: string;
}

interface RegisterReq {
  username: string;
  password: string;
  nickname: string;
}

interface UserInfo {
  id: string;
  username: string;
  nickname: string;
  avatarUrl: string;
  role: string;
  passCount: number;
  school?: string;
  bio?: string;
}

interface LoginResp {
  token: string;
  userInfo: UserInfo;
}

interface UserUpdateReq {
  nickname?: string;
  school?: string;
  bio?: string;
}

interface PageResult<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages: number;
}

interface SubmissionDTO {
  id: string;
  problemId: string;
  userId: string;
  language: string;
  code: string;
  status: string;
  timeUsed: number;
  memoryUsed: number;
}

interface UserStatsResp {
  passCount: number;
  submitCount: number;
  acRate: number;
  difficultyDistribution: Record<string, number>;
}

/** 用户注册 */
export function register(data: RegisterReq): Promise<LoginResp> {
  return post('/user/register', data);
}

/** 用户登录 */
export function login(data: LoginReq): Promise<LoginResp> {
  return post('/user/login', data);
}

/** 用户登出 */
export function logout(): Promise<void> {
  return post('/user/logout');
}

/** 获取当前用户信息 */
export function getUserInfo(): Promise<UserInfo> {
  return get('/user/info');
}

/** 更新用户信息 */
export function updateUserInfo(data: UserUpdateReq): Promise<void> {
  return put('/user/info', data);
}

/** 上传头像 */
export function uploadAvatar(file: File): Promise<string> {
  const formData = new FormData();
  formData.append('file', file);
  return post('/user/avatar', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
}

/** 做题记录分页查询 */
export function getSubmissions(params: {
  status?: string;
  pageNum?: number;
  pageSize?: number;
}): Promise<PageResult<SubmissionDTO>> {
  return get('/user/submissions', { params });
}

/** 获取刷题统计 */
export function getUserStats(): Promise<UserStatsResp> {
  return get('/user/stats');
}

/** 用户收藏列表 */
export function getUserFavorites(page: number = 1, size: number = 20): Promise<any> {
  return get('/user/favorites', { params: { page, size } });
}
