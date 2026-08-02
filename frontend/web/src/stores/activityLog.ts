import { defineStore } from "pinia";

// This store is the centerpiece of the whole frontend: every API call any
// part of the app makes gets logged here in real time, labeled with the
// backend SERVICE it hit. The point is to make the architecture visible as
// you click around, not hidden behind a network tab. As payment-service and
// the BFF come online (phase 1b, 1c), their calls show up here too, and the
// log becomes a live trace of the whole saga: BFF -> Payment Service ->
// Kafka -> Wallet Service -> Kafka -> Payment Service -> BFF.
export type LogStatus = "pending" | "success" | "error";

export interface LogEntry {
  id: string;
  timestamp: Date;
  service: string; // e.g. "Wallet Service", later "BFF", "Payment Service"
  method: string; // GET, POST, ...
  path: string;
  status: LogStatus;
  statusCode?: number;
  durationMs?: number;
  detail?: string;
}

export const useActivityLogStore = defineStore("activityLog", {
  state: () => ({
    entries: [] as LogEntry[],
  }),
  actions: {
    // Called the moment a request starts; returns the entry id so the
    // caller can update it when the response (or error) arrives.
    start(service: string, method: string, path: string): string {
      const id = crypto.randomUUID();
      this.entries.unshift({
        id,
        timestamp: new Date(),
        service,
        method,
        path,
        status: "pending",
      });
      return id;
    },
    succeed(id: string, statusCode: number, startedAt: number, detail?: string) {
      const entry = this.entries.find((e) => e.id === id);
      if (!entry) return;
      entry.status = "success";
      entry.statusCode = statusCode;
      entry.durationMs = Math.round(performance.now() - startedAt);
      entry.detail = detail;
    },
    fail(id: string, startedAt: number, detail: string, statusCode?: number) {
      const entry = this.entries.find((e) => e.id === id);
      if (!entry) return;
      entry.status = "error";
      entry.statusCode = statusCode;
      entry.durationMs = Math.round(performance.now() - startedAt);
      entry.detail = detail;
    },
    clear() {
      this.entries = [];
    },
  },
});
