<script setup lang="ts">
import {ref} from 'vue'
import {useAuthStore} from '@/stores/auth'
import {useThemeStore, type Theme} from '@/stores/theme'
import PasskeyRegistration from '@/components/PasskeyRegistration.vue'
import ApiTokens from "@/components/ApiTokens.vue";

type Tab = 'profile' | 'api-tokens' | 'security'

const auth = useAuthStore()
const theme = useThemeStore()
const activeTab = ref<Tab>('profile')

const tabs: { id: Tab; label: string }[] = [
  {id: 'profile', label: 'Profile'},
  {id: 'api-tokens', label: 'API Tokens'},
  {id: 'security', label: 'Security'},
]

function changeTheme(event: Event) {
  const select = event.target as HTMLSelectElement
  const selected = select.value as Theme
  select.value = theme.preference
  void theme.saveTheme(selected)
}
</script>

<template>
  <section class="settings-view">
    <h2>Settings</h2>

    <nav class="settings-view__tabs">
      <button
          v-for="tab in tabs"
          :key="tab.id"
          type="button"
          class="settings-view__tab"
          :class="{ 'settings-view__tab--active': activeTab === tab.id }"
          @click="activeTab = tab.id"
      >
        {{ tab.label }}
      </button>
    </nav>

    <div v-if="activeTab === 'profile'" class="settings-view__panel">
      <p>Username: {{ auth.user?.username }}</p>
      <label for="theme">Theme</label>
      <select id="theme" :value="theme.preference" :disabled="theme.loading || theme.saving" @change="changeTheme">
        <option value="system">System</option>
        <option value="light">Light</option>
        <option value="dark">Dark</option>
      </select>
      <p v-if="theme.loading" role="status">Loading theme…</p>
      <p v-if="theme.saving" role="status">Saving theme…</p>
      <p v-if="theme.error" role="alert">{{ theme.error }}</p>
      <button v-if="theme.error && !theme.loading && !theme.saving" type="button" class="btn settings-view__retry" @click="theme.loadTheme()">
        Reload theme
      </button>
    </div>

    <div v-else-if="activeTab === 'api-tokens'" class="settings-view__panel">
      <ApiTokens/>
    </div>

    <div v-else-if="activeTab === 'security'" class="settings-view__panel">
      <PasskeyRegistration/>
    </div>
  </section>
</template>

<style scoped>
.settings-view {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
  width: 100%;
  max-width: 1200px;
  margin-inline: auto;
  box-sizing: border-box;
}

.settings-view__tabs {
  display: flex;
  gap: 0.5rem;
  border-bottom: 1px solid var(--color-border);
}

.settings-view__tab {
  border: none;
  background: none;
  color: var(--color-text);
  font-size: 1rem;
  font-family: inherit;
  padding: 0.6rem 0.9rem;
  cursor: pointer;
  border-bottom: 2px solid transparent;
}

.settings-view__tab--active {
  color: var(--color-primary);
  border-bottom-color: var(--color-primary);
  font-weight: 600;
}

.settings-view__panel {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.settings-view__panel select,
.settings-view__retry {
  align-self: flex-start;
}
</style>
