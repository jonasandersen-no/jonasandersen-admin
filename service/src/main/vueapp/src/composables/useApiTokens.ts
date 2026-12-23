import useApiClient from "@/composables/useApiClient.ts";
import type {components} from "@/generated/api.ts";

export const useApiTokens = () => {
  const client = useApiClient()

  const tokens = async () => {
    return await client.GET('/api-tokens')
  }

  const createToken = async (body: components['schemas']['CreateApiTokenRequest']) => {
    return await client.POST('/api-tokens', {body})
  }

  const deleteToken = async (tokenId: string) => {
    return await client.DELETE('/api-tokens/{tokenId}', {
      params: {path: {tokenId}},
    })
  }

  return {tokens, createToken, deleteToken}
}
