import assert from 'node:assert/strict'
import { after, before, beforeEach, test } from 'node:test'
import { fileURLToPath } from 'node:url'
import { createServer } from 'vite'
import { createPinia, setActivePinia } from 'pinia'

const client = {}
globalThis.__themeClient = client

let server
let useThemeStore

before(async () => {
  server = await createServer({
    configFile: false,
    appType: 'custom',
    server: { middlewareMode: true },
    resolve: { alias: { '@': fileURLToPath(new URL('../src', import.meta.url)) } },
    plugins: [{
      name: 'theme-test-client',
      enforce: 'pre',
      resolveId(source) {
        if (source === '@/composables/useApiClient' || source.endsWith('/src/composables/useApiClient')) {
          return '\0theme-test-client'
        }
      },
      load(id) {
        if (id === '\0theme-test-client') return 'export const apiClient = globalThis.__themeClient'
      },
    }],
  })
  ;({ useThemeStore } = await server.ssrLoadModule('/src/stores/theme.ts'))
  globalThis.document = { documentElement: { dataset: {} } }
})

beforeEach(() => {
  setActivePinia(createPinia())
  document.documentElement.dataset = {}
  client.GET = async () => ({ data: { theme: 'system' }, response: { ok: true } })
  client.PUT = async () => ({ response: { ok: true } })
})

after(async () => {
  await server?.close()
  delete globalThis.document
  delete globalThis.__themeClient
})

const flush = () => new Promise((resolve) => setImmediate(resolve))

function deferred() {
  let resolve
  const promise = new Promise((done) => { resolve = done })
  return { promise, resolve }
}

test('loads the signed-in user preference and returns to system on logout', async () => {
  client.GET = async () => ({ data: { theme: 'dark' }, response: { ok: true } })
  const theme = useThemeStore()
  theme.setUser('alice')
  await flush()
  assert.equal(theme.preference, 'dark')
  assert.equal(document.documentElement.dataset.theme, 'dark')

  theme.setUser(null)
  assert.equal(theme.preference, 'system')
  assert.equal(document.documentElement.dataset.theme, undefined)
})

test('saves explicit and system preferences, leaving the old theme on failure', async () => {
  const requests = []
  client.PUT = async (path, options) => {
    requests.push([path, options.body])
    return { response: { ok: true } }
  }
  const theme = useThemeStore()
  theme.setUser('alice')
  await flush()

  await theme.saveTheme('light')
  assert.deepEqual(requests[0], ['/theme', { theme: 'light' }])
  assert.equal(document.documentElement.dataset.theme, 'light')
  await theme.saveTheme('dark')
  assert.equal(document.documentElement.dataset.theme, 'dark')

  client.PUT = async () => ({ response: { ok: false } })
  await theme.saveTheme('system')
  assert.equal(theme.preference, 'dark')
  assert.equal(document.documentElement.dataset.theme, 'dark')
  assert.match(theme.error, /Could not save/)

  client.PUT = async () => ({ response: { ok: true } })
  await theme.saveTheme('system')
  assert.equal(document.documentElement.dataset.theme, undefined)
  assert.equal(theme.error, '')
})

test('reports load failures and allows retrying', async () => {
  client.GET = async () => { throw new Error('offline') }
  const theme = useThemeStore()
  theme.setUser('alice')
  await flush()
  assert.match(theme.error, /Could not load/)
  assert.equal(theme.preference, 'system')

  client.GET = async () => ({ data: { theme: 'light' }, response: { ok: true } })
  await theme.loadTheme()
  assert.equal(theme.error, '')
  assert.equal(theme.preference, 'light')
})

test('ignores stale load and save responses after changing user', async () => {
  const pendingLoad = deferred()
  client.GET = () => pendingLoad.promise
  const theme = useThemeStore()
  theme.setUser('alice')
  theme.setUser(null)
  pendingLoad.resolve({ data: { theme: 'dark' }, response: { ok: true } })
  await flush()
  assert.equal(theme.preference, 'system')

  client.GET = async () => ({ data: { theme: 'light' }, response: { ok: true } })
  theme.setUser('bob')
  await flush()
  const pendingSave = deferred()
  client.PUT = () => pendingSave.promise
  const saving = theme.saveTheme('dark')
  theme.setUser(null)
  pendingSave.resolve({ response: { ok: true } })
  await saving
  assert.equal(theme.preference, 'system')
  assert.equal(document.documentElement.dataset.theme, undefined)
})