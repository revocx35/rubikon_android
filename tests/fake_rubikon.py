#!/usr/bin/env python3
"""Throwaway Rubikon API for emulator checks: the app's own routes, no authentik, no browser."""
import json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

PORT = 18090
PNG = bytes.fromhex(
    "89504e470d0a1a0a0000000d49484452000000100000001008020000009091"
    "3c1a0000000f49444154789c6360f8cf803b3060ca0200a13b0b6b3c6d0f5c"
    "0000000049454e44ae426082"
)

JOBS = [
    {"job_id": "j_ok", "url": "https://edpuzzle.com/assignments/abc123/watch", "label": "Biology — cell energy",
     "state": "succeeded", "message": "finished the assignment", "progress": "", "source": "ui",
     "created_at": 1765200000, "started_at": 1765200010, "finished_at": 1765201800, "screenshot": "shot.png"},
    {"job_id": "j_run", "url": "https://edpuzzle.com/assignments/def456/watch", "label": "",
     "state": "running", "message": "answering question 2 of 6", "progress": "2/6", "source": "mcp",
     "created_at": 1765202000, "started_at": 1765202010, "finished_at": None, "screenshot": ""},
    {"job_id": "j_wait", "url": "https://edpuzzle.com/assignments/ghi789/watch", "label": "History — 1919",
     "state": "queued", "message": "waiting for the browser", "progress": "", "source": "ui",
     "created_at": 1765203000, "started_at": None, "finished_at": None, "screenshot": ""},
]

HOMEWORK = [
    {"homework_id": "hw_1", "title": "Photosynthesis worksheet", "subject": "Biology", "course": "Biology 10-B",
     "course_id": "c_1", "coursework_id": "cw_1", "page_url": "https://classroom.google.com/c/c_1/a/cw_1",
     "due_at": "tomorrow 09:00", "instructions": "Answer every question on the worksheet.",
     "submission": "1. Chlorophyll absorbs light.\n2. Oxygen is released.", "sources": [], "state": "revise",
     "verdict": "revise", "review": {"notes": "Reads a little too polished.",
     "problems": [{"where": "Q2", "issue": "the working skips a step", "fix": "show the step"}]},
     "review_score": 71, "revision": 2, "max_revisions": 6, "user_note": "",
     "has_pdf": True, "submission_pages": 2, "submission_url": "/api/homework/hw_1/submission.pdf",
     "finished_file": "", "draft_at": None, "finished_url": "",
     "created_at": 1765100000, "updated_at": 1765190000, "finished_at": None,
     "events": [{"at": 1765190000, "level": "info", "message": "review asked for changes"}]},
    {"homework_id": "hw_2", "title": "Trigonometry exercises 12-20", "subject": "Maths", "course": "Maths 10-A",
     "course_id": "c_2", "coursework_id": "cw_2", "page_url": "", "due_at": "Friday",
     "instructions": "Show all working.", "submission": "12. 0.5\n13. 0.866", "sources": [],
     "state": "discovered", "verdict": "", "review": None, "review_score": None, "revision": 0,
     "max_revisions": 6, "user_note": "", "has_pdf": False, "submission_pages": 0, "submission_url": "",
     "finished_file": "", "draft_at": None, "finished_url": "", "created_at": 1765180000,
     "updated_at": 1765180000, "finished_at": None, "events": []},
    {"homework_id": "hw_3", "title": "Book report: The Trial", "subject": "Literature", "course": "Literature",
     "course_id": "c_3", "coursework_id": "cw_3", "page_url": "", "due_at": "", "instructions": "",
     "submission": "Kafka's opening is a study in bureaucracy.", "sources": [], "state": "ready",
     "verdict": "pass", "review": {"notes": "Sounds like a student.", "problems": []}, "review_score": 88,
     "revision": 1, "max_revisions": 6, "user_note": "", "has_pdf": True, "submission_pages": 3,
     "submission_url": "/api/homework/hw_3/submission.pdf", "finished_file": "", "draft_at": None,
     "finished_url": "", "created_at": 1765000000, "updated_at": 1765195000, "finished_at": None, "events": []},
]

STATUS = {"ok": True, "busy": True, "current_job": "j_run", "current_message": "answering question 2 of 6",
          "queued": 1, "running": 1, "model": "gpt-4o-mini", "provider": "openai", "model_configured": True,
          "max_minutes": 45, "extension_version": "1.1.0", "uptime_seconds": 3600,
          "classroom_configured": True,
          "homework": {"discovered": 1, "queued": 0, "submitted": 1, "ready": 1, "finished": 0}}

SETTINGS = {"ok": True, "llm_provider": "openai", "llm_base_url": "https://api.openai.com/v1",
            "llm_model": "gpt-4o-mini", "llm_api_key_set": True, "llm_api_key_masked": "sk-••••••••abcd",
            "max_tokens": 700, "max_minutes": 45, "review_max_tokens": 900, "review_min_score": 78,
            "max_revisions": 6, "telerouter_url": "https://telerouter.home:47801", "telerouter_token_set": True,
            "telerouter_token_masked": "••••••••", "telerouter_ca": "/data/telerouter-ca.pem",
            "telerouter_ca_sha256": "ab12cd34ef56ab12cd34ef56ab12cd34ef56ab12cd34ef56ab12cd34ef56ab12",
            "model_configured": True, "api_token": "tok_demo_1234567890", "mcp_url": "/mcp/",
            "extension_version": "1.1.0"}


class Handler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *a):
        print("REQ", self.command, self.path, *a, flush=True)

    def send(self, obj, code=200, ctype="application/json"):
        raw = json.dumps(obj).encode() if not isinstance(obj, bytes) else obj
        self.send_response(code)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        path = self.path.split("?")[0]
        if path == "/api/ping":
            return self.send({"ok": True, "app": "rubikon"})
        if path == "/api/status":
            return self.send(STATUS)
        if path == "/api/jobs":
            return self.send({"ok": True, "jobs": JOBS})
        if path.startswith("/api/jobs/"):
            jid = path.split("/")[3]
            job = next((j for j in JOBS if j["job_id"] == jid), None)
            if path.endswith("/screenshot"):
                return self.send(PNG, ctype="image/png")
            if not job:
                return self.send({"detail": "no such job"}, 404)
            return self.send({"ok": True, "job": job, "busy": True, "current_job": "j_run",
                              "events": [{"at": 1765202010, "level": "info", "message": "opened the assignment"},
                                         {"at": 1765202020, "level": "info", "message": "playing the video"},
                                         {"at": 1765202040, "level": "info", "message": "answering question 2 of 6"}]})
        if path == "/api/homework":
            return self.send({"ok": True, "homework": HOMEWORK})
        if path.startswith("/api/homework/"):
            hid = path.split("/")[3]
            hw = next((h for h in HOMEWORK if h["homework_id"] == hid), None)
            if not hw:
                return self.send({"detail": "no such homework"}, 404)
            return self.send({"ok": True, "homework": hw})
        if path == "/api/settings":
            return self.send(SETTINGS)
        if path == "/api/general/classroom":
            return self.send({"ok": True, "account": "school@example.com", "pages": [
                {"title": "Biology 10-B", "url": "https://classroom.google.com/c/c_1", "text": "Photosynthesis worksheet due tomorrow"}]})
        return self.send({"detail": "not found"}, 404)

    def do_POST(self):
        path = self.path.split("?")[0]
        length = int(self.headers.get("Content-Length") or 0)
        self.rfile.read(length)
        hid = path.split("/")[3] if path.startswith("/api/homework/") else ""
        hw = next((h for h in HOMEWORK if h["homework_id"] == hid), None)
        if hw and path.endswith("/upload"):
            return self.send({"ok": True, "homework": {**hw, "state": "uploaded", "finished_file": "x.pdf"}})
        if hw:
            return self.send({"ok": True, "homework": hw})
        if path == "/api/jobs":
            return self.send({"ok": True, "job": JOBS[2]})
        if path == "/api/settings":
            return self.send(SETTINGS)
        return self.send({"ok": True})


ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
