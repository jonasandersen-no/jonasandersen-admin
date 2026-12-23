<script setup lang="ts">
import {onMounted, ref} from "vue";
import {useApiTokens} from "@/composables/useApiTokens.ts";
import type {components} from "@/generated/api.ts";

type ApiToken = components['schemas']['GetApiTokenResponse']

const service = useApiTokens()
const data = ref<ApiToken[]>([])
const loading = ref(true)
const creating = ref(false)
const deletingTokenId = ref<string | null>(null)
const listError = ref('')
const actionError = ref('')
const tokenName = ref('')
const expirationChoice = ref<'90-days' | 'never' | 'custom'>('90-days')
const customExpiresAt = ref('')
const createdSecret = ref<string | null>(null)
const copyStatus = ref('')

onMounted(() => {
  void loadTokens()
})

async function loadTokens() {
  loading.value = true
  listError.value = ''

  try {
    const {data: tokens, error} = await service.tokens()
    if (error || !tokens) {
      listError.value = 'Could not load API tokens. Please try again.'
      return
    }
    data.value = tokens
  } catch {
    listError.value = 'Could not load API tokens. Please try again.'
  } finally {
    loading.value = false
  }
}

async function createToken() {
  const name = tokenName.value.trim()
  const expiration =
    expirationChoice.value === '90-days'
      ? new Date(Date.now() + 90 * 24 * 60 * 60 * 1000)
      : expirationChoice.value === 'custom'
        ? new Date(customExpiresAt.value)
        : null

  actionError.value = ''
  copyStatus.value = ''

  if (!name || name.length > 255) {
    actionError.value = 'Enter a name between 1 and 255 characters.'
    return
  }
  if (
    expirationChoice.value === 'custom'
    && (!customExpiresAt.value || !expiration || Number.isNaN(expiration.getTime()) || expiration.getTime() <= Date.now())
  ) {
    actionError.value = 'Choose an expiration time in the future.'
    return
  }
  if (createdSecret.value) {
    actionError.value = 'Dismiss the displayed token before creating another one.'
    return
  }

  creating.value = true
  try {
    const {data: created, error} = await service.createToken({
      name,
      expiresAt: expiration?.toISOString() ?? null,
    })
    if (error || !created) {
      actionError.value = 'Could not create the API token. Please try again.'
      return
    }

    data.value = [{
      id: created.id,
      name: created.name,
      createdAt: created.createdAt,
      expiresAt: created.expiresAt,
    }, ...data.value]
    createdSecret.value = created.token
    tokenName.value = ''
    expirationChoice.value = '90-days'
    customExpiresAt.value = ''
  } catch {
    actionError.value = 'Could not create the API token. Please try again.'
  } finally {
    creating.value = false
  }
}

async function deleteToken(token: ApiToken) {
  if (deletingTokenId.value || !window.confirm(`Delete the API token “${token.name}”?`)) {
    return
  }

  actionError.value = ''
  deletingTokenId.value = token.id
  try {
    const {error} = await service.deleteToken(token.id)
    if (error) {
      actionError.value = 'Could not delete the API token. Please try again.'
      return
    }
    data.value = data.value.filter((item) => item.id !== token.id)
  } catch {
    actionError.value = 'Could not delete the API token. Please try again.'
  } finally {
    deletingTokenId.value = null
  }
}

async function copyToken() {
  if (!createdSecret.value) return

  try {
    await navigator.clipboard.writeText(createdSecret.value)
    copyStatus.value = 'Token copied to clipboard.'
  } catch {
    copyStatus.value = 'Copy failed. Select and copy the token manually.'
  }
}
</script>

<template>
  <section class="api-tokens__create" aria-labelledby="api-tokens-create-title">
    <h3 id="api-tokens-create-title">Create API token</h3>
    <form class="api-tokens__form" @submit.prevent="createToken">
      <fieldset :disabled="creating || !!createdSecret">
        <label>
          Name
          <input v-model="tokenName" type="text" maxlength="255" required autocomplete="off">
        </label>
        <label>
          Expires
          <select v-model="expirationChoice">
            <option value="90-days">In 90 days (default)</option>
            <option value="never">Never</option>
            <option value="custom">Choose date and time</option>
          </select>
        </label>
        <label v-if="expirationChoice === 'custom'">
          Expiration date and time
          <input v-model="customExpiresAt" type="datetime-local" required>
        </label>
        <button class="btn" type="submit">{{ creating ? 'Creating…' : 'Create token' }}</button>
      </fieldset>
    </form>
    <p v-if="createdSecret" class="api-tokens__secret" role="status">
      <strong>Copy this token now. It will not be shown again.</strong>
      <code>{{ createdSecret }}</code>
      <span class="api-tokens__secret-actions">
        <button class="btn" type="button" @click="copyToken">Copy token</button>
        <button class="btn" type="button" @click="createdSecret = null; copyStatus = ''">Dismiss</button>
      </span>
      <span v-if="copyStatus" aria-live="polite">{{ copyStatus }}</span>
    </p>
    <p v-if="actionError" class="api-tokens__error" role="alert">{{ actionError }}</p>
  </section>

  <p v-if="listError" class="api-tokens__error" role="alert">
    {{ listError }}
    <button class="btn" type="button" @click="loadTokens">Retry</button>
  </p>

  <div class="api-tokens__table-container" role="region" aria-label="API tokens" tabindex="0">
    <table class="api-tokens__table">
      <thead>
      <tr>
        <th scope="col">Id</th>
        <th scope="col">Name</th>
        <th scope="col">Created</th>
        <th scope="col">Expires</th>
        <th scope="col"><span class="visually-hidden">Actions</span></th>
      </tr>
      </thead>
      <tbody>
      <tr v-for="token in data" :key="token.id">
        <td>{{ token.id }}</td>
        <td>{{ token.name }}</td>
        <td>{{ token.createdAt }}</td>
        <td>{{ token.expiresAt ?? 'Never' }}</td>
        <td>
          <button
            type="button"
            :aria-label="`Delete token ${token.name}`"
            :disabled="!!deletingTokenId"
            @click="deleteToken(token)"
            class="btn api-tokens__delete-button"
          >{{ deletingTokenId === token.id ? 'Deleting…' : 'Delete' }}</button>
        </td>
      </tr>
      <tr v-if="loading">
        <td colspan="5" class="api-tokens__table-message">Loading API tokens…</td>
      </tr>
      <tr v-else-if="!listError && data.length === 0">
        <td colspan="5" class="api-tokens__table-message">No API tokens yet.</td>
      </tr>
      </tbody>
    </table>
  </div>
</template>

<style scoped>
.api-tokens__create {
  margin-bottom: 1.5rem;
}

.api-tokens__create h3 {
  margin-bottom: 0.75rem;
}

.api-tokens__form fieldset {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 0.75rem;
  border: 0;
}

.api-tokens__form label {
  display: grid;
  flex: 1 1 14rem;
  gap: 0.25rem;
}

.api-tokens__form input {
  width: 100%;
}

.api-tokens__form select {
  width: 100%;
  padding: 0.6rem 0.9rem;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  background: var(--color-background);
  color: var(--color-text);
  font: inherit;
  line-height: normal;
  cursor: pointer;
}

.api-tokens__form select:focus-visible {
  outline: 2px solid var(--color-primary);
  outline-offset: 1px;
}

.api-tokens__form select:disabled {
  cursor: not-allowed;
}

.api-tokens__secret {
  display: grid;
  gap: 0.5rem;
  margin-top: 1rem;
  padding: 1rem;
  border: 1px solid var(--color-border);
  border-radius: 0.5rem;
  background: color-mix(in srgb, var(--color-primary) 8%, var(--color-background));
}

.api-tokens__secret code {
  overflow-wrap: anywhere;
  color: var(--color-text);
}

.api-tokens__secret-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.api-tokens__error {
  margin: 0.75rem 0;
  color: #d64545;
}

.api-tokens__delete-button {
  background: #b42318;
}

.api-tokens__table-message {
  text-align: center;
}

.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

.api-tokens__table-container {
  max-width: 1200px;
  overflow-x: auto;
  border: 1px solid var(--color-border);
  border-radius: 0.75rem;
}

.api-tokens__table {
  width: 100%;
  min-width: 720px;
  border-collapse: collapse;
  color: var(--color-text);
  text-align: left;
}

.api-tokens__table th,
.api-tokens__table td {
  padding: 1rem 1.25rem;
  white-space: nowrap;
}

.api-tokens__table th {
  border-bottom: 1px solid var(--color-border);
  font-size: 0.8rem;
  font-weight: 600;
  letter-spacing: 0.04em;
  text-transform: uppercase;
}

.api-tokens__table tbody tr:not(:last-child) {
  border-bottom: 1px solid var(--color-border);
}

.api-tokens__table tbody tr:hover {
  background-color: color-mix(in srgb, var(--color-primary) 8%, var(--color-background));
}
</style>