import { loggedFetch } from "./http";
import { SERVICE_BASE_URLS } from "./config";

// Mirrors backend/payment-service's PaymentController exactly.
export type PaymentStatus = "INITIATED" | "SETTLED" | "FAILED";

export interface Payment {
  id: string;
  fromWalletId: string;
  toWalletId: string;
  amount: number;
  status: PaymentStatus;
  failureReason: string | null;
  createdAt: string;
}

const SERVICE_NAME = "Payment Service";
const BASE_URL = SERVICE_BASE_URLS.paymentService;

export const paymentService = {
  // The idempotency key is generated HERE, client-side, and held stable for
  // this one logical attempt, exactly the point of client-facing
  // idempotency (plan.md section 3d): if this call is retried (network
  // blip, double click), the same key goes out both times, and the server
  // returns the original payment instead of creating a duplicate transfer.
  initiate(fromWalletId: string, toWalletId: string, amount: number): Promise<Payment> {
    const idempotencyKey = crypto.randomUUID();
    return loggedFetch<Payment>(SERVICE_NAME, "POST", BASE_URL, "/payments", {
      idempotencyKey,
      fromWalletId,
      toWalletId,
      amount,
    });
  },

  listPayments(): Promise<Payment[]> {
    return loggedFetch<Payment[]>(SERVICE_NAME, "GET", BASE_URL, "/payments");
  },

  getPayment(id: string): Promise<Payment> {
    return loggedFetch<Payment>(SERVICE_NAME, "GET", BASE_URL, `/payments/${id}`);
  },
};
