<script setup lang="ts">
import { useActivityLogStore } from "../stores/activityLog";

const log = useActivityLogStore();
</script>

<template>
  <aside class="panel card">
    <div class="panel-header">
      <div>
        <p class="section-title">Activity log</p>
        <p class="subtitle">Every request, and which backend service handled it</p>
      </div>
      <button class="btn-secondary" @click="log.clear" :disabled="log.entries.length === 0">
        Clear
      </button>
    </div>

    <div class="entries">
      <p v-if="log.entries.length === 0" class="empty">
        Nothing yet. Create or refresh a wallet to see calls appear here.
      </p>

      <div v-for="entry in log.entries" :key="entry.id" class="entry">
        <div class="entry-top">
          <span
            class="badge"
            :class="{
              'badge-success': entry.status === 'success',
              'badge-error': entry.status === 'error',
              'badge-pending': entry.status === 'pending',
            }"
          >
            {{ entry.status === "pending" ? "..." : entry.statusCode }}
          </span>
          <span class="service">{{ entry.service }}</span>
          <span class="time mono">{{ entry.timestamp.toLocaleTimeString() }}</span>
        </div>
        <div class="entry-path mono">{{ entry.method }} {{ entry.path }}</div>
        <div class="entry-meta">
          <span v-if="entry.durationMs !== undefined">{{ entry.durationMs }}ms</span>
          <span v-if="entry.detail" class="detail">{{ entry.detail }}</span>
        </div>
      </div>
    </div>
  </aside>
</template>

<style scoped>
.panel {
  padding: 18px 18px 8px;
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.panel-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
}

.panel-header .section-title {
  margin: 0 0 2px;
}

.subtitle {
  font-size: 12px;
  color: var(--color-text-muted);
  margin: 0;
}

.entries {
  overflow-y: auto;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-bottom: 10px;
}

.empty {
  color: var(--color-text-muted);
  font-size: 13px;
  text-align: center;
  padding: 30px 10px;
}

.entry {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  padding: 10px 12px;
  background: var(--color-bg);
  animation: fade-in 0.2s ease;
}

@keyframes fade-in {
  from {
    opacity: 0;
    transform: translateY(-4px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.entry-top {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.service {
  font-size: 12px;
  font-weight: 600;
  flex: 1;
}

.time {
  font-size: 11px;
  color: var(--color-text-muted);
}

.entry-path {
  font-size: 12.5px;
  color: var(--color-text);
  word-break: break-all;
}

.entry-meta {
  display: flex;
  gap: 10px;
  margin-top: 4px;
  font-size: 11.5px;
  color: var(--color-text-muted);
}

.detail {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
