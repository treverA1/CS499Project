#Parts, quantity changes, and the audit trail, against the real test database.
import uuid
from concurrent.futures import ThreadPoolExecutor

import pytest

from app.errors import ApiError
from app.repositories.part_repository import PartRepository
from app.repositories.transaction_repository import TransactionRepository
from app.services.part_service import PartService
from tests.conftest import register, token_for

PUMP = {"part_number": "HP-100", "name": "Hydraulic Pump", "quantity": 5, "location": "C3"}


def auth(token):
    return {"Authorization": f"Bearer {token}"}


def change_id():
    return uuid.uuid4().hex


@pytest.fixture
def boss(client):
    register(client, "boss")
    return token_for(client, "boss")


@pytest.fixture
def tech(client, boss):
    register(client, "tech1", token=boss)
    return token_for(client, "tech1")


@pytest.fixture
def pump(client, boss):
    response = client.post("/api/v1/parts", json=PUMP, headers=auth(boss))
    assert response.status_code == 201
    return response.get_json()


def adjust(client, token, delta, reason, note=None, cid=None, part="HP-100"):
    body = {"delta": delta, "reason": reason, "client_change_id": cid or change_id()}
    if note:
        body["note"] = note
    return client.post(f"/api/v1/parts/{part}/adjust", json=body, headers=auth(token))


def quantity(db, part="HP-100"):
    return db.parts.find_one({"part_number": part})["quantity"]


# ---- creating and reading ----

def test_supervisor_creates_part_and_starting_stock_is_logged(client, db, pump):
    assert pump["quantity"] == 5
    log = list(db.transactions.find({"part_number": "HP-100"}))
    assert len(log) == 1
    assert log[0]["reason"] == "RECEIVE" and log[0]["delta"] == 5


def test_technician_cannot_create_parts(client, tech):
    response = client.post("/api/v1/parts", json=PUMP, headers=auth(tech))
    assert response.status_code == 403


def test_duplicate_part_number_is_rejected(client, boss, pump):
    response = client.post("/api/v1/parts", json={**PUMP, "part_number": "hp-100"}, headers=auth(boss))
    assert response.status_code == 409
    assert response.get_json()["error"]["code"] == "PART_EXISTS"


@pytest.mark.parametrize("bad", [{"quantity": -1}, {"quantity": "5"}, {"quantity": 2.5},
                                 {"part_number": "x"}, {"name": ""}, {"extra": "field"}])
def test_bad_part_data_is_rejected(client, boss, bad):
    response = client.post("/api/v1/parts", json={**PUMP, **bad}, headers=auth(boss))
    assert response.status_code == 400


def test_list_needs_login_and_is_sorted_by_name(client, boss, pump):
    assert client.get("/api/v1/parts").status_code == 401
    client.post("/api/v1/parts", headers=auth(boss),
                json={"part_number": "AB-1", "name": "Actuator Bolt", "quantity": 0, "location": "A1"})
    names = [p["name"] for p in client.get("/api/v1/parts", headers=auth(boss)).get_json()["parts"]]
    assert names == ["Actuator Bolt", "Hydraulic Pump"]


# ---- quantity rules ----

def test_technician_issue_lowers_stock_and_is_logged(client, db, tech, pump):
    response = adjust(client, tech, -2, "ISSUE")
    assert response.status_code == 200
    assert response.get_json()["quantity_after"] == 3
    assert quantity(db) == 3
    record = db.transactions.find_one({"reason": "ISSUE"})
    assert record["username"] == "tech1" and record["delta"] == -2


def test_technician_cannot_receive(client, tech, pump):
    assert adjust(client, tech, 3, "RECEIVE").status_code == 403


def test_issue_must_take_stock(client, boss, pump):
    response = adjust(client, boss, 2, "ISSUE")
    assert response.status_code == 400
    assert response.get_json()["error"]["code"] == "WRONG_DIRECTION"


def test_scrap_needs_a_note(client, boss, pump):
    assert adjust(client, boss, -1, "SCRAP").status_code == 400
    assert adjust(client, boss, -1, "SCRAP", note="Cracked housing").status_code == 200


def test_cannot_issue_more_than_on_hand(client, db, tech, pump):
    response = adjust(client, tech, -6, "ISSUE")
    assert response.status_code == 409
    assert response.get_json()["error"]["code"] == "INSUFFICIENT_STOCK"
    assert quantity(db) == 5
    assert db.transactions.count_documents({"reason": "ISSUE"}) == 0


def test_same_change_sent_twice_is_applied_once(client, db, tech, pump):
    cid = change_id()
    first = adjust(client, tech, -1, "ISSUE", cid=cid)
    second = adjust(client, tech, -1, "ISSUE", cid=cid)
    assert first.get_json()["duplicate"] is False
    assert second.get_json()["duplicate"] is True
    assert quantity(db) == 4
    assert db.transactions.count_documents({"client_change_id": cid}) == 1


def test_nosql_injection_in_adjust_is_rejected(client, tech, pump):
    response = client.post("/api/v1/parts/HP-100/adjust", headers=auth(tech),
                           json={"delta": {"$gt": 0}, "reason": "ISSUE", "client_change_id": change_id()})
    assert response.status_code == 400


# ---- the database guarantees ----

def test_concurrent_issues_never_go_below_zero(db, client, boss, pump):
    """Ten people try to take one each when only five exist."""
    service = PartService(db.client, PartRepository(db), TransactionRepository(db))

    def take_one(_):
        try:
            service.adjust("HP-100", -1, "ISSUE", None, change_id(), "tech", "TECHNICIAN")
            return "ok"
        except ApiError as e:
            return e.code

    with ThreadPoolExecutor(max_workers=10) as pool:
        results = list(pool.map(take_one, range(10)))

    assert results.count("ok") == 5
    assert results.count("INSUFFICIENT_STOCK") == 5
    assert quantity(db) == 0
    assert db.transactions.count_documents({"reason": "ISSUE"}) == 5


class FailingLog(TransactionRepository):
    def insert(self, record, session=None):
        raise RuntimeError("simulated crash after the quantity changed")


def test_failed_log_write_rolls_back_the_quantity(db, client, boss, pump):
    """If the audit record can't be saved, the stock change must not be saved either."""
    service = PartService(db.client, PartRepository(db), FailingLog(db))
    with pytest.raises(RuntimeError):
        service.adjust("HP-100", -2, "ISSUE", None, change_id(), "tech", "TECHNICIAN")
    assert quantity(db) == 5


# ---- removing and history ----

def test_part_with_stock_cannot_be_removed(client, boss, pump):
    response = client.delete("/api/v1/parts/HP-100", headers=auth(boss))
    assert response.status_code == 409
    assert response.get_json()["error"]["code"] == "STOCK_REMAINING"


def test_removed_part_leaves_list_but_keeps_history(client, boss, pump):
    adjust(client, boss, -5, "SCRAP", note="Contaminated")
    assert client.delete("/api/v1/parts/HP-100", headers=auth(boss)).status_code == 200
    assert client.get("/api/v1/parts", headers=auth(boss)).get_json()["parts"] == []
    assert adjust(client, boss, 1, "RECEIVE").status_code == 404
    history = client.get("/api/v1/parts/HP-100/history", headers=auth(boss)).get_json()["history"]
    assert [h["reason"] for h in history] == ["SCRAP", "RECEIVE"]  # newest first


def test_technician_cannot_remove(client, tech, pump):
    assert client.delete("/api/v1/parts/HP-100", headers=auth(tech)).status_code == 403
