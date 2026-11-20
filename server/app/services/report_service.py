#Turns a reporting period into a start date and tidies the results for JSON.
from datetime import datetime, timedelta, timezone


def _utc_now():
    return datetime.now(timezone.utc)


class ReportService:
    def __init__(self, reports, clock=_utc_now):
        self.reports = reports
        self.clock = clock

    def low_stock(self):
        return {"parts": self.reports.low_stock()}

    def usage(self, days):
        since = self.clock() - timedelta(days = days)
        rows = self.reports.usage(since, days)
        for row in rows:
            row["last_used"] = row["last_used"].isoformat()
        return {"days": days, "since": since.isoformat(), "parts": rows}

    def activity(self, days):
        since = self.clock() - timedelta(days = days)
        return {"days": days, "since": since.isoformat(), "users": self.reports.activity(since)}

    def by_location(self):
        return {"locations": self.reports.by_location()}