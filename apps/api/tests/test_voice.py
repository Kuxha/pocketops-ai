"""Smoke tests for the voice WebSocket — no live Anthropic call.

We exercise the JSON contract (validation + error frames) and rely on
monkeypatching the agent for the streaming happy-path so the suite runs
offline and deterministically.
"""

from __future__ import annotations

import json
from collections.abc import AsyncIterator
from typing import Any

import pytest
from fastapi.testclient import TestClient

from pocketops_api.core.settings import settings
from pocketops_api.main import app


class _FakeAgent:
    async def stream(
        self, transcript: str, telemetry: dict[str, Any] | None = None
    ) -> AsyncIterator[str]:
        for chunk in ("Hey ", "there, ", "keep going."):
            yield chunk


@pytest.fixture
def client(monkeypatch: pytest.MonkeyPatch) -> TestClient:
    monkeypatch.setattr(settings, "anthropic_api_key", "test-key", raising=False)
    monkeypatch.setattr(
        "pocketops_api.routes.voice.get_agent", lambda: _FakeAgent()
    )
    return TestClient(app)


def test_voice_streams_deltas_and_done(client: TestClient) -> None:
    payload = {"transcript": "How fast am I going?", "telemetry": {"pace_min_per_km": 5.4}}
    with client.websocket_connect("/ws/voice") as ws:
        ws.send_text(json.dumps(payload))
        deltas: list[str] = []
        while True:
            msg = json.loads(ws.receive_text())
            if msg["type"] == "delta":
                deltas.append(msg["text"])
            elif msg["type"] == "done":
                break
            else:
                pytest.fail(f"unexpected frame: {msg}")
        assert "".join(deltas) == "Hey there, keep going."


def test_voice_validation_error_keeps_socket_open(client: TestClient) -> None:
    with client.websocket_connect("/ws/voice") as ws:
        ws.send_text(json.dumps({"transcript": ""}))  # min_length=1 violation
        msg = json.loads(ws.receive_text())
        assert msg["type"] == "error"
        # connection still alive — send a valid frame next
        ws.send_text(json.dumps({"transcript": "ok"}))
        assert json.loads(ws.receive_text())["type"] == "delta"


def test_voice_missing_api_key_closes_socket(monkeypatch: pytest.MonkeyPatch) -> None:
    monkeypatch.setattr(settings, "anthropic_api_key", None, raising=False)
    # Re-import-free: don't patch get_agent so the real one runs.
    import pocketops_api.routes.voice as voice_mod
    from pocketops_api.agents.voice_agent import get_agent as real_get_agent
    monkeypatch.setattr(voice_mod, "get_agent", real_get_agent)
    c = TestClient(app)
    with c.websocket_connect("/ws/voice") as ws:
        msg = json.loads(ws.receive_text())
        assert msg["type"] == "error"
        assert "ANTHROPIC_API_KEY" in msg["message"]
