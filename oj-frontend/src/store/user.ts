import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import { getUserInfo } from '@/api/user';

interface UserInfo {
  userId: string;
  username: string;
  nickname: string;
  avatarUrl: string;
  role: string;
  passCount: number;
  school?: string;
  bio?: string;
}

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem('token') || '');
  const userInfo = ref<UserInfo>({
    userId: '',
    username: '',
    nickname: '',
    avatarUrl: '',
    role: 'user',
    passCount: 0,
    school: '',
    bio: '',
  });

  const isLoggedIn = computed(() => !!token.value);
  const isAdmin = computed(() => userInfo.value.role === 'admin');

  function setToken(newToken: string) {
    token.value = newToken;
    localStorage.setItem('token', newToken);
  }

  function setUserInfo(info: UserInfo) {
    userInfo.value = info;
  }

  function login(newToken: string, info: UserInfo) {
    setToken(newToken);
    setUserInfo(info);
  }

  async function fetchUserInfo() {
    const info = await getUserInfo();
    setUserInfo({
      userId: info.id,
      username: info.username,
      nickname: info.nickname || '',
      avatarUrl: info.avatarUrl || '',
      role: info.role || 'user',
      passCount: info.passCount || 0,
      school: info.school || '',
      bio: info.bio || '',
    });
  }

  function logout() {
    token.value = '';
    userInfo.value = {
      userId: '',
      username: '',
      nickname: '',
      avatarUrl: '',
      role: 'user',
      passCount: 0,
    };
    localStorage.removeItem('token');
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    isAdmin,
    setToken,
    setUserInfo,
    login,
    fetchUserInfo,
    logout,
  };
});
