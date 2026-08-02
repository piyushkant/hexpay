import { loggedFetch } from "./http";
import { SERVICE_BASE_URLS } from "./config";

// Mirrors backend/bff's WalletProxyController (WalletResponse there), which
// itself mirrors Wallet Service's own shape. Phase 1c: this now calls the
// BFF, not Wallet Service directly, so the label below is "BFF", that's
// genuinely the only service this browser talks to.
export interface Wallet {
  id: string;
  ownerUserId: string;
  balance: number;
}

const SERVICE_NAME = "BFF";
const BASE_URL = SERVICE_BASE_URLS.bff;

export const walletService = {
  openWallet(ownerUserId: string, openingBalance: number): Promise<Wallet> {
    return loggedFetch<Wallet>(SERVICE_NAME, "POST", BASE_URL, "/wallets", {
      ownerUserId,
      openingBalance,
    });
  },

  listWallets(): Promise<Wallet[]> {
    return loggedFetch<Wallet[]>(SERVICE_NAME, "GET", BASE_URL, "/wallets");
  },

  getWallet(id: string): Promise<Wallet> {
    return loggedFetch<Wallet>(SERVICE_NAME, "GET", BASE_URL, `/wallets/${id}`);
  },
};
