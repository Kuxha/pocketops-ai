# PocketOps Status

_Last updated: 2026-05-25_

## Product

Distributed voice gateway between a Wear OS watch and a local laptop running an Anthropic agent. Use case: hands-free running companion.

`Wear OS (SpeechRecognizer + TTS) → Android phone (foreground service + OkHttp WSS) → tunnel → FastAPI (/ws/voice → Claude streaming)`

## Components

| Component | Path | State | Notes |
|---|---|---|---|
| FastAPI voice gateway | `apps/api/` | working, committed | `/ws/voice` streams `claude-3-5-sonnet-latest`. 5/5 tests pass, ruff + mypy clean. |
| Android phone (foreground service) | `apps/android/` | code written, uncommitted | OkHttp WSS + Wear Data Layer relay. Needs Gradle wrapper + first build on device. |
| Wear OS app | `apps/wear/` | code written, uncommitted | SpeechRecognizer → MessageClient → TTS. Needs Gradle wrapper + first install. |
| Landing page (Next.js) | `apps/web/` (planned) | not started | Hero / architecture / use case / creator. |
| Docs (`docs/*.md`) + root `README.md` | `docs/`, `README.md` | stale | Still describes the old SRE-copilot product. Rewrite alongside the landing page. |
| Infra | `infra/` | unchanged | `Dockerfile` + `fly.toml` for the FastAPI app on `api.pocketops.ai`. |

## Wire contract

Watch → phone (Wear Data Layer, path `/pocketops/voice/transcript`):

```json
{"transcript": "how am I doing?", "telemetry": {"heart_rate": 148}}
```

Phone → FastAPI (WSS frame, same JSON shape).

FastAPI → phone (one or more frames):

```json
{"type": "delta", "text": "Looking strong, "}
{"type": "delta", "text": "keep this pace."}
{"type": "done"}
```

Phone → watch (Wear Data Layer, path `/pocketops/voice/response`): the concatenated text, spoken via TTS.

## Configuration

- Backend: `ANTHROPIC_API_KEY`, `CLAUDE_MODEL`, `MAX_TOKENS` in `apps/api/.env`.
- Phone: `pocketops.wssUrl` in `apps/android/gradle.properties` → baked into `BuildConfig.WSS_URL`.
- Watch: no config — talks to the phone purely over the Wearable Data Layer.

## Open punch list

- [ ] Commit `apps/android/`
- [ ] Commit `apps/wear/`
- [ ] Generate Gradle wrappers for both Android modules
- [ ] Build / install on phone + watch, end-to-end smoke test against a tunnel'd FastAPI
- [ ] Task 4: Next.js landing page at `pocketops.ai`
- [ ] Rewrite `README.md` + `docs/` to match the voice-gateway product
- [ ] (Later) sentence-boundary streaming from phone to watch for lower TTS latency
- [ ] (Later) pace / distance telemetry from Health Services on the watch
