from collections.abc import AsyncIterator
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from pocketops_api.core.settings import settings
from pocketops_api.routes import health, voice


@asynccontextmanager
async def lifespan(_: FastAPI) -> AsyncIterator[None]:
    yield


app = FastAPI(
    title="PocketOps Voice Gateway",
    description="WebSocket gateway between a Wear OS running companion and Claude.",
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors_origins,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(health.router)
app.include_router(voice.router)


@app.get("/")
async def root() -> dict[str, str]:
    return {"service": "pocketops-voice-gateway", "ws": "/ws/voice", "docs": "/docs"}
