from fastapi.testclient import TestClient

from pocketops_api.main import app

client = TestClient(app)


def test_health() -> None:
    r = client.get("/health")
    assert r.status_code == 200
    body = r.json()
    assert body["status"] == "ok"
    assert body["service"] == "pocketops-api"


def test_explain_stub() -> None:
    r = client.post("/explain", json={"payload": "TypeError: foo"})
    assert r.status_code == 200
    body = r.json()
    assert "hypothesis" in body
    assert "confidence" in body
