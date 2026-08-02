<script setup lang="ts">
import { onMounted, onUnmounted, ref } from "vue";
import { paymentService, type Payment } from "../api/paymentService";

const payments = ref<Payment[]>([]);
const loading = ref(false);
let pollHandle: ReturnType<typeof setInterval> | undefined;

async function refresh() {
  loading.value = true;
  try {
    payments.value = await paymentService.listPayments();
  } finally {
    loading.value = false;
  }
}

// A payment returns from Payment Service as INITIATED and settles
// asynchronously, over Kafka, on its own. Rather than make the user click
// Refresh to see it resolve, poll while anything is still in flight, and
// stop automatically once nothing is (the saga in plan.md section 3b,
// visible from the browser).
function startPollingIfNeeded() {
  stopPolling();
  const stillInFlight = payments.value.some((p) => p.status === "INITIATED");
  if (!stillInFlight) return;
  pollHandle = setInterval(async () => {
    await refresh();
    if (!payments.value.some((p) => p.status === "INITIATED")) stopPolling();
  }, 800);
}

function stopPolling() {
  if (pollHandle) clearInterval(pollHandle);
  pollHandle = undefined;
}

function shortId(id: string): string {
  return id.slice(0, 8);
}

async function refreshAndPoll() {
  await refresh();
  startPollingIfNeeded();
}

defineExpose({ refreshAndPoll });
onMounted(refreshAndPoll);
onUnmounted(stopPolling);
</script>

<template>
  <div class="card list-card">
    <div class="list-header">
      <p class="section-title">Payments</p>
      <button class="btn-secondary" @click="refreshAndPoll" :disabled="loading">
        {{ loading ? "Refreshing..." : "Refresh" }}
      </button>
    </div>

    <p v-if="!loading && payments.length === 0" class="empty">
      No payments yet, send one above.
    </p>

    <div class="rows">
      <div v-for="p in payments" :key="p.id" class="row">
        <span
          class="badge"
          :class="{
            'badge-success': p.status === 'SETTLED',
            'badge-error': p.status === 'FAILED',
            'badge-pending': p.status === 'INITIATED',
          }"
        >
          {{ p.status }}
        </span>
        <span class="parties mono">{{ shortId(p.fromWalletId) }} &rarr; {{ shortId(p.toWalletId) }}</span>
        <span class="amount">{{ p.amount.toLocaleString() }} JPY</span>
        <span v-if="p.failureReason" class="reason">{{ p.failureReason }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.list-card {
  padding: 18px 20px;
}

.list-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.list-header .section-title {
  margin: 0;
}

.empty {
  color: var(--color-text-muted);
  font-size: 14px;
  padding: 20px 0;
  text-align: center;
}

.rows {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 12px;
}

.row {
  display: flex;
  align-items: center;
  gap: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  padding: 10px 14px;
  background: var(--color-bg);
  flex-wrap: wrap;
}

.parties {
  font-size: 12.5px;
  color: var(--color-text-muted);
}

.amount {
  font-weight: 600;
  font-size: 13.5px;
  margin-left: auto;
}

.reason {
  font-size: 12px;
  color: var(--color-error);
  width: 100%;
}
</style>
