from datetime import datetime, timedelta, timezone

import pytest
from pymongo.errors import WriteError

from app.repositories.user_repository import UserRepository
from app.services.auth_service import AuthService, LOCKOUT
from app.errors import ApiError
from tests.conftest import login, register, token_for


def auth(token):
    return {"Authorization": f"Bearer {token}"}


# ---- registering ----

def test_first_account_becomes_supervisor(client):
    response = register(client, "boss")
    assert response.status_code == 201
    assert response.get_json() == {"username": "boss", "role": "SUPERVISOR"}


def test_after_first_account_registering_needs_a_supervisor(client):
    register(client, "boss")
    response = register(client, "tech1")
    assert response.status_code == 403


def test_supervisor_creates_technician_by_default(client):
    register(client, "boss")
    response = register(client, "tech1", token=token_for(client, "boss"))
    assert response.status_code == 201
    assert response.get_json()["role"] == "TECHNICIAN"


def test_technician_cannot_create_accounts(client):
    register(client, "boss")
    register(client, "tech1", token=token_for(client, "boss"))
    response = register(client, "tech2", token=token_for(client, "tech1"))
    assert response.status_code == 403


def test_usernames_are_case_insensitive(client):
    register(client, "boss")
    response = register(client, "BOSS", token=token_for(client, "boss"))
    assert response.status_code == 409
    assert response.get_json()["error"]["code"] == "USERNAME_TAKEN"


def test_short_password_is_rejected(client):
    response = register(client, "boss", password="short")
    assert response.status_code == 400
    assert response.get_json()["error"]["code"] == "VALIDATION_FAILED"


def test_password_is_stored_as_bcrypt_hash(client, db):
    register(client, "boss", password="password123")
    stored = db.users.find_one({"username": "boss"})["password_hash"]
    assert stored != "password123"
    assert stored.startswith("$2")


def test_database_refuses_a_plain_text_password(db):
    # Even if the API had a bug, the collection validator blocks this.
    with pytest.raises(WriteError):
        db.users.insert_one({
            "username": "sneaky", "password_hash": "password123", "role": "TECHNICIAN",
            "failed_attempts": 0, "locked_until": None,
            "created_at": datetime.now(timezone.utc),
        })


# ---- logging in ----

def test_login_returns_token_with_role(client):
    register(client, "boss")
    response = login(client, "boss")
    assert response.status_code == 200
    body = response.get_json()
    assert body["role"] == "SUPERVISOR"
    assert body["token_type"] == "Bearer"
    me = client.get("/api/v1/auth/me", headers=auth(body["access_token"]))
    assert me.get_json() == {"username": "boss", "role": "SUPERVISOR"}


def test_wrong_password_and_unknown_user_get_the_same_answer(client):
    register(client, "boss")
    wrong_password = login(client, "boss", "wrong-password")
    unknown_user = login(client, "nobody", "wrong-password")
    assert wrong_password.status_code == unknown_user.status_code == 401
    assert wrong_password.get_json() == unknown_user.get_json()


def test_nosql_injection_is_rejected(client):
    register(client, "boss")
    response = client.post("/api/v1/auth/login",
                           json={"username": {"$ne": ""}, "password": {"$ne": ""}})
    assert response.status_code == 400
    assert response.get_json()["error"]["code"] == "VALIDATION_FAILED"


def test_me_needs_a_token(client):
    response = client.get("/api/v1/auth/me")
    assert response.status_code == 401
    assert response.get_json()["error"]["code"] == "AUTH_REQUIRED"


def test_forged_token_is_rejected(client):
    response = client.get("/api/v1/auth/me", headers=auth("not.a.real-token"))
    assert response.status_code == 401


# ---- lockout (service tested directly so the clock can be moved) ----

class FakeClock:
    def __init__(self):
        self.now = datetime(2026, 1, 1, tzinfo=timezone.utc)

    def __call__(self):
        return self.now


def test_five_failures_lock_the_account_then_it_unlocks(db):
    clock = FakeClock()
    service = AuthService(UserRepository(db), rounds=4, clock=clock)
    service.register("boss", "password123")

    for _ in range(5):
        with pytest.raises(ApiError):
            service.login("boss", "wrong-password")

    # Locked: even the right password is refused.
    with pytest.raises(ApiError):
        service.login("boss", "password123")

    clock.now += LOCKOUT + timedelta(seconds=1)
    assert service.login("boss", "password123")["role"] == "SUPERVISOR"


def test_successful_login_resets_failed_count(db):
    service = AuthService(UserRepository(db), rounds=4, clock=FakeClock())
    service.register("boss", "password123")
    for _ in range(4):
        with pytest.raises(ApiError):
            service.login("boss", "wrong-password")
    service.login("boss", "password123")
    assert db.users.find_one({"username": "boss"})["failed_attempts"] == 0
