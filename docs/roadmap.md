# Build Roadmap

Phased so each step is shippable. Aim: weekend-sized chunks.

## Phase 0 — Skeleton & domain (this week)

- [x] Architecture docs (this repo)
- [x] Scaffold `apps/api/` (FastAPI hello-world + `/health` + `/explain` stub)
- [x] Dockerfile + fly.toml in `infra/`
- [ ] Frontend stays in sibling `pocket-ops` repo (has uncommitted work — leave alone)
- [ ] Wire `pocketops.ai` → Vercel, `api.pocketops.ai` → Fly hello-world
- [ ] Logfire account + token plumbed through

**Done when:** `curl https://api.pocketops.ai/health` returns 200 and `pocketops.ai` shows a landing page.

## Phase 1 — Single-tool agent (week 1)

- [ ] Pydantic AI agent in `apps/api/pocketops_api/agents/`
- [ ] One tool: `explain_error(payload: str)` — paste any log/stack, get RCA hypothesis
- [ ] Web page `/explain` — textarea + streaming response
- [ ] No MCP, no RAG, no graph yet

**Done when:** end-to-end paste-error-get-explanation works on `pocketops.ai`.

## Phase 2 — RAG over runbooks (week 2)

- [ ] Upload markdown / PDF runbooks via web (stored in S3 or local volume)
- [ ] Chunk + embed → ChromaDB
- [ ] `runbook-mcp` server with `search_runbooks` tool
- [ ] Agent now retrieves and cites runbook sections

**Done when:** uploaded runbook is referenced (with citation) in an explanation.

## Phase 3 — First real integration: github-mcp (week 3)

- [ ] OAuth GitHub app or PAT flow on `/settings`
- [ ] `github-mcp` with read tools: `read_file`, `search_code`, `recent_commits`
- [ ] Agent can pull code context relevant to the error

**Done when:** agent points at the actual file/commit that introduced a bug.

## Phase 4 — LangGraph incident flow + HITL (week 4)

- [ ] Replace single-shot agent with LangGraph state machine
- [ ] Nodes: triage → investigate → propose → (HITL) → execute → post-mortem
- [ ] SQLite checkpointer
- [ ] HITL UI on `/incident/[id]` — approve/reject pending actions

**Done when:** an incident can pause for approval, resume, and complete.

## Phase 5 — Multi-model routing + semantic cache (week 5)

- [ ] Model factory (cheap vs. smart) based on node type
- [ ] Cost tracking per `agent_steps` row
- [ ] Redis semantic cache with cosine threshold
- [ ] Show cost-saved counter on dashboard

**Done when:** repeated alerts return cached response < 100ms; cost drops measurably.

## Phase 6 — Eval suite + production hardening (week 6)

- [ ] 20 synthetic incidents (each: payload + golden RCA + golden fix)
- [ ] RAGAS faithfulness, answer-relevancy, context-precision
- [ ] CI gate: regression blocks merge
- [ ] Logfire dashboards: latency, token spend, error rate
- [ ] Public demo video on landing page

**Done when:** eval scores published in README; demo video live on `pocketops.ai`.

## Phase 7 — More integrations (ongoing)

- [ ] `aws-mcp` (CloudWatch logs + metrics)
- [ ] `sentry-mcp` (webhook intake → auto-create incident)
- [ ] Slack notification + approval (replace web HITL for power users)

---

## Definition of "ahead in the AI game"

By end of Phase 6 you will have shipped, in public, with your name on it:

- A production multi-agent system with HITL
- Custom MCP servers
- A multi-model router with cost telemetry
- An eval harness gating CI
- A published architecture + write-up

That's the portfolio piece.
