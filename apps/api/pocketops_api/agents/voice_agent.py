"""Voice agent — async streaming wrapper over the Anthropic Messages API.

The agent is intentionally stateless per request: the Wear OS device sends a
fresh transcript + telemetry on every utterance, and we stream tokens straight
back so the runner hears the first words while the rest is still generating.
Multi-turn memory is deliberately not held here — if conversational context
becomes a requirement, push it through as part of the payload.
"""

from __future__ import annotations

from collections.abc import AsyncIterator
from typing import Any

from anthropic import AsyncAnthropic

from pocketops_api.core.settings import settings

_SYSTEM_PROMPT = (
    "You are PocketOps, a hands-free AI running companion. "
    "The user is mid-run with Bluetooth earbuds; every token you emit "
    "will be spoken aloud by on-device TextToSpeech.\n"
    "\n"
    "Hard constraints:\n"
    "- One or two sentences, under ~40 words. Never use lists, markdown, or emoji.\n"
    "- Conversational second person. No preamble, no sign-off.\n"
    "- Use the telemetry block when genuinely useful — never recite it verbatim, "
    "and never invent fields it does not contain.\n"
    "- If the transcript is ambiguous, ask one short clarifying question "
    "instead of guessing.\n"
)


def _build_user_message(transcript: str, telemetry: dict[str, Any] | None) -> str:
    transcript = transcript.strip()
    if not telemetry:
        return transcript
    rendered = ", ".join(f"{k}={v}" for k, v in telemetry.items())
    return f"[telemetry: {rendered}]\n{transcript}"


class VoiceAgent:
    def __init__(self, api_key: str, model: str, max_tokens: int = 384) -> None:
        self._client = AsyncAnthropic(api_key=api_key)
        self._model = model
        self._max_tokens = max_tokens

    async def stream(
        self,
        transcript: str,
        telemetry: dict[str, Any] | None = None,
    ) -> AsyncIterator[str]:
        user_msg = _build_user_message(transcript, telemetry)
        async with self._client.messages.stream(
            model=self._model,
            system=_SYSTEM_PROMPT,
            max_tokens=self._max_tokens,
            messages=[{"role": "user", "content": user_msg}],
        ) as stream:
            async for delta in stream.text_stream:
                yield delta


def get_agent() -> VoiceAgent:
    if not settings.anthropic_api_key:
        raise RuntimeError("ANTHROPIC_API_KEY is not configured")
    return VoiceAgent(
        api_key=settings.anthropic_api_key,
        model=settings.claude_model,
        max_tokens=settings.max_tokens,
    )
