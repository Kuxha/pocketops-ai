from contextlib import asynccontextmanager
from collections.abc import AsyncIterator

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from pocketops_api.core.settings import settings
from pocketops_api.routes import explain, health


@asynccontextmanager
async def lifespan(_: FastAPI) -> AsyncIterator[None]:
    yield


app = FastAPI(
    title="PocketOps API",
    description="AI SRE copilot — backend for pocketops.ai",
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
app.include_router(explain.router)


@app.get("/")
async def root() -> dict[str, str]:
    return {"service": "pocketops-api", "docs": "/docs"}
