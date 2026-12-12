def test_health_reports_database_up(client):
    response = client.get("/api/v1/health")
    assert response.status_code == 200
    assert response.get_json() == {"status": "ok", "database": "up"}


def test_unknown_route_returns_json_error(client):
    response = client.get("/api/v1/does-not-exist")
    assert response.status_code == 404
    assert response.get_json()["error"]["code"] == "NOT_FOUND"


def test_missing_secret_stops_startup(monkeypatch):
    import pytest
    from app import create_app
    from app.config import TestConfig

    class NoSecret(TestConfig):
        JWT_SECRET_KEY = None

    with pytest.raises(RuntimeError):
        create_app(NoSecret)
