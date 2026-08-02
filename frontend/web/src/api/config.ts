// One base URL per backend service. Deliberately NOT a single "API base
// URL": until the BFF exists (phase 1c), the web app talks to Wallet
// Service directly, which is an honest, temporary shortcut, not the final
// architecture (plan.md section 1: "the BFF cannot just read Wallet's
// database directly", and by extension, the browser shouldn't call core
// services directly once a BFF exists either). When the BFF lands, swap
// this file to point everything at it instead.
export const SERVICE_BASE_URLS = {
  walletService: "http://localhost:8081",
  // paymentService: "http://localhost:8082", // phase 1b
  // bff: "http://localhost:8080",            // phase 1c, will replace the above
} as const;
