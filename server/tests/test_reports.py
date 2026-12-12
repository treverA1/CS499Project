import uuid
from datetime import datetime, timedelta, timezone

import pytest

from tests.conftest import register, token_for


def auth(token):
    return {"Authorization": f"Bearer {token}"}


@pytest.fixture
def boss(client):
    register(client, "boss")
    return token_for(client, "boss")


@pytest.fixture
def tech(client, boss):
    register(client, "tech1", token=boss)
    return token_for(client, "tech1")


def add_part(client, token, number, name, qty, location, reorder=0):
    response = client.post("/api/v1/parts", headers=auth(token), json={
        "part_number": number, "name": name, "quantity": qty,
        "location": location, "reorder_level": reorder})
    assert response.status_code == 201


def change(client, token, number, delta, reason, note=None):
    body = {"delta": delta, "reason": reason, "client_change_id": uuid.uuid4().hex}
    if note:
        body["note"] = note
    response = client.post(f"/api/v1/parts/{number}/adjust", headers=auth(token), json=body)
    assert response.status_code == 200


@pytest.fixture
def shop(client, boss, tech):
    """Pump: 10, reorder at 4.  Filter: 2, reorder at 3 (low).
    Clamp: 0, reorder at 5 (low).  Bolt: 0, no reorder level (not tracked)."""
    add_part(client, boss, "HP-100", "Hydraulic Pump", 10, "C3", reorder=4)
    add_part(client, boss, "HF-200", "Hydraulic Filter", 2, "C3", reorder=3)
    add_part(client, boss, "HC-300", "Hose Clamp", 0, "A1", reorder=5)
    add_part(client, boss, "BT-400", "Bolt", 0, "A1")
    change(client, tech, "HP-100", -3, "ISSUE")
    change(client, tech, "HP-100", -1, "ISSUE")
    change(client, boss, "HP-100", -1, "SCRAP", note="Cracked")
    change(client, tech, "HF-200", -1, "ISSUE")


# ---- low stock ----

def test_low_stock_lists_parts_at_or_below_reorder_level(client, tech, shop):
    response = client.get("/api/v1/reports/low-stock", headers=auth(tech))
    assert response.status_code == 200
    parts = response.get_json()["parts"]
    assert [p["part_number"] for p in parts] == ["HC-300", "HF-200"]  # biggest shortfall first
    assert parts[0]["shortfall"] == 5
    assert parts[1]["quantity"] == 1 and parts[1]["shortfall"] == 2


def test_low_stock_needs_login(client, shop):
    assert client.get("/api/v1/reports/low-stock").status_code == 401


# ---- usage ----

def test_usage_totals_issues_and_scraps_per_part(client, boss, shop):
    parts = client.get("/api/v1/reports/usage?days=30", headers=auth(boss)).get_json()["parts"]
    pump = parts[0]
    assert pump["part_number"] == "HP-100"
    assert pump["name"] == "Hydraulic Pump"                      # joined with $lookup
    assert (pump["issued"], pump["scrapped"], pump["total_used"]) == (4, 1, 5)
    assert pump["transactions"] == 3                             # starting stock receipt not counted
    assert pump["quantity_on_hand"] == 5
    assert pump["days_of_stock_left"] == 30.0                    # 5 left, 5 used in 30 days
    assert [p["part_number"] for p in parts] == ["HP-100", "HF-200"]


def test_usage_ignores_records_older_than_the_period(client, db, boss, shop):
    part = db.parts.find_one({"part_number": "HF-200"})
    db.transactions.insert_one({
        "part_id": part["_id"], "part_number": "HF-200", "delta": -50, "reason": "ISSUE",
        "quantity_after": 0, "username": "tech1", "client_change_id": uuid.uuid4().hex,
        "created_at": datetime.now(timezone.utc) - timedelta(days=60)})
    parts = client.get("/api/v1/reports/usage?days=30", headers=auth(boss)).get_json()["parts"]
    filter_row = next(p for p in parts if p["part_number"] == "HF-200")
    assert filter_row["issued"] == 1


@pytest.mark.parametrize("days", ["0", "400", "abc"])
def test_bad_period_is_rejected(client, boss, days):
    response = client.get(f"/api/v1/reports/usage?days={days}", headers=auth(boss))
    assert response.status_code == 400


def test_technician_cannot_see_usage(client, tech, shop):
    assert client.get("/api/v1/reports/usage", headers=auth(tech)).status_code == 403


# ---- activity ----

def test_activity_counts_changes_per_user(client, boss, shop):
    users = client.get("/api/v1/reports/activity?days=7", headers=auth(boss)).get_json()["users"]
    by_name = {u["username"]: u for u in users}
    assert by_name["tech1"]["by_reason"] == {"ISSUE": 3}
    # boss: starting-stock receipts for the two parts that began with stock, plus one scrap
    assert by_name["boss"]["by_reason"] == {"RECEIVE": 2, "SCRAP": 1}
    assert [u["username"] for u in users] == ["boss", "tech1"]  # 3 each, so ties go by name


def test_technician_cannot_see_activity(client, tech, shop):
    assert client.get("/api/v1/reports/activity", headers=auth(tech)).status_code == 403


# ---- locations ----

def test_location_totals(client, boss, shop):
    rows = client.get("/api/v1/reports/locations", headers=auth(boss)).get_json()["locations"]
    assert rows == [
        {"location": "A1", "parts": 2, "units": 0, "low_stock": 1},
        {"location": "C3", "parts": 2, "units": 6, "low_stock": 1},
    ]
