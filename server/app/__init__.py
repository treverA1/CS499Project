"""Application factory: builds and wires the Flask app."""
from flask import Flask

from .config import Config
from .db import init_db
from .errors import register_error_handlers
from .extensions import jwt, limiter


def create_app(config_class=Config):
    app = Flask(__name__)
    app.config.from_object(config_class)

    # Fail fast: never start with a missing or weak signing key.
    secret = app.config.get("JWT_SECRET_KEY")
    if not secret or len(secret) < 32:
        raise RuntimeError("JWT_SECRET_KEY is missing or shorter than 32 characters. Set it in server/.env.")

    init_db(app)
    jwt.init_app(app)
    limiter.init_app(app)
    register_error_handlers(app)

    from .routes.health import bp as health_bp
    from .routes.auth import bp as auth_bp
    from .routes.parts import bp as parts_bp
    from .routes.reports import bp as reports_bp
    app.register_blueprint(health_bp, url_prefix="/api/v1")
    app.register_blueprint(auth_bp, url_prefix="/api/v1/auth")
    app.register_blueprint(parts_bp, url_prefix="/api/v1/parts")
    app.register_blueprint(reports_bp, url_prefix="/api/v1/reports")
    return app

    return app