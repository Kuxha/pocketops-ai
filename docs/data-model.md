# Data Model

## Postgres (Neon)

### `users`
```
id            uuid pk
clerk_id      text unique
email         text
created_at    timestamptz
```

### `integrations`
```
id            uuid pk
user_id       uuid → users
kind          enum (github, aws, sentry)
credentials   bytea   -- encrypted (KMS or libsodium)
config        jsonb   -- e.g. AWS role ARN, default region
created_at    timestamptz
```

### `incidents`
```
id            uuid pk
user_id       uuid → users
source        enum (sentry_webhook, manual, scheduled_check)
severity      enum (low, medium, high, critical)
title         text
raw_payload   jsonb
status        enum (triaged, investigating, awaiting_approval, resolved, dismissed)
root_cause    text   -- agent's hypothesis
resolution    text
created_at    timestamptz
resolved_at   timestamptz
```

### `agent_steps`
```
id            uuid pk
incident_id   uuid → incidents
step_number   int
node          text   -- LangGraph node name
tool_call     jsonb  -- {name, args}
tool_result   jsonb
model         text   -- which model handled this step
tokens_in     int
tokens_out    int
cost_usd      numeric
created_at    timestamptz
```

### `approvals`
```
id            uuid pk
incident_id   uuid → incidents
proposed_action  jsonb  -- {tool, args, risk_level, reasoning}
status        enum (pending, approved, rejected)
decided_by    uuid → users
decided_at    timestamptz
```

### `audit_log`
```
id            uuid pk
incident_id   uuid → incidents
actor         enum (agent, user)
action        text
details       jsonb
created_at    timestamptz
```

---

## ChromaDB collections

### `runbooks`
- chunks of user-uploaded runbook markdown / PDFs
- metadata: `{user_id, runbook_id, title, section, source_url}`

### `past_incidents`
- one doc per resolved incident (root_cause + resolution as text)
- metadata: `{user_id, incident_id, severity, tags}`
- written by `index_incident` MCP tool after resolution

---

## SQLite (LangGraph)

Managed by LangGraph's `SqliteSaver`. One row per `(thread_id, checkpoint_id)`. `thread_id == incident_id`.

---

## Redis (Upstash) — semantic cache

- Key: SHA of normalized alert signature
- Value: cached agent response + TTL 24h
- Lookup is approximate (cosine sim ≥ 0.95) — saves cost on repeated noisy alerts
