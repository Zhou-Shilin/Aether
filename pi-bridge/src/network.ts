import { AsyncLocalStorage } from "node:async_hooks";
import { readFileSync } from "node:fs";
import type { AuthInteraction } from "@earendil-works/pi-ai";
import {
  bridgeDebug,
  bridgeDiagnostic,
  elapsedMillis,
  sanitizeUrl,
} from "./debug.js";

const AETHER_LOOPBACK_OAUTH_CALLBACK_HOST = "127.0.0.1";
const OAUTH_FETCH_MAX_ATTEMPTS = 3;
let oauthTransportQueue: Promise<void> = Promise.resolve();

export interface FetchAttemptTracker {
  lastFetchError?: string;
}

export const fetchAttemptContext = new AsyncLocalStorage<FetchAttemptTracker>();

function readResolvNameserversSafe(): string[] {
  try {
    const content = readFileSync("/etc/resolv.conf", "utf8");
    const servers: string[] = [];
    for (const line of content.split(/\r?\n/)) {
      const trimmed = line.trim();
      if (!trimmed || trimmed.startsWith("#") || trimmed.startsWith(";")) continue;
      const match = /^nameserver\s+(\S+)/i.exec(trimmed);
      if (match?.[1] && !servers.includes(match[1])) {
        servers.push(match[1]);
        if (servers.length >= 4) break;
      }
    }
    return servers;
  } catch {
    return [];
  }
}

function extractNetworkErrorFields(error: unknown): {
  code?: string;
  errno?: string;
  syscall?: string;
  host?: string;
} {
  const seen = new Set<object>();
  const pending: unknown[] = [error];
  let code: string | undefined;
  let errno: string | undefined;
  let syscall: string | undefined;
  let host: string | undefined;
  while (pending.length > 0 && seen.size < 32) {
    const current = pending.shift();
    if (!current || typeof current !== "object" || seen.has(current)) continue;
    seen.add(current);
    const record = current as {
      code?: unknown;
      errno?: unknown;
      syscall?: unknown;
      address?: unknown;
      hostname?: unknown;
      port?: unknown;
      cause?: unknown;
      reason?: unknown;
      errors?: unknown;
    };
    if (!code && (typeof record.code === "string" || typeof record.code === "number")) {
      const value = String(record.code).trim();
      if (value) code = value;
    }
    if (!errno && (typeof record.errno === "string" || typeof record.errno === "number")) {
      const value = String(record.errno).trim();
      if (value) errno = value;
    }
    if (!syscall && typeof record.syscall === "string" && record.syscall.trim()) {
      syscall = record.syscall.trim();
    }
    if (!host) {
      const candidate = [record.hostname ?? record.address, record.port]
        .filter((value) => typeof value === "string" || typeof value === "number")
        .map(String)
        .filter(Boolean)
        .join(":");
      if (candidate) host = candidate;
    }
    pending.push(record.cause, record.reason);
    if (Array.isArray(record.errors)) pending.push(...record.errors);
  }
  return { code, errno, syscall, host };
}

export function errorMessageWithCause(error: unknown): string {
  const messages: string[] = [];
  const seen = new Set<object>();
  const pending: unknown[] = [error];
  while (pending.length > 0 && seen.size < 32) {
    const current = pending.shift();
    if (!current || typeof current !== "object" || seen.has(current)) continue;
    seen.add(current);
    const record = current as {
      name?: unknown;
      message?: unknown;
      code?: unknown;
      errno?: unknown;
      syscall?: unknown;
      address?: unknown;
      hostname?: unknown;
      port?: unknown;
      status?: unknown;
      statusCode?: unknown;
      cause?: unknown;
      reason?: unknown;
      errors?: unknown;
    };
    const message = typeof record.message === "string" ? record.message.trim() : "";
    const code = typeof record.code === "string" || typeof record.code === "number"
      ? String(record.code).trim()
      : "";
    const errno = typeof record.errno === "string" || typeof record.errno === "number"
      ? String(record.errno).trim()
      : "";
    const syscall = typeof record.syscall === "string" ? record.syscall.trim() : "";
    const status = typeof record.status === "number"
      ? `HTTP ${record.status}`
      : typeof record.statusCode === "number"
        ? `HTTP ${record.statusCode}`
        : "";
    const host = [record.hostname ?? record.address, record.port]
      .filter((value) => typeof value === "string" || typeof value === "number")
      .map(String)
      .filter(Boolean)
      .join(":");
    const context = [status, code, errno !== code ? errno : "", syscall, host]
      .filter((value) => value && !message.includes(value))
      .join(", ");
    const fallbackLabel = typeof record.name === "string" && record.name.trim() && record.name !== "Error"
      ? record.name.trim()
      : "Network request failed";
    const detail = context
      ? `${message || fallbackLabel} (${context})`
      : message;
    if (detail && !messages.includes(detail)) messages.push(detail);
    pending.push(record.cause, record.reason);
    if (Array.isArray(record.errors)) pending.push(...record.errors);
  }
  if (messages.length > 0) return messages.join(": ");
  return error instanceof Error ? error.name : String(error);
}

function fetchWithDetailedErrors(
  fetchImplementation: typeof fetch,
  onError?: (detail: string) => void,
): typeof fetch {
  return async (input, init) => {
    const url = fetchUrl(input);
    const safeUrl = sanitizeUrl(url);
    const method = typeof init?.method === "string" ? init.method : "GET";
    const startedAt = Date.now();
    const tracker = fetchAttemptContext.getStore();
    bridgeDebug("fetch_start", { method, url: safeUrl });
    try {
      const response = await fetchImplementation(input, init);
      const elapsedMs = elapsedMillis(startedAt);
      if (tracker && response.ok) {
        tracker.lastFetchError = undefined;
      }
      bridgeDebug("fetch_end", {
        method,
        url: safeUrl,
        status: response.status,
        elapsed_ms: elapsedMs,
      });
      if (!response.ok) {
        const requestId = response.headers.get("x-request-id") ?? response.headers.get("request-id") ?? "";
        bridgeDiagnostic("fetch_http_error", {
          method,
          url: safeUrl,
          status: response.status,
          elapsed_ms: elapsedMs,
          ...(requestId ? { x_request_id: requestId } : {}),
        });
      }
      return response;
    } catch (error) {
      const detail = errorMessageWithCause(error);
      const elapsedMs = elapsedMillis(startedAt);
      const aborted = Boolean(init?.signal?.aborted);
      const networkFields = extractNetworkErrorFields(error);
      const eventDetails: Record<string, unknown> = {
        method,
        url: safeUrl,
        error: detail,
        aborted,
        elapsed_ms: elapsedMs,
        ...(networkFields.code ? { code: networkFields.code } : {}),
        ...(networkFields.errno && networkFields.errno !== networkFields.code
          ? { errno: networkFields.errno }
          : {}),
        ...(networkFields.syscall ? { syscall: networkFields.syscall } : {}),
        ...(networkFields.host ? { host: networkFields.host } : {}),
      };
      if (!aborted) {
        if (tracker) tracker.lastFetchError = detail;
        const resolvNameservers = readResolvNameserversSafe();
        if (resolvNameservers.length > 0) {
          eventDetails.resolv_nameservers = resolvNameservers;
        }
        bridgeDiagnostic("fetch_error", eventDetails);
      } else {
        bridgeDebug("fetch_error", eventDetails);
      }
      onError?.(detail);
      if (error instanceof Error && detail === error.message) throw error;
      throw new Error(detail, { cause: error });
    }
  };
}

globalThis.fetch = fetchWithDetailedErrors(globalThis.fetch.bind(globalThis));

function fetchUrl(input: string | URL | Request): string {
  if (typeof input === "string") return input;
  if (input instanceof URL) return input.toString();
  return input.url;
}

export async function withAetherOAuthTransport<T>(
  providerId: string,
  interaction: AuthInteraction,
  login: () => Promise<T>,
): Promise<T> {
  if (providerId !== "openai-codex") return login();

  const previousOperation = oauthTransportQueue;
  let releaseTransport: () => void = () => undefined;
  oauthTransportQueue = new Promise<void>((resolve) => {
    releaseTransport = resolve;
  });
  await previousOperation;

  const previousCallbackHost = process.env.PI_OAUTH_CALLBACK_HOST;
  const originalFetch = globalThis.fetch;
  process.env.PI_OAUTH_CALLBACK_HOST = AETHER_LOOPBACK_OAUTH_CALLBACK_HOST;
  globalThis.fetch = async (input, init) => {
    const url = fetchUrl(input);
    if (!url.startsWith("https://auth.openai.com/")) {
      return originalFetch(input, init);
    }
    let lastError: unknown;
    for (let attempt = 1; attempt <= OAUTH_FETCH_MAX_ATTEMPTS; attempt += 1) {
      try {
        return await originalFetch(input, init);
      } catch (error) {
        if (init?.signal?.aborted) throw error;
        lastError = error;
        if (attempt >= OAUTH_FETCH_MAX_ATTEMPTS) break;
        interaction.notify({
          type: "progress",
          message: `OpenAI login network retry ${attempt + 1}/${OAUTH_FETCH_MAX_ATTEMPTS}.`,
        });
        await new Promise((resolve) => setTimeout(resolve, attempt * 750));
      }
    }
    throw new Error(
      `OpenAI Codex OAuth network request failed after ${OAUTH_FETCH_MAX_ATTEMPTS} attempts`,
      { cause: lastError },
    );
  };

  try {
    return await login();
  } finally {
    globalThis.fetch = originalFetch;
    if (previousCallbackHost === undefined) {
      delete process.env.PI_OAUTH_CALLBACK_HOST;
    } else {
      process.env.PI_OAUTH_CALLBACK_HOST = previousCallbackHost;
    }
    releaseTransport();
  }
}
