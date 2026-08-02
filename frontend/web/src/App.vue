<script setup lang="ts">
import { ref } from "vue";
import AppHeader from "./components/AppHeader.vue";
import WalletCreateForm from "./components/WalletCreateForm.vue";
import WalletList from "./components/WalletList.vue";
import TransferForm from "./components/TransferForm.vue";
import PaymentList from "./components/PaymentList.vue";
import ActivityLogPanel from "./components/ActivityLogPanel.vue";

const walletList = ref<InstanceType<typeof WalletList> | null>(null);
const transferForm = ref<InstanceType<typeof TransferForm> | null>(null);
const paymentList = ref<InstanceType<typeof PaymentList> | null>(null);

function onWalletCreated() {
  walletList.value?.refresh();
  transferForm.value?.loadWallets();
}

function onPaymentInitiated() {
  paymentList.value?.refreshAndPoll();
  transferForm.value?.loadWallets();
  // The transfer settles asynchronously over Kafka; give the saga a moment
  // to finish, then pull fresh balances so the wallet cards reflect it
  // without the user needing to click Refresh themselves.
  setTimeout(() => {
    walletList.value?.refresh();
    transferForm.value?.loadWallets();
  }, 1500);
}
</script>

<template>
  <div class="app-shell">
    <AppHeader />

    <main class="content">
      <section class="main-column">
        <WalletCreateForm @created="onWalletCreated" />
        <WalletList ref="walletList" />
        <TransferForm ref="transferForm" @initiated="onPaymentInitiated" />
        <PaymentList ref="paymentList" />
      </section>

      <ActivityLogPanel class="log-column" />
    </main>
  </div>
</template>

<style scoped>
.app-shell {
  display: flex;
  flex-direction: column;
  height: 100vh;
}

.content {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 20px;
  padding: 24px 28px;
}

.main-column {
  flex: 1 1 640px;
  display: flex;
  flex-direction: column;
  gap: 20px;
  overflow-y: auto;
}

.log-column {
  flex: 0 0 360px;
}
</style>
