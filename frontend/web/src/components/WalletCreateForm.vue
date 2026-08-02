<script setup lang="ts">
import { ref } from "vue";
import { walletService } from "../api/walletService";

const emit = defineEmits<{ created: [] }>();

const ownerUserId = ref("");
const openingBalance = ref<number>(1000);
const submitting = ref(false);
const errorMessage = ref("");

async function submit() {
  if (!ownerUserId.value.trim()) {
    errorMessage.value = "Owner user id is required.";
    return;
  }
  errorMessage.value = "";
  submitting.value = true;
  try {
    await walletService.openWallet(ownerUserId.value.trim(), openingBalance.value);
    ownerUserId.value = "";
    openingBalance.value = 1000;
    emit("created");
  } catch (e) {
    errorMessage.value = e instanceof Error ? e.message : "Failed to create wallet.";
  } finally {
    submitting.value = false;
  }
}
</script>

<template>
  <div class="card form-card">
    <p class="section-title">Open a new wallet</p>
    <form @submit.prevent="submit" class="form-row">
      <div class="field">
        <label for="owner">Owner user id</label>
        <input id="owner" v-model="ownerUserId" placeholder="user-1" />
      </div>
      <div class="field field-narrow">
        <label for="balance">Opening balance</label>
        <input id="balance" v-model.number="openingBalance" type="number" min="0" />
      </div>
      <button class="btn-primary" type="submit" :disabled="submitting">
        {{ submitting ? "Creating..." : "Create wallet" }}
      </button>
    </form>
    <p v-if="errorMessage" class="error">{{ errorMessage }}</p>
  </div>
</template>

<style scoped>
.form-card {
  padding: 18px 20px;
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
  flex: 0 0 140px;
  min-width: 120px;
}

.error {
  color: var(--color-error);
  font-size: 13px;
  margin: 10px 0 0;
}
</style>
