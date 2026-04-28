import { get } from '@/utils/request';

/** 全站排行榜 Top100 */
export function getAllLeaderboard(): Promise<any[]> {
  return get('/leaderboard');
}

/** 周期排行榜 (week / month) */
export function getPeriodLeaderboard(type: 'week' | 'month'): Promise<any[]> {
  return get(`/leaderboard/${type}`);
}

/** 题单排行榜 */
export function getProblemListLeaderboard(id: string): Promise<any[]> {
  return get(`/leaderboard/problem-list/${id}`);
}

/** 个人排名 */
export function getSelfRank(): Promise<any> {
  return get('/leaderboard/self');
}
