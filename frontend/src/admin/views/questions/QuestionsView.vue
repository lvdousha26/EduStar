<script setup>
import { useRoute } from 'vue-router'
import PlaceholderPage from '@/shared/components/PlaceholderPage.vue'
const route = useRoute()
</script>

<template>
  <PlaceholderPage :title="route.meta.title" />
</template>
