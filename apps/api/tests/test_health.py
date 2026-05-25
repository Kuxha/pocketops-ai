from fastapi.testclient import TestClient

from pocketops_api.main import app

client = TestClient(app)


def test_health() -> None:
    r = client.get("/health")
    assert r.status_code == 200
    body = r.json()
    assert body["status"] == "ok"
    assert body["service"] == "pocketops-api"


def test_root() -> None:
    r = client.get("/")
    assert r.status_code == 200
    assert r.json()["ws"] == "/ws/voice"
