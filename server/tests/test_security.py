from datetime import timedelta

from flask_jwt_extended import create_access_token

from app import create_app
from app.config import TestConfig
from app.extensions import limiter
from tests.conftest import register


class RateLimitedConfig(TestConfig):
    RATELIMIT_ENABLED = True


def test_login_is_rate_limited(db):
    app = create_app(RateLimitedConfig)
    limiter.reset()  # start from zero; counts are kept in memory
    client = app.test_client()
    attempt = {"username": "nobody", "password": "wrong-password"}

    for _ in range(5):  # the limit is 5 per minute
        assert client.post("/api/v1/auth/login", json=attempt).status_code == 401
    sixth = client.post("/api/v1/auth/login", json=attempt)
    assert sixth.status_code == 429
    assert sixth.get_json()["error"]["code"] == "TOO_MANY_REQUESTS"
    limiter.reset()


def test_expired_token_is_rejected(app, client):
    register(client, "boss")
    with app.app_context():
        token = create_access_token(identity="boss", additional_claims={"role": "SUPERVISOR"},
                                    expires_delta=timedelta(seconds=-1))
    response = client.get("/api/v1/auth/me", headers={"Authorization": f"Bearer {token}"})
    assert response.status_code == 401
    assert response.get_json()["error"]["code"] == "TOKEN_EXPIRED"


def test_token_signed_with_another_key_is_rejected(client):
    import jwt as pyjwt  # PyJWT, installed with flask-jwt-extended
    forged = pyjwt.encode({"sub": "boss", "role": "SUPERVISOR", "type": "access"},
                          "a-different-secret-that-is-long-enough-123", algorithm="HS256")
    response = client.get("/api/v1/auth/me", headers={"Authorization": f"Bearer {forged}"})
    assert response.status_code == 401


def test_oversized_request_is_refused(client):
    huge = {"username": "boss", "password": "x" * 20_000}  # over the 16 KB limit
    response = client.post("/api/v1/auth/register", json=huge)
    assert response.status_code == 413
