<template>
  <div class="profile-page">
    <div class="user-info">
      <div class="container">
        <div class="row">
          <div class="col-xs-12 col-md-10 offset-md-1">
            <RequestError :message="profileError" retry @retry="fetchProfile" />
            <RequestError :message="followError || imageError" />
            <div
              v-if="profileLoading"
              class="align-left"
            >
              Profile is downloading...
            </div>
            <template v-else-if="profile">
              <UserAvatar
                class="user-img"
                :username="profile.username"
                :image="profile.image"
              />
              <h4>{{ profile.username }}</h4>
              <p v-if="profile.bio">
                {{ profile.bio }}
              </p>
              <AppLink
                v-if="showEdit"
                class="btn btn-sm btn-outline-secondary action-btn"
                aria-label="Edit profile settings"
                name="settings"
              >
                <i class="ion-gear-a space" />
                Edit profile settings
              </AppLink>
              <button
                v-if="showFollow"
                class="btn btn-sm btn-outline-secondary action-btn"
                :disabled="followProcessGoing"
                @click="toggleFollow"
              >
                <i class="ion-plus-round space" />
                {{ profile.following ? "Unfollow" : "Follow" }} {{ profile.username }}
              </button>
              <button
                v-if="isAdmin && !showEdit && profile.image"
                aria-label="Remove profile picture"
                class="btn btn-sm btn-outline-danger action-btn"
                :disabled="removingImage"
                @click="removeImage"
              >
                <i class="ion-trash-a space" />
                Remove profile picture
              </button>
            </template>
          </div>
        </div>
      </div>
    </div>
    <div class="container">
      <div class="row">
        <div class="col-xs-12 col-md-10 offset-md-1">
          <Suspense>
            <ArticlesList
              use-user-favorited
              use-user-feed
            />
            <template #fallback>
              Articles are downloading...
            </template>
          </Suspense>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { storeToRefs } from 'pinia'
import ArticlesList from 'src/components/ArticlesList.vue'
import { useFollow } from 'src/composable/use-follow-profile'
import { useProfile } from 'src/composable/use-profile'
import { api } from 'src/services'
import type { Profile } from 'src/services/api'
import { useUserStore } from 'src/store/user'
import RequestError from 'src/components/RequestError.vue'
import UserAvatar from 'src/components/UserAvatar.vue'
import useAsync from 'src/utils/use-async'

const route = useRoute()
const username = computed<string>(() => route.params.username as string)
const { profile, updateProfile, error: profileError, loading: profileLoading, fetchProfile } = useProfile({ username })

const { followProcessGoing, toggleFollow, error: followError } = useFollow({
  following: computed<boolean>(() => profile.value?.following ?? false),
  username,
  onUpdate: (newProfileData: Profile) => updateProfile(newProfileData),
})

const { user, isAuthorized, isAdmin } = storeToRefs(useUserStore())
const showEdit = computed<boolean>(() => isAuthorized.value && user.value?.username === username.value)
const showFollow = computed<boolean>(() => isAuthorized.value && user.value?.username !== username.value)

const { active: removingImage, error: imageError, run: removeImage } = useAsync(async () => {
  const target = username.value
  await api.images.deleteProfileImage(encodeURIComponent(target))
  if (profile.value && username.value === target) updateProfile({ ...profile.value, image: '' })
})

</script>

<style scoped>
.space {
  margin-right: 4px;
}
.align-left {
  text-align: left
}
</style>
