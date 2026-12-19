<template>
  <span class="tag" :class="cls">{{ text }}</span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({ level: { type: String, default: '' } })

const text = computed(() => ({
  HIGH: '高风险',
  MEDIUM: '中风险',
  LOW: '低风险'
}[props.level] || '无风险'))

const cls = computed(() => ({
  HIGH: 'tag-high',
  MEDIUM: 'tag-medium',
  LOW: 'tag-low'
}[props.level] || 'tag-gray'))
</script>
