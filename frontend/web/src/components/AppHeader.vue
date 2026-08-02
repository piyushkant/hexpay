<script setup lang="ts">
import { SERVICE_BASE_URLS } from "../api/config";
</script>

<template>
  <header class="header">
    <div class="brand">
      <div class="logo">H</div>
      <div>
        <h1>HexPay</h1>
        <p>A mobile payments platform, learning distributed systems by building one</p>
      </div>
    </div>

    <div class="services">
      <div class="service-pill" v-for="(url, name) in SERVICE_BASE_URLS" :key="name">
        <span class="dot"></span>
        <span class="service-name">{{ name }}</span>
        <span class="service-url mono">{{ url }}</span>
      </div>
    </div>
  </header>
</template>

<style scoped>
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 28px;
  background: var(--color-surface);
  border-bottom: 1px solid var(--color-border);
  gap: 24px;
  flex-wrap: wrap;
}

.brand {
  display: flex;
  align-items: center;
  gap: 14px;
}

.logo {
  width: 38px;
  height: 38px;
  border-radius: 9px;
  background: var(--color-primary);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 18px;
  flex-shrink: 0;
}

h1 {
  font-size: 17px;
  margin: 0;
}

.brand p {
  font-size: 12.5px;
  color: var(--color-text-muted);
  margin: 2px 0 0;
}

.services {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.service-pill {
  display: flex;
  align-items: center;
  gap: 6px;
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: 999px;
  padding: 5px 12px;
  font-size: 12px;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--color-success);
}

.service-name {
  font-weight: 600;
  text-transform: capitalize;
}

.service-url {
  color: var(--color-text-muted);
}
</style>
