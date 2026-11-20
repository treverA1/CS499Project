#Parts endpoints. Every route needs a login; some need a supervisor.
from flask import Blueprint, jsonify, request
from flask_jwt_extended import get_jwt, get_jwt_identity, jwt_required

from ..db import get_client, get_db
from ..repositories.part_repository import PartRepository
from ..repositories.transaction_repository import TransactionRepository
from ..schemas.parts import AdjustSchema, CreatePartSchema, part_to_json, transaction_to_json
from ..security import role_required
from ..services.part_service import PartService

bp = Blueprint("parts", __name__)


def _service():
    db = get_db()
    return PartService(get_client(), PartRepository(db), TransactionRepository(db))


@bp.get("")
@jwt_required()
def list_parts():
    return jsonify(parts = [part_to_json(p) for p in _service().list_parts()])


@bp.get("/<part_number>")
@jwt_required()
def get_part(part_number):
    return jsonify(part_to_json(_service().get_part(part_number.upper())))


@bp.post("")
@role_required("SUPERVISOR")
def create_part():
    data = CreatePartSchema().load(request.get_json(silent = True) or {})
    part = _service().create_part(data, get_jwt_identity())
    return jsonify(part_to_json(part)), 201


@bp.post("/<part_number>/adjust")
@jwt_required()
def adjust(part_number):
    data = AdjustSchema().load(request.get_json(silent = True) or {})
    record, duplicate = _service().adjust(
        part_number.upper(),
        data["delta"], data["reason"], data["note"], data["client_change_id"],
        username = get_jwt_identity(), role = get_jwt()["role"],
    )
    body = transaction_to_json(record)
    body["duplicate"] = duplicate
    return jsonify(body)


@bp.delete("/<part_number>")
@role_required("SUPERVISOR")
def remove_part(part_number):
    _service().remove_part(part_number.upper())
    return jsonify(part_number = part_number.upper(), active = False)


@bp.get("/<part_number>/history")
@jwt_required()
def history(part_number):
    records = _service().history(part_number.upper())
    return jsonify(history = [transaction_to_json(r) for r in records])