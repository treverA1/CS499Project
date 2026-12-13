from flask import Blueprint, jsonify
from pymongo.errors import PyMongoError

from ..db import get_client
from ..extensions import limiter

bp = Blueprint("health", __name__)


@bp.get("/health")
@limiter.exempt
def health():
    try:
        get_client().admin.command("ping")
    except PyMongoError:
        return jsonify(status="degraded", database="down"), 503
    return jsonify(status="ok", database="up"), 200