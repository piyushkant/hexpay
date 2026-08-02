# HexPay web

Vue 3 + TypeScript + Pinia. A thin demo/testing UI, wired to whatever
backend exists so far, updated as each phase in `plan.md` lands. See
`src/api/config.ts` for exactly which backend service the browser talks to
right now.

The activity log panel (right side) is the point: every API call is logged
there in real time, labeled with the backend service it hit, so you can see
the architecture as you click, not just the result.

## Run it

Backend must be running first (`docker compose up -d` at the repo root,
then start `wallet-service`, see `../../backend/wallet-service/README.md`
if one exists, or just run `WalletServiceApplication` from your IDE).

```bash
npm install
npm run dev
```

Opens on http://localhost:5173. CORS is already allowed from wallet-service
for this exact origin (see `WebConfig.kt`).

## Build

```bash
npm run build
```
