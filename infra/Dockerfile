FROM python:3.12-slim AS base

ENV PYTHONUNBUFFERED=1 \
    PYTHONDONTWRITEBYTECODE=1 \
    UV_LINK_MODE=copy \
    UV_COMPILE_BYTECODE=1

RUN pip install --no-cache-dir uv==0.8.17

WORKDIR /app

COPY apps/api/pyproject.toml ./
RUN uv sync --no-dev --no-install-project

COPY apps/api/ ./
RUN uv sync --no-dev

EXPOSE 8000

CMD ["uv", "run", "uvicorn", "pocketops_api.main:app", "--host", "0.0.0.0", "--port", "8000"]
