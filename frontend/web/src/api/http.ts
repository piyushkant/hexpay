import { useActivityLogStore } from "../stores/activityLog";

// Wraps fetch so EVERY call made through it is automatically logged to the
// activity log store: when it starts, how long it took, and whether it
// succeeded. This is what makes "tap something, see what service was
// called" work, the logging is not sprinkled through the UI code, it lives
// once, here, and every API client (walletService.ts, and future
// paymentService.ts / bff.ts) gets it for free.
export async function loggedFetch<T>(
  service: string,
  method: string,
  baseUrl: string,
  path: string,
  body?: unknown,
): Promise<T> {
  const log = useActivityLogStore();
  const entryId = log.start(service, method, path);
  const startedAt = performance.now();

  try {
    const response = await fetch(`${baseUrl}${path}`, {
      method,
      headers: body !== undefined ? { "Content-Type": "application/json" } : undefined,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });

    if (!response.ok) {
      const text = await response.text().catch(() => "");
      log.fail(entryId, startedAt, text || response.statusText, response.status);
      throw new Error(`${method} ${path} failed: ${response.status} ${response.statusText}`);
    }

    if (response.status === 204) {
      log.succeed(entryId, response.status, startedAt);
      return undefined as T;
    }

    const data = (await response.json()) as T;
    log.succeed(entryId, response.status, startedAt, summarize(data));
    return data;
  } catch (e) {
    if (e instanceof Error && e.message.startsWith(`${method} ${path} failed`)) {
      throw e; // already logged above
    }
    // Network-level failure (service not running, CORS, etc.), never reached
    // the server at all.
    log.fail(entryId, startedAt, e instanceof Error ? e.message : "Network error");
    throw e;
  }
}

function summarize(data: unknown): string | undefined {
  if (Array.isArray(data)) return `${data.length} item(s)`;
  if (data && typeof data === "object" && "id" in data) return `id=${(data as { id: unknown }).id}`;
  return undefined;
}
