<template>
  <n-config-provider :theme-overrides="themeOverrides" :locale="zhCN" :date-locale="dateZhCN">
    <n-message-provider>
      <n-dialog-provider>
        <router-view v-slot="{ Component, route }">
          <Layout v-if="route.meta.layout !== false">
            <component :is="Component" />
          </Layout>
          <component :is="Component" v-else />
        </router-view>
      </n-dialog-provider>
    </n-message-provider>
  </n-config-provider>
</template>

<script setup lang="ts">
import {
  NConfigProvider,
  NMessageProvider,
  NDialogProvider,
  zhCN,
  dateZhCN,
} from 'naive-ui';
import Layout from '@/components/Layout.vue';

const themeOverrides = {
  common: {
    primaryColor: '#0f766e',
    primaryColorHover: '#115e59',
    primaryColorPressed: '#134e4a',
    primaryColorSuppl: '#0f766e',
    borderRadius: '8px',
    borderRadiusSmall: '6px',
    fontFamily: "'Outfit', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif",
    textColorBase: '#171a1f',
    textColor1: '#171a1f',
    textColor2: '#5b6472',
    textColor3: '#8b93a1',
    borderColor: '#e4e7ec',
    dividerColor: '#f0f2f5',
  },
  Button: {
    fontWeight: '600',
    fontWeightStrong: '600',
  },
  DataTable: {
    thColor: '#f6f7f9',
    thTextColor: '#5b6472',
    tdColor: '#ffffff',
    borderColor: '#e4e7ec',
    tdColorHover: '#eef1f4',
  },
  Card: {
    color: '#ffffff',
    borderColor: '#e4e7ec',
    borderRadius: '8px',
  },
  Input: {
    borderColor: '#e4e7ec',
    borderRadius: '6px',
  },
};
</script>
