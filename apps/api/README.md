# pocketops-api

FastAPI + Pydantic AI backend for PocketOps. Deploys to `api.pocketops.ai`.

## Run locally

```bash
cd apps/api
uv sync
uv run uvicorn pocketops_api.main:app --reload --port 8000
```

Then visit:
- http://localhost:8000/health
- http://localhost:8000/docs (interactive)

## Test

```bash
uv run pytest
```

## Lint / typecheck

```bash
uv run ruff check .
uv run mypy pocketops_api
```

## Endpoints (current)

| Method | Path | Notes |
|---|---|---|
| GET | `/` | Service info |
| GET | `/health` | Liveness probe |
| POST | `/explain` | Stub — returns placeholder until Phase 1 lands |

## Layout

```
apps/api/
├── pyproject.toml
├── pocketops_api/
│   ├── main.py             FastAPI app
│   ├── core/settings.py    pydantic-settings
│   ├── routes/             HTTP routes
│   └── agents/             Pydantic AI agents (Phase 1+)
└── tests/
```
