import type {
  AuthInteraction,
  Credential,
  CredentialInfo,
  CredentialStore,
  OAuthAuth,
} from "@earendil-works/pi-ai";
import { bridgeDebug, elapsedMillis } from "./debug.js";
import { errorMessageWithCause, withAetherOAuthTransport } from "./network.js";

interface SharedCredentialState {
  credential?: Credential;
  queue: Promise<void>;
}

const sharedCredentialStates = new Map<string, SharedCredentialState>();
export function aetherOAuthAuth(providerId: string, oauth: OAuthAuth | undefined): OAuthAuth | undefined {
  if (!oauth) return undefined;
  if (providerId !== "openai-codex") return oauth;
  return {
    ...oauth,
    login: async (interaction) =>
      withAetherOAuthTransport(providerId, interaction, () =>
        oauth.login({
          ...interaction,
          prompt: (prompt) =>
            interaction.prompt(
              prompt.type === "manual_code"
                ? { ...prompt, placeholder: "http://localhost:..." }
                : prompt,
            ),
          notify: (event) => {
            if (event.type === "auth_url") {
              interaction.notify({
                ...event,
                instructions: "Complete login in the authentication window.",
              });
              return;
            }
            interaction.notify(event);
          },
        }),
      ),
  };
}

export class BridgeCredentialStore implements CredentialStore {
  private readonly state: SharedCredentialState;

  constructor(
    readonly providerId: string,
    providerConfigId: string,
    initialCredential?: Credential,
  ) {
    const existing = sharedCredentialStates.get(providerConfigId);
    if (existing) {
      this.state = existing;
    } else {
      this.state = { credential: initialCredential, queue: Promise.resolve() };
      sharedCredentialStates.set(providerConfigId, this.state);
    }
  }

  async read(providerId: string): Promise<Credential | undefined> {
    if (providerId !== this.providerId) return undefined;
    const startedAt = Date.now();
    bridgeDebug("credential_read_start", { provider_id: providerId });
    await this.state.queue;
    bridgeDebug("credential_read_done", {
      provider_id: providerId,
      has_credential: this.state.credential !== undefined,
      elapsed_ms: elapsedMillis(startedAt),
    });
    return this.state.credential;
  }

  async list(): Promise<readonly CredentialInfo[]> {
    await this.state.queue;
    const credential = this.state.credential;
    return credential ? [{ providerId: this.providerId, type: credential.type }] : [];
  }

  async modify(
    providerId: string,
    fn: (current: Credential | undefined) => Promise<Credential | undefined>,
  ): Promise<Credential | undefined> {
    if (providerId !== this.providerId) return undefined;
    const startedAt = Date.now();
    bridgeDebug("credential_modify_start", { provider_id: providerId });
    let result: Credential | undefined;
    const operation = this.state.queue.then(async () => {
      const next = await fn(this.state.credential);
      if (next !== undefined) this.state.credential = next;
      result = this.state.credential;
    });
    this.state.queue = operation.catch(() => undefined);
    try {
      await operation;
      bridgeDebug("credential_modify_done", {
        provider_id: providerId,
        elapsed_ms: elapsedMillis(startedAt),
      });
    } catch (error) {
      bridgeDebug("credential_modify_failed", {
        provider_id: providerId,
        error: errorMessageWithCause(error),
        elapsed_ms: elapsedMillis(startedAt),
      });
      throw error;
    }
    return result;
  }

  async delete(providerId: string): Promise<void> {
    if (providerId !== this.providerId) return;
    bridgeDebug("credential_delete_start", { provider_id: providerId });
    const operation = this.state.queue.then(() => {
      this.state.credential = undefined;
    });
    this.state.queue = operation.catch(() => undefined);
    await operation;
    bridgeDebug("credential_delete_done", { provider_id: providerId });
  }
}

export async function replaceSharedCredential(
  providerConfigId: string,
  credential: Credential,
): Promise<void> {
  bridgeDebug("shared_credential_replace", { provider_config_id: providerConfigId });
  const existing = sharedCredentialStates.get(providerConfigId);
  if (!existing) {
    sharedCredentialStates.set(providerConfigId, {
      credential,
      queue: Promise.resolve(),
    });
    return;
  }
  const operation = existing.queue.then(() => {
    existing.credential = credential;
  });
  existing.queue = operation.catch(() => undefined);
  await operation;
}

export async function clearSharedCredential(providerConfigId: string): Promise<boolean> {
  bridgeDebug("shared_credential_clear", { provider_config_id: providerConfigId });
  const existing = sharedCredentialStates.get(providerConfigId);
  if (!existing) return false;
  const operation = existing.queue.then(() => {
    existing.credential = undefined;
  });
  existing.queue = operation.catch(() => undefined);
  await operation;
  return true;
}
