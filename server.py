#!/usr/bin/env python3
"""Kairo Website + PWA + Automatic SQLite Cloud Sync Server (zero external dependencies)."""
import http.server
import json
import os
import socket
import socketserver
import sqlite3
import urllib.parse
from datetime import datetime, timezone

PORT = int(os.environ.get("PORT", "8080"))
BASE_DIR = os.path.dirname(os.path.abspath(__file__))
PUBLIC_DIR = os.path.join(BASE_DIR, "public")
DB_PATH = os.path.join(BASE_DIR, "kairo_cloud.db")


def init_db() -> None:
    with sqlite3.connect(DB_PATH) as conn:
        conn.execute(
            """CREATE TABLE IF NOT EXISTS user_sync (
                account_id TEXT PRIMARY KEY,
                payload TEXT NOT NULL,
                updated_at TEXT NOT NULL
            )"""
        )
        conn.commit()


class KairoHandler(http.server.SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=PUBLIC_DIR, **kwargs)

    def _send_cors(self) -> None:
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, PUT, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")

    def do_OPTIONS(self) -> None:
        self.send_response(204)
        self._send_cors()
        self.end_headers()

    def do_GET(self) -> None:
        if self.path == "/api/health":
            body = json.dumps({"status": "ok"}).encode("utf-8")
            self.send_response(200)
            self._send_cors()
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(body)
            return

        if self.path.startswith("/api/users/search"):
            parsed = urllib.parse.urlparse(self.path)
            qs = urllib.parse.parse_qs(parsed.query)
            q = (qs.get("q", [""])[0] or "").strip().lower()
            q_no_at = q.lstrip("@")
            results = []
            with sqlite3.connect(DB_PATH) as conn:
                rows = conn.execute("SELECT account_id, payload, updated_at FROM user_sync").fetchall()
            for account_id, payload_str, updated_at in rows:
                try:
                    data = json.loads(payload_str)
                except Exception:
                    continue
                user = data.get("user") or {}
                name = str(user.get("name") or "").strip()
                handle = str(user.get("handle") or "").strip()
                if not name or name.lower() == "guest profile":
                    continue
                if q:
                    h_low = handle.lower()
                    if (
                        q not in name.lower()
                        and q not in h_low
                        and q_no_at not in h_low.lstrip("@")
                        and q not in account_id.lower()
                    ):
                        continue
                results.append({
                    "id": account_id,
                    "name": name,
                    "handle": handle if handle.startswith("@") else f"@{handle}",
                    "bio": user.get("bio") or "",
                    "avatarPreset": user.get("avatarPreset") or "orb",
                    "logs": data.get("logs") or {},
                    "updatedAt": updated_at,
                })
                if len(results) >= 20:
                    break
            body = json.dumps({"users": results}).encode("utf-8")
            self.send_response(200)
            self._send_cors()
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(body)
            return

        if self.path.startswith("/api/sync/"):
            account_id = urllib.parse.unquote(self.path[len("/api/sync/"):]).strip().lower()
            with sqlite3.connect(DB_PATH) as conn:
                row = conn.execute(
                    "SELECT payload, updated_at FROM user_sync WHERE account_id = ?",
                    (account_id,),
                ).fetchone()
            if not row:
                self.send_response(404)
                self._send_cors()
                self.send_header("Content-Type", "application/json")
                self.end_headers()
                self.wfile.write(b'{"error":"not_found"}')
                return
            resp = json.dumps({"account_id": account_id, "updated_at": row[1], "data": json.loads(row[0])}).encode("utf-8")
            self.send_response(200)
            self._send_cors()
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(resp)
            return

        super().do_GET()

    def do_PUT(self) -> None:
        if not self.path.startswith("/api/sync/"):
            self.send_response(404)
            self.end_headers()
            return
        account_id = urllib.parse.unquote(self.path[len("/api/sync/"):]).strip().lower()
        length = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(length).decode("utf-8")
        try:
            json.loads(raw)
        except Exception:
            self.send_response(400)
            self._send_cors()
            self.end_headers()
            return
        now = datetime.now(timezone.utc).isoformat()
        with sqlite3.connect(DB_PATH) as conn:
            conn.execute(
                "INSERT INTO user_sync (account_id, payload, updated_at) VALUES (?, ?, ?) "
                "ON CONFLICT(account_id) DO UPDATE SET payload = excluded.payload, updated_at = excluded.updated_at",
                (account_id, raw, now),
            )
            conn.commit()
        body = json.dumps({"status": "synced", "updated_at": now}).encode("utf-8")
        self.send_response(200)
        self._send_cors()
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(body)


def get_lan_ip() -> str:
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
        s.close()
        return ip
    except Exception:
        return "127.0.0.1"


if __name__ == "__main__":
    init_db()
    class ReusableTCPServer(socketserver.ThreadingTCPServer):
        allow_reuse_address = True
        daemon_threads = True

    with ReusableTCPServer(("0.0.0.0", PORT), KairoHandler) as httpd:
        lan_ip = get_lan_ip()
        print(f"Kairo Web + Cloud Sync running on laptop: http://localhost:{PORT}")
        print(f"Kairo on phone (same Wi-Fi): http://{lan_ip}:{PORT}")
        try:
            httpd.serve_forever()
        except KeyboardInterrupt:
            print("\nStopped Kairo server.")
