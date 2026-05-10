<template>
  <div class="problem-table">
    <n-data-table
      :columns="columns"
      :data="data"
      :loading="loading"
      :bordered="false"
      :single-line="false"
      @update:sorter="handleSorterChange"
      @update:page="handlePageChange"
    />
  </div>
</template>

<script setup lang="ts">
import { h, computed } from 'vue';
import { useRouter } from 'vue-router';
import { NDataTable, NTag, type DataTableColumn, type DataTableSortState } from 'naive-ui';

const router = useRouter();

const props = withDefaults(defineProps<{
  data: any[];
  loading?: boolean;
  showStatus?: boolean;
}>(), {
  loading: false,
  showStatus: false,
});

const emit = defineEmits<{
  'update:sorter': [sorter: { orderBy: string; orderDir: string }];
}>();

const columns = computed<DataTableColumn[]>(() => {
  const cols: DataTableColumn[] = [];

  if (props.showStatus) {
    cols.push({
      title: '状态',
      key: 'userStatus',
      width: 50,
      render(row: any) {
        if (row.userStatus === 'solved') {
          return h('span', { style: { color: 'var(--color-success)', fontSize: '16px' } }, '✓');
        }
        if (row.userStatus === 'attempted') {
          return h('span', { style: { color: 'var(--color-warning)', fontSize: '16px' } }, '✗');
        }
        return '';
      },
    });
  }

  cols.push(
    {
      title: '题目标题',
      key: 'title',
      ellipsis: { tooltip: true },
      render(row: any) {
        return h('a', {
          href: 'javascript:void(0)',
          onClick: (e: Event) => { e.preventDefault(); router.push(`/problem/${row.id}`); },
          style: { color: 'var(--color-primary)', fontWeight: '500' },
        }, row.title);
      },
    },
    {
      title: '难度',
      key: 'difficulty',
      width: 80,
      render(row: any) {
        const labels: Record<string, string> = { easy: '简单', medium: '中等', hard: '困难' };
        const types: Record<string, 'success' | 'warning' | 'error'> = { easy: 'success', medium: 'warning', hard: 'error' };
        return h(NTag, { bordered: false, size: 'small', type: types[row.difficulty] || 'default' },
          { default: () => labels[row.difficulty] || row.difficulty });
      },
    },
    {
      title: '通过率',
      key: 'passRate',
      width: 90,
      sorter: true,
      render(row: any) {
        const rate = row.submitCount > 0 ? ((row.passCount / row.submitCount) * 100).toFixed(1) : '0';
        return `${rate}%`;
      },
    },
    {
      title: '通过数',
      key: 'passCount',
      width: 80,
      sorter: true,
    },
    {
      title: '提交数',
      key: 'submitCount',
      width: 80,
      sorter: true,
    }
  );

  return cols;
});

function handleSorterChange(sorter: DataTableSortState | DataTableSortState[] | null) {
  if (!sorter || Array.isArray(sorter)) return;
  if ('columnKey' in sorter) {
    const fieldMap: Record<string, string> = {
      passCount: 'passCount',
      submitCount: 'submitCount',
      createTime: 'createTime',
    };
    emit('update:sorter', {
      orderBy: fieldMap[sorter.columnKey as string] || 'createTime',
      orderDir: sorter.order === 'ascend' ? 'ASC' : 'DESC',
    });
  }
}

function handlePageChange(page: number) {
  // Handled by parent
}
</script>

<style scoped>
.problem-table {
  width: 100%;
}
</style>
