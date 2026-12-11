<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useChannelStore } from '@/stores/channel'
import ExplorePageTemplate from './components/ExplorePageTemplate.vue'

const route = useRoute()
const channelStore = useChannelStore()
const category = computed(() => channelStore.getChannelIdByPath(route.path))
</script>

<template>
    <ExplorePageTemplate :category="category" />
</template>
