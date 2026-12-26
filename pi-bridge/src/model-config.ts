import {
  defaultProviderAuthContext,
  hasApi,
  type AuthContext,
  type Credential,
  type Model,
  type Provider,
} from "@earendil-works/pi-ai";
import { builtinProviders } from "@earendil-works/pi-ai/providers/all";
import { bridgeDebug } from "./debug.js";
import { aetherOAuthAuth } from "./credentials.js";

const DEFAULT_AGENT_RETRY_MAX_RETRIES = 5;

export type JsonObject = Record<string, unknown>;

export interface ModelConfig {
  provider_type: string;
  provider_config_id: string;
  pi_provider_id: string;
  pi_api: string;
  model_id: string;
  base_url: string;
  api_key?: string;
  custom_headers?: Record<string, string>;
  service_tier?: string;
  compatibility_mode?: boolean;
  supports_developer_role?: boolean;
  reasoning?: boolean;
  thinking_level_map?: Record<string, string | null>;
  models_dev?: ModelsDevMetadata;
  context_window?: number;
  max_tokens?: number;
  timeout_ms?: number;
  max_retries?: number;
  max_retry_delay_ms?: number;
  auth_method?: "api_key" | "oauth" | "ambient";
  oauth_credential?: JsonObject;
  provider_env?: Record<string, string>;
  faux_response?: string;
  faux_tool_calls?: Array<{ name: string; arguments: JsonObject; id?: string }>;
  faux_tokens_per_second?: number;
}

export interface ModelsDevMetadata {
  reasoning?: boolean;
  thinking_levels?: PiThinkingLevel[];
  context_window?: number;
  max_tokens?: number;
  input?: Array<"text" | "image">;
}

type PiThinkingLevel = "off" | "minimal" | "low" | "medium" | "high" | "xhigh" | "max";

const PI_THINKING_LEVELS: readonly PiThinkingLevel[] = [
  "off", "minimal", "low", "medium", "high", "xhigh", "max",
];
const GOOGLE_THINKING_WIRE_LEVELS = new Set<string>(["minimal", "low", "medium", "high"]);

export const builtinProviderById = new Map(
  builtinProviders().map((provider) => {
    const oauth = aetherOAuthAuth(provider.id, provider.auth.oauth);
    return [
      provider.id,
      oauth
        ? {
            ...provider,
            auth: {
              ...provider.auth,
              oauth,
            },
          }
        : provider,
    ];
  }),
);
export function asObject(value: unknown): JsonObject {
  return value && typeof value === "object" && !Array.isArray(value) ? (value as JsonObject) : {};
}

export function asString(value: unknown, fallback = ""): string {
  return typeof value === "string" ? value : fallback;
}

export function asNumber(value: unknown, fallback: number): number {
  return typeof value === "number" && Number.isFinite(value) ? value : fallback;
}

export function asBoolean(value: unknown, fallback: boolean): boolean {
  return typeof value === "boolean" ? value : fallback;
}

export function normalizeBaseUrlForComparison(value: string | undefined): string {
  const trimmed = (value ?? "").trim();
  if (!trimmed) return "";
  try {
    const url = new URL(trimmed);
    url.pathname = url.pathname.replace(/\/+$/, "");
    return url.toString();
  } catch {
    return trimmed.replace(/\/+$/, "");
  }
}

export function isCustomResponsesEndpoint(
  model: Model<string>,
  configuredBaseUrl: string | undefined,
  defaultBaseUrl: string | undefined,
): model is Model<"openai-responses"> {
  const configured = normalizeBaseUrlForComparison(configuredBaseUrl);
  return (
    hasApi(model, "openai-responses") &&
    configured.length > 0 &&
    configured !== normalizeBaseUrlForComparison(defaultBaseUrl)
  );
}

export function normalizeHeaders(value: unknown): Record<string, string> {
  const inputHeaders = asObject(value);
  const headers: Record<string, string> = {};
  for (const [key, rawValue] of Object.entries(inputHeaders)) {
    if (!key.trim()) continue;
    if (typeof rawValue === "string") headers[key] = rawValue;
  }
  return headers;
}

function normalizeThinkingLevelMap(rawValue: unknown): Record<string, string | null> | undefined {
  const raw = asObject(rawValue);
  if (!raw || Object.keys(raw).length === 0) return undefined;
  const result: Record<string, string | null> = {};
  for (const [key, value] of Object.entries(raw)) {
    if (value === null) {
      result[key] = null;
    } else if (typeof value === "string") {
      result[key] = value;
    }
  }
  return Object.keys(result).length > 0 ? result : undefined;
}

function positiveInteger(value: unknown): number | undefined {
  return typeof value === "number" && Number.isFinite(value) && value > 0 ? Math.floor(value) : undefined;
}

function normalizeModelsDevMetadata(rawValue: unknown): ModelsDevMetadata | undefined {
  const raw = asObject(rawValue);
  if (Object.keys(raw).length === 0) return undefined;
  const metadata: ModelsDevMetadata = {};
  if (typeof raw.reasoning === "boolean") metadata.reasoning = raw.reasoning;
  if (Array.isArray(raw.thinking_levels)) {
    const levels = new Set(raw.thinking_levels.map((level) => asString(level).trim().toLowerCase()));
    metadata.thinking_levels = PI_THINKING_LEVELS.filter((level) => levels.has(level));
  }
  const contextWindow = positiveInteger(raw.context_window);
  if (contextWindow) metadata.context_window = contextWindow;
  const maxTokens = positiveInteger(raw.max_tokens);
  if (maxTokens) metadata.max_tokens = maxTokens;
  if (Array.isArray(raw.input)) {
    const input = new Set(raw.input.map((entry) => asString(entry).trim().toLowerCase()));
    metadata.input = input.has("image") ? ["text", "image"] : ["text"];
  }
  return Object.keys(metadata).length > 0 ? metadata : undefined;
}

/**
 * Rebuild Pi's per-level support map from the levels models.dev reports.
 *
 * Pi treats a level as supported unless it maps to null, except xhigh/max,
 * which need an explicit wire value. Existing wire values are kept because
 * they encode transport-specific spellings; levels models.dev reports
 * without one are sent under their own name. The off entry is left alone:
 * the host decides it separately (models.dev "none" effort or toggle).
 */
function modelsDevThinkingLevelMap(
  model: Model<string>,
  levels: readonly PiThinkingLevel[] | undefined,
): Record<string, string | null> | undefined {
  const supported = new Set(levels ?? []);
  // Without an explicit effort list (budget-token or toggle-only models)
  // models.dev cannot say which levels exist, so Pi's defaults stay.
  if (!PI_THINKING_LEVELS.some((level) => level !== "off" && supported.has(level))) return undefined;
  const base = (model.thinkingLevelMap ?? {}) as Record<string, string | null | undefined>;
  const googleTransport = model.api.startsWith("google");
  const result: Record<string, string | null> = {};
  if (base.off !== undefined) result.off = base.off;
  for (const level of PI_THINKING_LEVELS) {
    if (level === "off") continue;
    const existing = base[level];
    if (!supported.has(level)) {
      result[level] = null;
    } else if (typeof existing === "string") {
      result[level] = existing;
    } else if (googleTransport && !GOOGLE_THINKING_WIRE_LEVELS.has(level)) {
      result[level] = null;
    } else if (existing === null || level === "xhigh" || level === "max") {
      result[level] = level;
    }
  }
  return result;
}

export function applyModelsDevMetadata(model: Model<string>, metadata: ModelsDevMetadata | undefined): Model<string> {
  if (!metadata) return model;
  const next = { ...model } as Model<string> & Record<string, unknown>;
  if (metadata.reasoning !== undefined) next.reasoning = metadata.reasoning;
  if (metadata.context_window) next.contextWindow = metadata.context_window;
  if (metadata.max_tokens) next.maxTokens = metadata.max_tokens;
  if (metadata.input) next.input = metadata.input;
  const thinkingLevelMap = modelsDevThinkingLevelMap(next, metadata.thinking_levels);
  if (thinkingLevelMap) next.thinkingLevelMap = thinkingLevelMap;
  return next;
}

export function withExplicitThinkingLevelMap(
  model: Model<string>,
  thinkingLevelMap: Record<string, string | null> | undefined,
): Model<string> {
  if (!thinkingLevelMap) return model;
  return {
    ...model,
    thinkingLevelMap: {
      ...(model.thinkingLevelMap ?? {}),
      ...thinkingLevelMap,
    },
  } as Model<string>;
}

/**
 * Serve the configured model from the provider's catalog so every Pi lookup
 * by id (session restore, extensions, compaction) sees the same
 * host-resolved metadata instead of the bundled catalog entry.
 */
export function providerServingModel(provider: Provider, model: Model<string>): Provider {
  return {
    ...provider,
    getModels: () => {
      const models = provider.getModels();
      let replaced = false;
      const merged = models.map((candidate) => {
        if (candidate.id !== model.id) return candidate;
        replaced = true;
        return model;
      });
      return replaced ? merged : [...merged, model];
    },
  } as Provider;
}

export function normalizeModelConfig(rawValue: unknown): ModelConfig {
  const raw = asObject(rawValue);
  const providerType = asString(raw.provider_type).trim();
  const providerConfigId = asString(raw.provider_config_id).trim();
  const piProviderId = asString(raw.pi_provider_id).trim();
  const piApi = asString(raw.pi_api).trim();
  const modelId = asString(raw.model_id).trim();
  const baseUrl = asString(raw.base_url).trim();
  if (!providerType) throw new Error("model_config.provider_type is required.");
  if (!providerConfigId) throw new Error("model_config.provider_config_id is required.");
  if (!piProviderId) throw new Error("model_config.pi_provider_id is required.");
  if (!piApi) throw new Error("model_config.pi_api is required.");
  if (!modelId) throw new Error("model_config.model_id is required.");
  if (providerType !== "faux" && providerType !== "builtin" && !baseUrl) {
    throw new Error("model_config.base_url is required.");
  }
  const authMethod = asString(raw.auth_method).trim();
  bridgeDebug("model_config_normalized", {
    provider_type: providerType,
    pi_provider_id: piProviderId,
    pi_api: piApi,
    model_id: modelId,
    base_url: baseUrl,
    auth_method: authMethod || "api_key",
    has_api_key: asString(raw.api_key) !== "",
    custom_header_names: Object.keys(normalizeHeaders(raw.custom_headers)),
    timeout_ms: asNumber(raw.timeout_ms, 360000),
    max_retries: Math.max(0, asNumber(raw.max_retries, DEFAULT_AGENT_RETRY_MAX_RETRIES)),
    max_retry_delay_ms: asNumber(raw.max_retry_delay_ms, 60000),
    reasoning: asBoolean(raw.reasoning, false),
  });
  return {
    provider_type: providerType,
    provider_config_id: providerConfigId,
    pi_provider_id: piProviderId,
    pi_api: piApi,
    model_id: modelId,
    base_url: baseUrl,
    api_key: asString(raw.api_key),
    custom_headers: normalizeHeaders(raw.custom_headers),
    service_tier: asString(raw.service_tier).trim() || undefined,
    compatibility_mode: asBoolean(raw.compatibility_mode, false),
    supports_developer_role: raw.supports_developer_role === false ? false : undefined,
    reasoning: asBoolean(raw.reasoning, false),
    thinking_level_map: normalizeThinkingLevelMap(raw.thinking_level_map),
    models_dev: normalizeModelsDevMetadata(raw.models_dev),
    context_window: asNumber(raw.context_window, 128000),
    max_tokens: asNumber(raw.max_tokens, 16384),
    timeout_ms: asNumber(raw.timeout_ms, 360000),
    max_retries: Math.max(0, asNumber(raw.max_retries, DEFAULT_AGENT_RETRY_MAX_RETRIES)),
    max_retry_delay_ms: asNumber(raw.max_retry_delay_ms, 60000),
    auth_method:
      authMethod === "oauth" || authMethod === "ambient" ? authMethod : "api_key",
    oauth_credential: asObject(raw.oauth_credential),
    provider_env: normalizeHeaders(raw.provider_env),
    faux_response: asString(raw.faux_response),
    faux_tool_calls: normalizeFauxToolCalls(raw.faux_tool_calls),
    faux_tokens_per_second: asNumber(raw.faux_tokens_per_second, 0),
  };
}

function isOAuthCredential(value: JsonObject): value is JsonObject & {
  access: string;
  refresh: string;
  expires: number;
} {
  return (
    typeof value.access === "string" &&
    typeof value.refresh === "string" &&
    typeof value.expires === "number"
  );
}

export function credentialForConfig(config: ModelConfig): Credential | undefined {
  if (config.auth_method === "oauth" && isOAuthCredential(config.oauth_credential ?? {})) {
    return {
      type: "oauth",
      ...config.oauth_credential,
    } as Credential;
  }
  if (config.auth_method === "api_key" && (config.api_key || Object.keys(config.provider_env ?? {}).length > 0)) {
    return {
      type: "api_key",
      key: config.api_key || undefined,
      env: config.provider_env,
    };
  }
  return undefined;
}

export function authContextFor(config: ModelConfig): AuthContext {
  const fallback = defaultProviderAuthContext();
  const configuredEnv = config.provider_env ?? {};
  return {
    env: async (name) => configuredEnv[name] ?? fallback.env(name),
    fileExists: (path) => fallback.fileExists(path),
  };
}

function normalizeFauxToolCalls(rawValue: unknown): Array<{ name: string; arguments: JsonObject; id?: string }> {
  if (!Array.isArray(rawValue)) return [];
  return rawValue.flatMap((rawCall) => {
    const raw = asObject(rawCall);
    const name = asString(raw.name, asString(raw.tool_name)).trim();
    if (!name) return [];
    return [
      {
        name,
        arguments: asObject(raw.arguments),
        id: asString(raw.id).trim() || undefined,
      },
    ];
  });
}
