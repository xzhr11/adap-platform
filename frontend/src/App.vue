<template>
  <router-view />
  <div class="toast-wrap">
    <div v-for="item in toastState.list" :key="item.id"
         class="toast" :class="item.type === 'success' ? 'toast-success' : 'toast-error'">
      {{ item.message }}
    </div>
  </div>
</template>

<script setup>
import { toastState } from './utils/toast'
</script>
