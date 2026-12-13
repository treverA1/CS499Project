#GET /reports/low-stock, /reports/usage, /reports/activity, /reports/locations
from flask import Blueprint, jsonify, request
from flask_jwt_extended import jwt_required

from ..db import get_db
from ..repositories.report_repository import ReportRepository
from ..schemas.reports import PeriodSchema
from ..security import role_required
from ..services.report_service import ReportService

bp = Blueprint("reports", __name__)


def _service():
    return ReportService(ReportRepository(get_db()))


def _days():
    return PeriodSchema().load(request.args)["days"]


@bp.get("/low-stock")
@jwt_required()  # everyone on the floor should see what's running low
def low_stock():
    return jsonify(_service().low_stock())


@bp.get("/usage")
@role_required("SUPERVISOR")
def usage():
    return jsonify(_service().usage(_days()))


@bp.get("/activity")
@role_required("SUPERVISOR")
def activity():
    return jsonify(_service().activity(_days()))


@bp.get("/locations")
@role_required("SUPERVISOR")
def locations():
    return jsonify(_service().by_location())