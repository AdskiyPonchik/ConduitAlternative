<template>
  <div class="articles-toggle">
    <ul class="nav nav-pills outline-active">
      <li
        v-for="link in links"
        :key="link.name"
        class="nav-item"
      >
        <AppLink
          class="nav-link"
          :name="link.routeName"
          active-class="active"
          :params="link.routeParams"
          :query="link.routeQuery"
        >
          <i
            v-if="link.icon"
            :class="link.icon"
          /> {{ link.title }}
        </AppLink>
      </li>
    </ul>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { RouteParams } from 'vue-router'
import { storeToRefs } from 'pinia'
import type { ArticlesType } from 'src/composable/use-articles'
import type { AppRouteNames } from 'src/router'
import { useUserStore } from '../store/user'

interface ArticlesListNavLink {
  name: ArticlesType
  routeName: AppRouteNames
  routeParams?: Partial<RouteParams>
  routeQuery?: Record<string, string>
  title: string
  icon?: string
}

interface Props {
  useGlobalFeed?: boolean
  useMyFeed?: boolean
  useTagFeed?: boolean
  useUserFeed?: boolean
  useUserFavorited?: boolean
  useSearchFeed?: boolean
  tag: string
  username: string
  searchQuery?: string
}

const props = withDefaults(defineProps<Props>(), {
  useGlobalFeed: false,
  useMyFeed: false,
  useTagFeed: false,
  useUserFavorited: false,
  useUserFeed: false,
  useSearchFeed: false,
  searchQuery: '',
})

const allLinks = computed<ArticlesListNavLink[]>(() => [
  {
    name: 'global-feed',
    routeName: 'global-feed',
    title: 'Global Feed',
  },
  {
    name: 'my-feed',
    routeName: 'my-feed',
    title: 'Your Feed',
  },
  {
    name: 'tag-feed',
    routeName: 'tag',
    routeParams: { tag: props.tag },
    title: props.tag,
    icon: 'ion-pound',
  },
  {
    name: 'user-feed',
    routeName: 'profile',
    routeParams: { username: props.username },
    title: 'My articles',
  },
  {
    name: 'user-favorites-feed',
    routeName: 'profile-favorites',
    routeParams: { username: props.username },
    title: 'Favorited Articles',
  },
  {
    name: 'search-feed',
    routeName: 'search',
    routeQuery: { q: props.searchQuery },
    title: `Search: ${props.searchQuery}`,
    icon: 'ion-search',
  },
])

const { isAuthorized } = storeToRefs(useUserStore())

const show = computed<Record<ArticlesType, boolean>>(() => ({
  'global-feed': props.useGlobalFeed,
  'my-feed': props.useMyFeed && isAuthorized.value,
  'tag-feed': props.useTagFeed && props.tag !== '',
  'user-feed': props.useUserFeed && props.username !== '',
  'user-favorites-feed': props.useUserFavorited && props.username !== '',
  'search-feed': props.useSearchFeed && props.searchQuery !== '',
}))

const links = computed<ArticlesListNavLink[]>(() => allLinks.value.filter(link => show.value[link.name]))
</script>
