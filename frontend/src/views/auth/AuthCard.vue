<script setup lang="ts">
defineProps<{ title: string; subtitle: string }>();
</script>

<template>
  <div class="wrap">
    <div class="card auth">
      <h1>{{ title }}</h1>
      <p class="muted">{{ subtitle }}</p>
      <slot />
    </div>
  </div>
</template>

<style scoped>
.wrap { display: grid; place-items: center; padding: 48px 0; }
.auth { width: 100%; max-width: 420px; padding: 32px; }
h1 { margin: 0 0 4px; font-size: 26px; }
p { margin: 0 0 24px; }
</style>
