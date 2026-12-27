<script setup lang="ts">
import type { OrderStatus } from "@/api/types";
import { STATUS } from "@/utils/format";

defineProps<{ status: OrderStatus }>();
</script>

<template>
  <el-tag :type="STATUS[status].type" effect="light" round>{{ STATUS[status].label }}</el-tag>
</template>
