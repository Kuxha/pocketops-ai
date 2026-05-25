from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    env: str = "dev"
    anthropic_api_key: str | None = None
    claude_model: str = "claude-3-5-sonnet-latest"
    max_tokens: int = 384

    cors_origins: list[str] = [
        "http://localhost:3000",
        "https://pocketops.ai",
    ]


settings = Settings()
