<script setup lang="ts">
import {ref, watch} from 'vue'
import {RouterView} from 'vue-router'
import BaseLayout from '@/components/BaseLayout.vue'
import NavBar from '@/components/NavBar.vue'
import {usePing} from '@/composables/usePing'
import {useAuthStore} from '@/stores/auth'
import {useThemeStore} from '@/stores/theme'
import type {components} from '@/generated/api'

const auth = useAuthStore()
const theme = useThemeStore()
const pingClient = usePing()

type PingResponse = components['schemas']['ping-response']

const ping = ref<PingResponse>()
let pingRequested = false

watch(() => auth.user?.username ?? null, (username) => {
  theme.setUser(username)
}, {immediate: true, flush: 'sync'})

watch(() => auth.isAuthenticated, async (authenticated) => {
  if (!authenticated || pingRequested) return
  pingRequested = true
  const response = await pingClient.fetchPing()
  ping.value = response.data
}, {immediate: true})
</script>

<template>
  <BaseLayout>
    <template #header>
      <NavBar/>
    </template>

    <RouterView/>
    <template #footer>
      <p>©️ Jonas Bjørge Andersen - version @{{ ping?.version }}</p>
    </template>
  </BaseLayout>
</template>
