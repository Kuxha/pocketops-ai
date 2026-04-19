# Deployment Plan

Domain: **pocketops.ai** (already owned)

## Topology

```
pocketops.ai           → Vercel (Next.js)
api.pocketops.ai       → Fly.io  (FastAPI + MCP servers in same container)
docs.pocketops.ai      → Vercel  (later — Mintlify or Nextra)
```

## DNS (Cloudflare or registrar)

| Record | Target |
|---|---|
| `A` / `CNAME` `@` | Vercel |
| `CNAME` `www` | Vercel |
| `CNAME` `api` | `<app>.fly.dev` |

## Frontend — Vercel

- Connect GitHub repo
- Build command: `pnpm build` (in `apps/web`)
- Env vars:
  - `NEXT_PUBLIC_API_URL=https://api.pocketops.ai`
  - `CLERK_PUBLISHABLE_KEY`, `CLERK_SECRET_KEY`
- Auto-deploy on push to `main`
- Custom domain: `pocketops.ai`

## Backend — Fly.io

- Single Docker image, multi-process (FastAPI + MCP subprocesses) via `supervisord` OR run MCP servers in-process via FastMCP mount
- `fly.toml`:
  - 1 shared-cpu-1x machine, 512MB to start
  - autoscale 0–2
- Secrets:
  - `OPENAI_API_KEY`, `ANTHROPIC_API_KEY`, `GOOGLE_API_KEY`
  - `DATABASE_URL` (Neon)
  - `REDIS_URL` (Upstash)
  - `LOGFIRE_TOKEN`
  - `CLERK_SECRET_KEY` (for token verification)

## External services (free tiers)

| Service | Use | Tier |
|---|---|---|
| Neon | Postgres | Free 0.5 GB |
| Upstash | Redis (semantic cache) | Free 10k cmd/day |
| Clerk | Auth | Free 10k MAU |
| Logfire | Observability | Free dev tier |
| Vercel | Frontend hosting | Hobby |
| Fly.io | Backend hosting | ~$0–5/mo |

## CI/CD

- **GitHub Actions**:
  - On PR: lint (ruff), typecheck (mypy), unit tests, eval suite (small)
  - On main merge: `flyctl deploy` (backend) — Vercel handles frontend automatically
- **Eval gate:** RAGAS faithfulness must stay ≥ 0.85 or merge blocks

## Cost model

| Item | Monthly |
|---|---|
| Fly.io backend | $0–5 |
| LLM API (with caching) | ~$10 (dev), ~$50 (modest prod) |
| Other services | $0 (free tiers) |
| Domain | ~$2 (annualized) |
| **Total** | **~$15–60** |
