import { defineStore } from 'pinia';
import { ref, computed } from 'vue';

interface UserInfo {
  userId: string;
  username: string;
  nickname: string;
  avatarUrl: string;
  role: string;
  passCount: number;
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
    logout,
  };
});
