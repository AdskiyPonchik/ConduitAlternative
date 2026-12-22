<template>
  <div>
    <label>
      {{ label }}
      <input
        type="file"
        class="form-control-file"
        accept="image/jpeg,image/png"
        :disabled="active"
        @change="onChange"
      >
    </label>
    <p v-if="active" role="status">Uploading...</p>
    <small v-else class="hint">JPEG or PNG, up to 2 MB</small>
    <RequestError :message="error" />
  </div>
</template>

<script setup lang="ts">
import RequestError from './RequestError.vue'
import useAsync from 'src/utils/use-async'

const props = defineProps<{ label: string, upload: (file: File) => Promise<void> }>()

const MAX_BYTES = 2 * 1024 * 1024

const { active, error, run } = useAsync((file: File) => props.upload(file))

async function onChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  // The server may close the connection on a much larger file before the browser reads its answer.
  if (file.size > MAX_BYTES) error.value = 'The image must not be larger than 2 MB'
  else await run(file)
  // Choosing the same file again must trigger another upload.
  input.value = ''
}
</script>

<style scoped>
label { display: block; margin-bottom: 0; }
input { display: block; max-width: 100%; }
.hint { display: block; }
</style>
