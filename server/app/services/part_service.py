#Inventory rules: who can change stock, which way, and the audit trail.
import uuid
from datetime import datetime, timezone

from pymongo.errors import DuplicateKeyError

from ..errors import ApiError

SUPERVISOR = "SUPERVISOR"
TECHNICIAN = "TECHNICIAN"

# sign: -1 must decrease, +1 must increase, 0 either way
REASON_RULES = {
    "ISSUE":   {"sign": -1, "roles": {SUPERVISOR, TECHNICIAN}, "note_required": False},
    "RECEIVE": {"sign": +1, "roles": {SUPERVISOR},             "note_required": False},
    "ADJUST":  {"sign": 0,  "roles": {SUPERVISOR},             "note_required": True},
    "SCRAP":   {"sign": -1, "roles": {SUPERVISOR},             "note_required": True},
}


def _utc_now():
    return datetime.now(timezone.utc)


class PartService:
    def __init__(self, client, parts, transactions, clock=_utc_now):
        self.client = client          # needed to start a transaction session
        self.parts = parts
        self.transactions = transactions
        self.clock = clock

    # ---------- reading ----------

    def list_parts(self):
        return self.parts.list_active()

    def get_part(self, part_number):
        part = self.parts.find_by_number(part_number)
        if part is None or not part["active"]:
            raise ApiError(404, "PART_NOT_FOUND", f"No active part {part_number}.")
        return part

    def history(self, part_number, limit=50):
        part = self.parts.find_by_number(part_number)  # removed parts keep their history
        if part is None:
            raise ApiError(404, "PART_NOT_FOUND", f"No part {part_number}.")
        return self.transactions.history(part["_id"], limit)

    # ---------- creating ----------

    def create_part(self, data, username):
        now = self.clock()
        part = {
            "part_number": data["part_number"],
            "name": data["name"],
            "quantity": data["quantity"],
            "location": data["location"],
            "reorder_level": data["reorder_level"],
            "active": True,
            "created_at": now,
            "updated_at": now,
        }

        def work(session):
            part_id = self.parts.insert(part, session)
            if part["quantity"] > 0:
                # Starting stock goes in the audit trail like any other receipt.
                self.transactions.insert({
                    "part_id": part_id,
                    "part_number": part["part_number"],
                    "delta": part["quantity"],
                    "reason": "RECEIVE",
                    "note": "Initial stock",
                    "quantity_after": part["quantity"],
                    "username": username,
                    "client_change_id": f"init-{uuid.uuid4().hex}",
                    "created_at": now,
                }, session)

        try:
            self._in_transaction(work)
        except DuplicateKeyError:
            raise ApiError(409, "PART_EXISTS", f"Part number {part['part_number']} already exists.")
        return part

    # ---------- changing quantity ----------

    def adjust(self, part_number, delta, reason, note, client_change_id, username, role):
        rule = REASON_RULES[reason]
        if role not in rule["roles"]:
            raise ApiError(403, "FORBIDDEN", f"Your role can't record a {reason}.")
        if rule["sign"] and (delta > 0) != (rule["sign"] > 0):
            direction = "add to" if rule["sign"] > 0 else "take from"
            raise ApiError(400, "WRONG_DIRECTION", f"A {reason} must {direction} stock.")
        if rule["note_required"] and not (note and note.strip()):
            raise ApiError(400, "NOTE_REQUIRED", f"A {reason} needs a note explaining why.")

        # Same change sent twice (app retried after a dropped connection): don't apply it again.
        earlier = self.transactions.find_by_change_id(client_change_id)
        if earlier is not None:
            return earlier, True

        now = self.clock()

        def work(session):
            part = self.parts.find_by_number(part_number, session)
            if part is None or not part["active"]:
                raise ApiError(404, "PART_NOT_FOUND", f"No active part {part_number}.")

            updated = self.parts.apply_delta(part["_id"], delta, now, session)
            if updated is None:
                raise ApiError(409, "INSUFFICIENT_STOCK",
                               f"Only {part['quantity']} on hand; can't take {-delta}.")

            record = {
                "part_id": part["_id"],
                "part_number": part_number,
                "delta": delta,
                "reason": reason,
                "quantity_after": updated["quantity"],
                "username": username,
                "client_change_id": client_change_id,
                "created_at": now,
            }
            if note and note.strip():
                record["note"] = note.strip()
            self.transactions.insert(record, session)
            return record

        try:
            return self._in_transaction(work), False
        except DuplicateKeyError:
            # Two copies of the same change arrived at once; the other one won.
            return self.transactions.find_by_change_id(client_change_id), True

    # ---------- removing ----------

    def remove_part(self, part_number):
        part = self.get_part(part_number)
        if part["quantity"] > 0:
            raise ApiError(409, "STOCK_REMAINING",
                           f"{part['quantity']} still on hand. Issue or scrap them first.")
        if not self.parts.deactivate_if_empty(part["_id"], self.clock()):
            raise ApiError(409, "STOCK_REMAINING", "Stock changed while removing. Try again.")

    # ---------- helpers ----------

    def _in_transaction(self, work):
        """Run work(session) as one all-or-nothing transaction.
        with_transaction retries automatically on temporary write conflicts."""
        with self.client.start_session() as session:
            return session.with_transaction(work)