# PocketOps AI

> Your on-call engineer, on demand.

PocketOps is an AI SRE copilot. Connect your infra (GitHub, AWS, Sentry, runbooks) and an agent investigates incidents, summarizes alerts, queries logs/metrics, proposes fixes, and executes safe actions — with human-in-the-loop for anything destructive.

**Domain:** [pocketops.ai](https://pocketops.ai)

## Status

Pre-MVP. Architecture phase.

## Repo layout

```
pocketops-ai/
├── README.md
├── docs/
│   ├── architecture.md     # System design + diagrams
│   ├── data-model.md       # Schemas + storage
│   ├── mcp-servers.md      # MCP integrations spec
│   ├── deployment.md       # Hosting on pocketops.ai
│   └── roadmap.md          # Phased build plan
├── apps/
│   └── api/                # FastAPI + Pydantic AI backend (see apps/api/README.md)
│   # Frontend lives in sibling repo: ../pocket-ops (Next.js)
├── mcp-servers/
│   ├── github-mcp/
│   ├── aws-mcp/
│   ├── sentry-mcp/
│   └── runbook-mcp/
├── evals/                  # RAGAS + LLM-as-judge incident suite
└── infra/                  # Docker, fly.toml, Vercel config
```

## Quick links

- [Architecture](./docs/architecture.md)
- [Roadmap](./docs/roadmap.md)
- [Deployment plan](./docs/deployment.md)
- [MCP server spec](./docs/mcp-servers.md)
