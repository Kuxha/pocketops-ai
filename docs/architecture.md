# PocketOps Architecture

## Guiding principles

1. **System of Action, not chat.** Agents take real actions on real infra; chat is a side effect.
2. **MCP everywhere.** Every external integration is an MCP server. Vendor-agnostic, swappable.
3. **HITL by default for destructive ops.** Read-only is auto. Writes require approval.
4. **Cheap model first, smart model when needed.** Route by intent and complexity.
5. **Evals are non-negotiable.** Every change runs against the synthetic-incident suite.

---

## High-level diagram

```
                    ┌──────────────────────────┐
                    │      pocketops.ai        │
                    │   Next.js  /  Vercel     │
                    │   (Auth via Clerk)       │
                    └─────────────┬────────────┘
                                  │ HTTPS / SSE
                                  ▼
                    ┌──────────────────────────┐
                    │    api.pocketops.ai      │
                    │     FastAPI Backend      │
                    │       (Fly.io)           │
                    └─────────────┬────────────┘
                                  │
        ┌─────────────────────────┼─────────────────────────┐
        ▼                         ▼                         ▼
 ┌──────────────┐        ┌──────────────┐         ┌──────────────┐
 │  Pydantic    │        │    Model     │         │     Eval     │
 │  AI Agent    │        │    Router    │         │  Harness     │
 │  (typed I/O) │        │ (cost-aware) │         │   (RAGAS)    │
 └──────┬───────┘        └──────────────┘         └──────────────┘
        │
        │ LangGraph orchestration  (state in SQLite)
        ▼
 ┌──────────────────────────────────────────────────────────────┐
 │                      MCP Server Layer                        │
 ├──────────────────────────────────────────────────────────────┤
 │  github-mcp     │  aws-mcp       │  sentry-mcp │ runbook-mcp │
 │  (FastMCP)      │  (CloudWatch,  │  (issues,   │ (RAG over   │
 │                 │   EC2, Logs)   │   events)   │  ChromaDB)  │
 └──────────────────────────────────────────────────────────────┘
                                  │
                                  ▼
 ┌──────────────────────────────────────────────────────────────┐
 │                       Storage Layer                          │
 ├──────────────────────────────────────────────────────────────┤
 │  Postgres (Neon)   │  ChromaDB   │  SQLite        │  Redis   │
 │  - users           │  - runbook  │  - LangGraph   │  - sem.  │
 │  - incidents       │    chunks   │    checkpoints │    cache │
 │  - audit log       │  - past     │                │  (Upstash)│
 │                    │    incidents│                │          │
 └──────────────────────────────────────────────────────────────┘

        ┌──────────────────────────────────────────┐
        │         Observability: Logfire           │
        │  spans, token usage, validation errors   │
        └──────────────────────────────────────────┘
```

---

## Incident-response flow (LangGraph)

```
        [Webhook / Alert In]
                │
                ▼
       ┌─────────────────┐
       │   Triage        │  ← Haiku (cheap)
       │   classify      │
       │   severity      │
       └────────┬────────┘
                │
       ┌────────┴────────┐
       ▼                 ▼
  [Low: log only]   [High: investigate]
                          │
       ┌──────────────────┼──────────────────┐
       ▼                  ▼                  ▼
  [Fetch logs]    [Query runbooks]    [Check metrics]
   github/aws-mcp   runbook-mcp         aws-mcp
       │                  │                  │
       └──────────┬───────┴──────────────────┘
                  ▼
         ┌─────────────────┐
         │  Root Cause     │  ← Sonnet (smart)
         │  Hypothesis     │
         └────────┬────────┘
                  ▼
         ┌─────────────────┐
         │  Propose Fix    │
         │  + Risk Score   │
         └────────┬────────┘
                  │
         ┌────────┴────────┐
         ▼                 ▼
   [Safe: auto]      [Risky: HITL]
                          │
                          ▼
                   [User approves
                    in web UI]
                          │
         ┌────────────────┘
         ▼
  [Execute Fix via MCP]
         │
         ▼
  [Post-mortem +
   index incident
   into ChromaDB]
```

State persists in SQLite via LangGraph checkpointer — agent can resume mid-flight if the backend restarts.

---

## Component breakdown

### Frontend — `apps/web/`
- Next.js 15, Tailwind, shadcn/ui
- Auth: Clerk (free tier)
- Pages:
  - `/` — landing
  - `/dash` — incident feed + agent status
  - `/incident/[id]` — agent reasoning trace, approve/reject UI
  - `/settings` — connect integrations (OAuth flows for GitHub etc.)

### Backend — `apps/api/`
- FastAPI + Pydantic AI
- Endpoints:
  - `POST /incidents` — webhook intake
  - `GET /incidents/:id/stream` — SSE stream of agent reasoning
  - `POST /incidents/:id/approve` — HITL gate
- Routes call into LangGraph agent.

### Agent — `apps/api/pocketops_api/agents/`
- Pydantic AI agent, strict typed I/O
- Tools delegated to MCP servers (no in-process tool defs except trivial ones)
- Model picked by Router based on `intent` field

### MCP servers — `mcp-servers/`
- Each is a standalone FastMCP server, runnable locally OR mounted as subprocess
- Spec in [`mcp-servers.md`](./mcp-servers.md)

### Storage
- **Postgres (Neon free)**: users, integrations (encrypted creds), incidents, audit log
- **ChromaDB**: runbook chunks + embeddings of resolved incidents (so future agents learn from past)
- **SQLite**: LangGraph state checkpoints (per-incident)
- **Redis (Upstash free)**: semantic cache layer for repeated alert patterns

### Observability
- **Logfire**: traces every agent step, tool call, model call, validation error
- **Sentry** (eventually): for the app itself

---

## Mapping to the AI Engineering Handbook

This project is the capstone for every phase of [`ai-engineering-basics`](../ai-engineering-basics):

| Handbook Phase | Used here as |
|---|---|
| P1 — RAG | runbook-mcp + past-incident retrieval |
| P2 — Tools / Pydantic | All agent tools, strict I/O |
| P3 — Agentic RAG | Agent decides when to query runbooks vs. live infra |
| P4 — LangGraph | Incident-response state machine + HITL |
| P5 — MCP + Pydantic AI + Logfire | Entire integration layer |
| P6 — Multi-model routing | Triage cheap, RCA smart |
| P7 — Evals + Cache + Docker | RAGAS suite, semantic cache, Fly deploy |

---

## Out of scope (v1)

- Multi-tenant with org switching (single-user / single-org first)
- Mobile app (web is responsive)
- Auto-fix without HITL (always require approval initially)
- Real-time log streaming (polling is fine)
