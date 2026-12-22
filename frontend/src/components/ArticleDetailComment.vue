<template>
  <div class="card">
    <div class="card-block">
      <p class="card-text">
        {{ comment.body }}
      </p>
    </div>
    <div class="card-footer">
      <AppLink
        class="comment-author"
        name="profile"
        :params="{ username: comment.author.username }"
      >
        <UserAvatar
          class="comment-author-img"
          :username="comment.author.username"
          :image="comment.author.image"
        />
      </AppLink>
      &nbsp;
      <AppLink
        class="comment-author"
        name="profile"
        :params="{ username: comment.author.username }"
      >
        {{ comment.author.username }}
      </AppLink>
      <span class="date-posted">{{ (new Date(comment.createdAt)).toLocaleDateString('en-US') }}</span>
      <span class="mod-options">
        <button
          v-if="showRemove"
          type="button"
          :disabled="deleting"
          class="ion-trash-a"
          aria-label="Delete comment"
          tabindex="0"
          @click="emit('remove-comment')"
        />
      </span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { Comment } from 'src/services/api'
import UserAvatar from './UserAvatar.vue'

interface Props {
  comment: Comment
  username?: string
  canModerate?: boolean
  deleting?: boolean
}

const props = defineProps<Props>()
const emit = defineEmits<{
  (e: 'remove-comment'): boolean
}>()

const showRemove = computed(() =>
  props.canModerate || (props.username !== undefined && props.username === props.comment.author.username),
)
</script>
