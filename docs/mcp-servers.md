# MCP Server Spec

Each integration is an independent FastMCP server. The agent connects to all of them via a single Pydantic AI client.

## github-mcp

**Auth:** GitHub Personal Access Token (per-user, stored encrypted in Postgres)

| Tool | Type | Description |
|---|---|---|
| `list_repos()` | read | User's repos |
| `read_file(repo, path, ref)` | read | File contents at a ref |
| `search_code(repo, query)` | read | Code search via GitHub API |
| `recent_commits(repo, since)` | read | Commit history for blame analysis |
| `list_issues(repo, state)` | read | Open / recent issues |
| `create_issue(repo, title, body)` | **write/HITL** | Files an issue (after approval) |

## aws-mcp

**Auth:** Read-only IAM role assumed via STS (user provides role ARN + external ID)

| Tool | Type | Description |
|---|---|---|
| `query_logs(group, filter, since)` | read | CloudWatch Logs Insights |
| `get_metric(namespace, name, dims, since)` | read | CloudWatch metrics |
| `list_ec2(filters)` | read | EC2 instances + state |
| `describe_alarm(name)` | read | CloudWatch alarms |
| `restart_ec2(instance_id)` | **write/HITL** | Reboot an instance |

## sentry-mcp

**Auth:** Sentry API token (org-scoped)

| Tool | Type | Description |
|---|---|---|
| `get_event(event_id)` | read | Full event payload + stack |
| `list_issues(project, env, since)` | read | Recent issues |
| `event_frequency(issue_id)` | read | Occurrence trend |
| `resolve_issue(issue_id)` | **write/HITL** | Mark resolved |

## runbook-mcp

**Auth:** internal only (talks to local ChromaDB)

| Tool | Type | Description |
|---|---|---|
| `search_runbooks(query, k)` | read | Semantic search over uploaded runbooks |
| `get_runbook(id)` | read | Full markdown of a runbook |
| `search_past_incidents(query, k)` | read | Find similar resolved incidents |
| `index_incident(incident_id)` | internal | Called post-mortem to add to corpus |

---

## Conventions

- **Naming:** snake_case tool names, verb-first.
- **Errors:** structured (Pydantic), never bare strings — agent reads them and retries.
- **Read vs. write:** `write` tools always emit a `risk_level` field. The orchestrator gates on this.
- **Idempotency:** all write tools require an `idempotency_key` (we generate per-incident).
- **Auth scope:** least privilege. AWS role is read-only by default; write actions require a separate role with explicit allowlist.
