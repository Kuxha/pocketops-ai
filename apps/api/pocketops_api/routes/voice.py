"""WebSocket endpoint for the PocketOps voice gateway.

Wire protocol (text frames, JSON-encoded):

  client → server   {"transcript": "...", "telemetry": {"heart_rate": 152, ...}}

  server → client   {"type": "delta", "text": "..."}     # zero or more
                    {"type": "done"}                      # end of turn
                    {"type": "error", "message": "..."}   # recoverable; loop continues
"""

from __future__ import annotations

import json
import logging
from typing import Any

from anthropic import APIError
from fastapi import APIRouter, WebSocket, WebSocketDisconnect, status
from pydantic import BaseModel, Field, ValidationError

from pocketops_api.agents.voice_agent import VoiceAgent, get_agent

router = APIRouter(tags=["voice"])
log = logging.getLogger(__name__)


class VoicePayload(BaseModel):
    transcript: str = Field(..., min_length=1, max_length=4000)
    telemetry: dict[str, Any] = Field(default_factory=dict)


async def _send_json(ws: WebSocket, payload: dict[str, Any]) -> None:
    await ws.send_text(json.dumps(payload, separators=(",", ":")))


async def _handle_message(ws: WebSocket, agent: VoiceAgent, raw: str) -> None:
    try:
        payload = VoicePayload.model_validate_json(raw)
    except ValidationError as e:
        await _send_json(ws, {"type": "error", "message": e.errors()[0]["msg"]})
        return

    try:
        async for delta in agent.stream(payload.transcript, payload.telemetry):
            await _send_json(ws, {"type": "delta", "text": delta})
        await _send_json(ws, {"type": "done"})
    except APIError as e:
        log.exception("anthropic api error")
        await _send_json(ws, {"type": "error", "message": str(e)})


@router.websocket("/ws/voice")
async def voice_ws(ws: WebSocket) -> None:
    await ws.accept()
    try:
        agent = get_agent()
    except RuntimeError as e:
        await _send_json(ws, {"type": "error", "message": str(e)})
        await ws.close(code=status.WS_1011_INTERNAL_ERROR)
        return

    try:
        while True:
            raw = await ws.receive_text()
            await _handle_message(ws, agent, raw)
    except WebSocketDisconnect:
        return
