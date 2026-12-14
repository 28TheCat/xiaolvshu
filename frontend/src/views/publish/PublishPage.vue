<template>
  <Editor :key="JSON.stringify([user.userInfo?.user_id, route.fullPath])" />
</template>

<script setup>
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import Editor from './index.vue'

const route = useRoute()
const user = useUserStore()
</script>
