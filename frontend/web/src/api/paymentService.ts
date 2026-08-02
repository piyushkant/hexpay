import { loggedFetch } from "./http";
import { SERVICE_BASE_URLS } from "./config";
import type { Wallet } from "./walletService";

// Mirrors backend/bff's PaymentProxyController.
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

// GET /payments/{id} on the BFF returns MORE than the raw payment, the
// BFF's one real aggregation (plan.md section 2a): the payment plus both
// wallets, fetched concurrently, combined into one response. Not used by
// the UI yet, kept here so the type honestly matches what the endpoint
// actually returns.
export interface PaymentDetail {
  payment: Payment;
  fromWallet: Wallet | null;
  toWallet: Wallet | null;
}

const SERVICE_NAME = "BFF";
const BASE_URL = SERVICE_BASE_URLS.bff;

export const paymentService = {
  // The idempotency key is generated HERE, client-side, and held stable for
  // this one logical attempt, exactly the point of client-facing
  // idempotency (plan.md section 3d): if this call is retried (network
  // blip, double click), the same key goes out both times, and the server
  // returns the original payment instead of creating a duplicate transfer.
  // The BFF does not check this itself, it only forwards it to Payment
  // Service, which owns the real uniqueness constraint.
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

  getPaymentDetail(id: string): Promise<PaymentDetail> {
    return loggedFetch<PaymentDetail>(SERVICE_NAME, "GET", BASE_URL, `/payments/${id}`);
  },
};
