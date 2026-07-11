<script setup>
defineProps({
  hoverable: { type: Boolean, default: true },
})
</script>

<template>
  <div :class="['glass-card', { 'no-hover': !hoverable }]">
    <slot />
  </div>
</template>

<style scoped>
.no-hover:hover {
  transform: none;
  box-shadow: var(--shadow-card);
}
</style>
