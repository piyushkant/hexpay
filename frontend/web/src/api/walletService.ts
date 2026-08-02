import { loggedFetch } from "./http";
import { SERVICE_BASE_URLS } from "./config";

// Mirrors backend/wallet-service's WalletController exactly: OpenWalletRequest
// and WalletResponse there, matching shapes here. Each backend service owns
// its own contract; this file is the frontend's private view of Wallet
// Service's API, not a shared type.
export interface Wallet {
  id: string;
  ownerUserId: string;
  balance: number;
}

const SERVICE_NAME = "Wallet Service";
const BASE_URL = SERVICE_BASE_URLS.walletService;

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
