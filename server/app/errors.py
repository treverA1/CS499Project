from flask import jsonify
from marshmallow import ValidationError
from werkzeug.exceptions import HTTPException


class ApiError(Exception):
    """Raised by services when a business rule says no."""

    def __init__(self, status, code, message):
        super().__init__(message)
        self.status, self.code, self.message = status, code, message


def register_error_handlers(app):
    @app.errorhandler(ApiError)
    def handle_api_error(e):
        return jsonify(error={"code": e.code, "message": e.message}), e.status

    @app.errorhandler(ValidationError)
    def handle_validation_error(e):
        return jsonify(error={"code": "VALIDATION_FAILED", "message": e.messages}), 400

    @app.errorhandler(HTTPException)
    def handle_http_error(e):
        return jsonify(error={"code": e.name.upper().replace(" ", "_"), "message": e.description}), e.code