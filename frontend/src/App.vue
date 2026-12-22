<template>
  <router-view />
  <div class="toast-wrap">
    <div v-for="item in toastState.list" :key="item.id"
         class="toast" :class="'toast-' + (item.type || 'error')">
      {{ item.message }}
    </div>
  </div>
</template>

<script setup>
import { toastState } from './utils/toast'
</script>
