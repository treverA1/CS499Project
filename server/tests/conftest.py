import pytest

from app import create_app
from app.config import TestConfig
from app.db import get_db
from scripts.init_db import apply as apply_schema

COLLECTIONS = ("users", "parts", "locations", "transactions")


@pytest.fixture
def app():
    return create_app(TestConfig)


@pytest.fixture
def db(app):
    with app.app_context():
        database = get_db()
        # Safety check: never wipe the real database.
        assert database.name.endswith("_test"), f"refusing to clear '{database.name}'"
        apply_schema(database)  # validators and indexes, same as the real database
        for name in COLLECTIONS:
            database[name].delete_many({})
        yield database


@pytest.fixture
def client(app, db):
    return app.test_client()


# ---- helpers used by many tests ----

def register(client, username, password="password123", role=None, token=None):
    body = {"username": username, "password": password}
    if role:
        body["role"] = role
    headers = {"Authorization": f"Bearer {token}"} if token else {}
    return client.post("/api/v1/auth/register", json=body, headers=headers)


def login(client, username, password="password123"):
    return client.post("/api/v1/auth/login", json={"username": username, "password": password})


def token_for(client, username, password="password123"):
    return login(client, username, password).get_json()["access_token"]
