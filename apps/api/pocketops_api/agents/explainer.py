"""Phase 1 placeholder agent — explains an error payload.

Real Pydantic AI agent + tools land in Phase 1 of the roadmap.
This stub exists so routes can import a stable interface today.
"""

from pydantic import BaseModel


class Explanation(BaseModel):
    hypothesis: str
    confidence: float
    suggested_next_steps: list[str]


async def explain(payload: str) -> Explanation:
    return Explanation(
        hypothesis="Agent not wired up yet — Phase 1 of the roadmap.",
        confidence=0.0,
        suggested_next_steps=[
            "Implement Pydantic AI agent in pocketops_api/agents/explainer.py",
            "Add ANTHROPIC_API_KEY to environment",
        ],
    )
