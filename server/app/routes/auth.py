
from flask import Blueprint, current_app, jsonify, request
from flask_jwt_extended import create_access_token, get_jwt, get_jwt_identity, jwt_required

from ..db import get_db
from ..extensions import limiter
from ..repositories.user_repository import UserRepository
from ..schemas.auth import LoginSchema, RegisterSchema
from ..services.auth_service import AuthService

bp = Blueprint("auth", __name__)


def _service():
    return AuthService(UserRepository(get_db()), rounds = current_app.config["BCRYPT_ROUNDS"])


@bp.post("/register")
@limiter.limit("10 per hour")
@jwt_required(optional = True)  # no token needed for the very first account
def register():
    data = RegisterSchema().load(request.get_json(silent = True) or {})
    user = _service().register(
        data["username"], data["password"], data.get("role"), get_jwt().get("role"))
    return jsonify(user), 201


@bp.post("/login")
@limiter.limit("5 per minute")
def login():
    data = LoginSchema().load(request.get_json(silent = True) or {})
    user = _service().login(data["username"], data["password"])
    token = create_access_token(identity=user["username"], additional_claims={"role": user["role"]})
    expires = current_app.config["JWT_ACCESS_TOKEN_EXPIRES"]
    return jsonify(
        access_token = token,
        token_type = "Bearer",
        expires_in = int(expires.total_seconds()),
        username = user["username"],
        role = user["role"],
    )


@bp.get("/me")
@jwt_required()
def me():
    return jsonify(username = get_jwt_identity(), role = get_jwt()["role"])