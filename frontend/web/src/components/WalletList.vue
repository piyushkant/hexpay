<script setup lang="ts">
import { onMounted, ref } from "vue";
import { walletService, type Wallet } from "../api/walletService";

const wallets = ref<Wallet[]>([]);
const loading = ref(false);
const copiedId = ref<string | null>(null);

async function refresh() {
  loading.value = true;
  try {
    wallets.value = await walletService.listWallets();
  } finally {
    loading.value = false;
  }
}

function shortId(id: string): string {
  return id.slice(0, 8);
}

async function copyId(id: string) {
  await navigator.clipboard.writeText(id);
  copiedId.value = id;
  setTimeout(() => {
    if (copiedId.value === id) copiedId.value = null;
  }, 1200);
}

defineExpose({ refresh });
onMounted(refresh);
</script>

<template>
  <div class="card list-card">
    <div class="list-header">
      <p class="section-title">Wallets</p>
      <button class="btn-secondary" @click="refresh" :disabled="loading">
        {{ loading ? "Refreshing..." : "Refresh" }}
      </button>
    </div>

    <p v-if="!loading && wallets.length === 0" class="empty">
      No wallets yet, create one above.
    </p>

    <div class="grid">
      <div v-for="w in wallets" :key="w.id" class="wallet-card">
        <div class="wallet-top">
          <span class="owner">{{ w.ownerUserId }}</span>
          <button class="id-chip mono" @click="copyId(w.id)" :title="w.id">
            {{ copiedId === w.id ? "copied" : shortId(w.id) }}
          </button>
        </div>
        <div class="balance">{{ w.balance.toLocaleString() }}<span class="unit">JPY</span></div>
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

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
  margin-top: 12px;
}

.wallet-card {
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 14px 16px;
  background: var(--color-bg);
}

.wallet-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.owner {
  font-weight: 600;
  font-size: 14px;
}

.id-chip {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: 6px;
  padding: 2px 8px;
  font-size: 11px;
  color: var(--color-text-muted);
}

.id-chip:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.balance {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text);
}

.unit {
  font-size: 12px;
  font-weight: 500;
  color: var(--color-text-muted);
  margin-left: 6px;
}
</style>
