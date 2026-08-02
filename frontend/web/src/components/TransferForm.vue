<script setup lang="ts">
import { onMounted, ref } from "vue";
import { walletService, type Wallet } from "../api/walletService";
import { paymentService } from "../api/paymentService";

const emit = defineEmits<{ initiated: [] }>();

const wallets = ref<Wallet[]>([]);
const fromWalletId = ref("");
const toWalletId = ref("");
const amount = ref<number>(50);
const submitting = ref(false);
const errorMessage = ref("");

async function loadWallets() {
  wallets.value = await walletService.listWallets();
}

async function submit() {
  errorMessage.value = "";
  if (!fromWalletId.value || !toWalletId.value) {
    errorMessage.value = "Pick both a from and a to wallet.";
    return;
  }
  if (fromWalletId.value === toWalletId.value) {
    errorMessage.value = "From and to wallets must be different.";
    return;
  }
  submitting.value = true;
  try {
    // This call goes to Payment Service, NOT Wallet Service. Payment
    // Service starts the saga (writes the outbox row) and returns
    // immediately with status INITIATED, the actual transfer happens
    // asynchronously over Kafka, see PaymentList for how it resolves.
    await paymentService.initiate(fromWalletId.value, toWalletId.value, amount.value);
    emit("initiated");
  } catch (e) {
    errorMessage.value = e instanceof Error ? e.message : "Failed to initiate payment.";
  } finally {
    submitting.value = false;
  }
}

defineExpose({ loadWallets });
onMounted(loadWallets);
</script>

<template>
  <div class="card form-card">
    <p class="section-title">Send a payment</p>
    <p class="hint">
      This goes through Payment Service, the saga orchestrator, not straight to a
      wallet. Watch it settle in the list below.
    </p>
    <form @submit.prevent="submit" class="form-row">
      <div class="field">
        <label for="from">From wallet</label>
        <select id="from" v-model="fromWalletId">
          <option value="" disabled>Select...</option>
          <option v-for="w in wallets" :key="w.id" :value="w.id">
            {{ w.ownerUserId }} ({{ w.balance.toLocaleString() }} JPY)
          </option>
        </select>
      </div>
      <div class="field">
        <label for="to">To wallet</label>
        <select id="to" v-model="toWalletId">
          <option value="" disabled>Select...</option>
          <option v-for="w in wallets" :key="w.id" :value="w.id">
            {{ w.ownerUserId }} ({{ w.balance.toLocaleString() }} JPY)
          </option>
        </select>
      </div>
      <div class="field field-narrow">
        <label for="amount">Amount</label>
        <input id="amount" v-model.number="amount" type="number" min="1" />
      </div>
      <button class="btn-primary" type="submit" :disabled="submitting">
        {{ submitting ? "Sending..." : "Send" }}
      </button>
    </form>
    <p v-if="errorMessage" class="error">{{ errorMessage }}</p>
  </div>
</template>

<style scoped>
.form-card {
  padding: 18px 20px;
}

.hint {
  font-size: 12.5px;
  color: var(--color-text-muted);
  margin: -6px 0 14px;
}

.form-row {
  display: flex;
  align-items: flex-end;
  gap: 12px;
  flex-wrap: wrap;
}

.field {
  flex: 1;
  min-width: 180px;
}

.field-narrow {
  flex: 0 0 110px;
  min-width: 90px;
}

select {
  font-family: inherit;
  font-size: 14px;
  padding: 8px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
  color: var(--color-text);
  width: 100%;
}

select:focus {
  outline: 2px solid var(--color-primary);
  outline-offset: -1px;
  border-color: var(--color-primary);
}

.error {
  color: var(--color-error);
  font-size: 13px;
  margin: 10px 0 0;
}
</style>
