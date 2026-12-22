<template>
  <nav class="navbar navbar-light">
    <div class="container">
      <AppLink
        class="navbar-brand"
        name="global-feed"
      >
        conduit
      </AppLink>
      <form
        class="search-form"
        role="search"
        @submit.prevent="onSearch"
      >
        <input
          v-model="searchInput"
          type="search"
          class="form-control form-control-sm"
          placeholder="Search articles"
          aria-label="Search articles"
          maxlength="200"
        >
      </form>
      <ul class="nav navbar-nav pull-xs-right">
        <li
          v-for="link in navLinks"
          :key="link.name"
          class="nav-item"
        >
          <AppLink
            class="nav-link"
            :aria-label="link.title"
            :name="link.name"
            active-class="active"
            :params="link.params"
          >
            <i
              v-if="link.icon"
              :class="link.icon"
            />
            {{ link.title }}
          </AppLink>
        </li>
      </ul>
    </div>
  </nav>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { RouteParams } from 'vue-router'
import { useRoute, useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import type { AppRouteNames } from 'src/router'
import { useUserStore } from '../store/user'

interface NavLink {
  name: AppRouteNames
  params?: Partial<RouteParams>
  title: string
  icon?: string
  display: 'all' | 'anonym' | 'authorized' | 'admin'
}

const { user, isAdmin } = storeToRefs(useUserStore())
const username = computed(() => user.value?.username)
const displayStatus = computed(() => username.value ? 'authorized' : 'anonym')

const route = useRoute()
const router = useRouter()
const searchInput = ref('')
// Show the current search in the field, and clear it on other pages.
watch(() => route.name === 'search' ? route.query.q : '', q => {
  searchInput.value = typeof q === 'string' ? q : ''
}, { immediate: true })

function onSearch() {
  const q = searchInput.value.trim()
  if (q) void router.push({ name: 'search', query: { q } })
}

const allNavLinks = computed<NavLink[]>(() => [
  {
    name: 'global-feed',
    title: 'Home',
    display: 'all',
  },
  {
    name: 'about',
    title: 'About',
    display: 'all',
  },
  {
    name: 'login',
    title: 'Sign in',
    display: 'anonym',
  },
  {
    name: 'register',
    title: 'Sign up',
    display: 'anonym',
  },
  {
    name: 'create-article',
    title: 'New Post',
    display: 'authorized',
    icon: 'ion-compose',
  },
  {
    name: 'settings',
    title: 'Settings',
    display: 'authorized',
    icon: 'ion-gear-a',
  },
  {
    name: 'admin',
    title: 'Admin',
    display: 'admin',
    icon: 'ion-person-stalker',
  },
  {
    name: 'profile',
    params: { username: username.value },
    title: username.value || '',
    display: 'authorized',
  },
])

const navLinks = computed(() => allNavLinks.value.filter(
  link => link.display === displayStatus.value || link.display === 'all' || (link.display === 'admin' && isAdmin.value),
))
</script>

<style scoped>
.navbar > .container { flex-wrap: wrap; gap: 4px 16px; }
.navbar-nav { flex-wrap: wrap; gap: 0 16px; }
.navbar-nav .nav-item + .nav-item { margin-left: 0; }
.navbar-light .navbar-nav .nav-link { color: #626b61; }
.search-form { flex: 0 1 200px; margin-left: auto; }
@media (max-width: 550px) {
  .search-form { flex-basis: 160px; }
  .navbar { padding-left: 4px; padding-right: 4px; }
  .navbar-brand { margin-right: 0; }
  .navbar-nav { font-size: .875rem; gap: 0 12px; }
}
</style>
