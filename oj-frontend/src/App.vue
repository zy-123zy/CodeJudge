<template>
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
</template>

<script setup lang="ts">
import { NMessageProvider, NDialogProvider } from 'naive-ui';
import Layout from '@/components/Layout.vue';
</script>
