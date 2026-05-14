<template>
  <div class="auth-page">
    <div class="auth-card card">
      <h2 class="auth-title">注册</h2>
      <n-form ref="formRef" :model="form" :rules="rules" label-placement="top">
        <n-form-item label="用户名" path="username">
          <n-input v-model:value="form.username" placeholder="请输入用户名（3-20 位）" />
        </n-form-item>
        <n-form-item label="昵称" path="nickname">
          <n-input v-model:value="form.nickname" placeholder="请输入昵称" />
        </n-form-item>
        <n-form-item label="密码" path="password">
          <n-input v-model:value="form.password" type="password" placeholder="请输入密码（6-20 位）" show-password-on="click" />
        </n-form-item>
        <n-form-item label="确认密码" path="confirmPassword">
          <n-input v-model:value="form.confirmPassword" type="password" placeholder="请再次输入密码" show-password-on="click" />
        </n-form-item>
        <n-button
          type="primary"
          block
          :loading="loading"
          @click="handleRegister"
        >
          注册
        </n-button>
      </n-form>
      <div class="auth-footer">
        已有账号？<router-link to="/login">立即登录</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { NForm, NFormItem, NInput, NButton, useMessage, type FormRules, type FormInst } from 'naive-ui';
import { register as registerApi } from '@/api/user';
import { useUserStore } from '@/store/user';

const router = useRouter();
const message = useMessage();
const userStore = useUserStore();
const formRef = ref<FormInst | null>(null);
const loading = ref(false);

const form = ref({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: '',
});

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度 3-20 位', trigger: 'blur' },
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度 6-20 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator(_rule, value: string) {
        if (value !== form.value.password) {
          return new Error('两次输入的密码不一致');
        }
        return true;
      },
      trigger: 'blur',
    },
  ],
};

async function handleRegister() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;

  loading.value = true;
  try {
    const resp = await registerApi({
      username: form.value.username,
      password: form.value.password,
      nickname: form.value.nickname,
    });
    userStore.login(resp.token, {
      userId: resp.userInfo.id,
      username: resp.userInfo.username,
      nickname: resp.userInfo.nickname,
      avatarUrl: resp.userInfo.avatarUrl || '',
      role: resp.userInfo.role,
      passCount: resp.userInfo.passCount,
    });
    message.success('注册成功');
    router.push('/');
  } catch (e: any) {
    message.error(e.message || '注册失败');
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
