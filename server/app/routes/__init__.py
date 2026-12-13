"""Routes: read the HTTP request, call a service, return JSON. No business rules here."""
"""Services: the business rules (who may do what, quantity rules, audit trail)."""
"""Repositories: the only code that talks to MongoDB."""
"""Schemas: marshmallow classes that check and clean incoming JSON."""