<template>
  <img
    :alt="username"
    :src="image && image !== brokenImage ? image : defaultAvatar"
    @error="brokenImage = image"
  >
</template>

<script setup lang="ts">
import { ref } from 'vue'
import defaultAvatar from 'src/assets/default-avatar.svg'

defineProps<{ username: string, image?: string | null }>()

// Remember which URL failed, so that a new image gets its own attempt.
const brokenImage = ref<string | null>()
</script>
