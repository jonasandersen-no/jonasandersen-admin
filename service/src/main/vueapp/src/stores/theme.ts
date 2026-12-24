import { ref } from 'vue'
import { defineStore } from 'pinia'
import { apiClient } from '@/composables/useApiClient'

export type Theme = 'system' | 'light' | 'dark'

export const useThemeStore = defineStore('theme', () => {
  const preference = ref<Theme>('system')
  const loading = ref(false)
  const saving = ref(false)
  const error = ref('')
  let currentUser: string | null = null
  let generation = 0

  function applyTheme(theme: Theme) {
    preference.value = theme
    if (theme === 'system') {
      delete document.documentElement.dataset.theme
    } else {
      document.documentElement.dataset.theme = theme
    }
  }

  function setUser(username: string | null) {
    generation++
    currentUser = username
    loading.value = false
    saving.value = false
    error.value = ''
    applyTheme('system')
    if (username) void loadTheme()
  }

  async function loadTheme() {
    if (!currentUser || loading.value || saving.value) return
    const requestGeneration = generation
    loading.value = true
    error.value = ''
    try {
      const { data, response } = await apiClient.GET('/theme')
      if (!response.ok || !data) throw new Error('Unable to load theme')
      if (requestGeneration === generation) applyTheme(data.theme)
    } catch {
      if (requestGeneration === generation) error.value = 'Could not load your theme. Please try again.'
    } finally {
      if (requestGeneration === generation) loading.value = false
    }
  }

  async function saveTheme(theme: Theme) {
    if (!currentUser || loading.value || saving.value) return
    const requestGeneration = generation
    saving.value = true
    error.value = ''
    try {
      const { response } = await apiClient.PUT('/theme', { body: { theme } })
      if (!response.ok) throw new Error('Unable to save theme')
      if (requestGeneration === generation) applyTheme(theme)
    } catch {
      if (requestGeneration === generation) error.value = 'Could not save your theme. Please try again.'
    } finally {
      if (requestGeneration === generation) saving.value = false
    }
  }

  return { preference, loading, saving, error, setUser, loadTheme, saveTheme }
})