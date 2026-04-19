from fastapi import APIRouter
from pydantic import BaseModel, Field

from pocketops_api.agents.explainer import Explanation, explain

router = APIRouter(tags=["explain"], prefix="/explain")


class ExplainRequest(BaseModel):
    payload: str = Field(..., description="Raw error / log / stack trace to explain")


@router.post("", response_model=Explanation)
async def explain_error(req: ExplainRequest) -> Explanation:
    return await explain(req.payload)
