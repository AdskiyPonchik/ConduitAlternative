<template>
  <div class="container page">
    <div class="row">
      <div class="col-md-6 offset-md-3 col-xs-12">
        <h1 class="text-xs-center">User roles</h1>
        <p v-if="!isAdmin" role="alert">Only an administrator can open this page.</p>
        <template v-else>
          <p>
            Moderators can delete any comment. Administrators can also edit and delete any article,
            remove profile pictures and change roles.
          </p>
          <RequestError :message="error" />
          <p v-if="result" role="status">{{ result }}</p>
          <form @submit.prevent="changeRole">
            <fieldset class="form-group">
              <label for="role-username">Username</label>
              <input id="role-username" v-model="username" type="text" class="form-control" required>
            </fieldset>
            <fieldset class="form-group">
              <label for="role-value">New role</label>
              <select id="role-value" v-model="role" class="form-control">
                <option v-for="name in roles" :key="name">{{ name }}</option>
              </select>
            </fieldset>
            <button type="submit" class="btn btn-primary pull-xs-right" :disabled="active || !username.trim()">
              Change role
            </button>
          </form>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { storeToRefs } from 'pinia'
import RequestError from 'src/components/RequestError.vue'
import { api } from 'src/services'
import type { UserRole } from 'src/services/api'
import { useUserStore } from 'src/store/user'
import useAsync from 'src/utils/use-async'

const roles: UserRole[] = ['User', 'Moderator', 'Admin']

const { isAdmin } = storeToRefs(useUserStore())
const username = ref('')
const role = ref<UserRole>('User')
const result = ref('')

const { active, error, run: changeRole } = useAsync(async () => {
  result.value = ''
  const { user } = (await api.user.updateUserRole(encodeURIComponent(username.value.trim()), {
    user: { role: role.value },
  })).data
  result.value = `${user.username} now has the role ${user.role}.`
  username.value = ''
})
</script>
