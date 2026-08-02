// Phase 1c: the browser now talks to ONLY the BFF. Wallet Service and
// Payment Service still expose their own REST surfaces (useful for testing
// each in isolation, e.g. with curl), but nothing in this app should call
// them directly anymore, that was the temporary shortcut phases 1a/1b
// documented here, now closed.
export const SERVICE_BASE_URLS = {
  bff: "http://localhost:8080",
} as const;
