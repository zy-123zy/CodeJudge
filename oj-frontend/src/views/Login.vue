<template>
  <div class="auth-page">
    <div class="auth-card card">
      <h2 class="auth-title">登录</h2>
      <n-form ref="formRef" :model="form" :rules="rules" label-placement="top">
        <n-form-item label="用户名" path="username">
          <n-input v-model:value="form.username" placeholder="请输入用户名" />
        </n-form-item>
        <n-form-item label="密码" path="password">
          <n-input v-model:value="form.password" type="password" placeholder="请输入密码" show-password-on="click" />
        </n-form-item>
        <n-button
          type="primary"
          block
          :loading="loading"
          @click="handleLogin"
        >
          登录
        </n-button>
      </n-form>
      <div class="auth-footer">
        还没有账号？<router-link to="/register">立即注册</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { NForm, NFormItem, NInput, NButton, useMessage, type FormRules, type FormInst } from 'naive-ui';
import { login as loginApi } from '@/api/user';
import { useUserStore } from '@/store/user';

const router = useRouter();
const route = useRoute();
const message = useMessage();
const userStore = useUserStore();
const formRef = ref<FormInst | null>(null);
const loading = ref(false);

const form = ref({
  username: '',
  password: '',
});

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度 3-20 位', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度 6-20 位', trigger: 'blur' },
  ],
};

async function handleLogin() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;

  loading.value = true;
  try {
    const resp = await loginApi({
      username: form.value.username,
      password: form.value.password,
    });
    userStore.login(resp.token, {
      userId: resp.userInfo.id,
      username: resp.userInfo.username,
      nickname: resp.userInfo.nickname,
      avatarUrl: resp.userInfo.avatarUrl || '',
      role: resp.userInfo.role,
      passCount: resp.userInfo.passCount,
    });
    message.success('登录成功');
    const target = resp.userInfo.role === 'admin'
      ? '/admin/problems'
      : ((route.query.redirect as string) || '/');
    router.push(target);
  } catch (e: any) {
    message.error(e.message || '登录失败');
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100dvh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-bg-secondary);
}

.auth-card {
  width: 400px;
  padding: 40px;
}

.auth-title {
  font-size: var(--font-size-xl);
  font-weight: 600;
  text-align: center;
  margin-bottom: 28px;
}

.auth-footer {
  text-align: center;
  margin-top: 20px;
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}
</style>
