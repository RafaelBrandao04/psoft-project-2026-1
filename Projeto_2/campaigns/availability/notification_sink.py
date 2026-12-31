"""Stands for the three external notification channels of lms-readers (QA-AVAIL-03, ISSUE-27 / #56).

SMTP on 2525, SMS gateway and webhook on 8080 (POST /sms, /webhook). Every delivery is kept with its arrival time and
read with GET /deliveries. POST /smtp/<mode> changes how the SMTP server behaves, without restarting anything:
  ok      accepts the message
  refuse  closes the connection at once
  hang    accepts the connection and never answers: the client only gives up at its timeout
"""
import email
import json
import re
import socketserver
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

LENDING = re.compile(r"#(\d{4}/\d+)")
KINDS = {"has been registered": "LENDING_CREATED", "returned": "LENDING_RETURNED", "overdue": "LENDING_OVERDUE"}
state = {"smtp": "ok"}
deliveries = []
attempts = {"ok": 0, "refuse": 0, "hang": 0}
lock = threading.Lock()


def record(channel, text, kind=None, source=None):
    number = LENDING.search(text)
    kind = kind or next((value for words, value in KINDS.items() if words in text), None)
    with lock:
        deliveries.append({"at": time.time(), "channel": channel, "event": kind,
                           "lending": number.group(1) if number else None, "source": source})


class Smtp(socketserver.StreamRequestHandler):
    def reply(self, line):
        self.wfile.write(line.encode() + b"\r\n")

    def handle(self):
        mode = state["smtp"]
        with lock:
            attempts[mode] += 1
        if mode == "refuse":
            return
        if mode == "hang":
            self.connection.settimeout(60)
            try:
                self.connection.recv(1)                    # returns when the client gives up
            except OSError:
                pass
            return
        self.reply("220 sink")
        for raw in self.rfile:
            command = raw.decode(errors="replace").strip().upper()
            if command.startswith("DATA"):
                self.reply("354 go on")
                lines = []
                for part in self.rfile:
                    if part.rstrip(b"\r\n") == b".":
                        break
                    lines.append(part)
                # Decoded: with accents, the text is sent encoded and may cut the number of the lending in two lines
                text = email.message_from_bytes(b"".join(lines)).get_payload(decode=True).decode(errors="replace")
                record("email", text)
            elif command.startswith("QUIT"):
                self.reply("221 bye")
                return
            self.reply("250 ok")


class Http(BaseHTTPRequestHandler):
    def answer(self, body, code=200):
        data = json.dumps(body).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        with lock:
            self.answer({"smtp": state["smtp"], "smtp_attempts": attempts, "deliveries": deliveries, "now": time.time()})

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers.get("Content-Length") or 0)) or b"{}")
        if self.path.startswith("/smtp/") and self.path[6:] in attempts:
            state["smtp"] = self.path[6:]
        elif self.path == "/sms":
            record("sms", body.get("message", ""), body.get("eventType"), self.client_address[0])
        elif self.path == "/webhook":
            record("webhook", body.get("body", ""), body.get("eventType"), self.client_address[0])
        else:
            return self.answer({}, 404)
        self.answer({"at": time.time()})

    def log_message(self, *_):
        pass


if __name__ == "__main__":
    socketserver.ThreadingTCPServer.allow_reuse_address = True
    socketserver.ThreadingTCPServer.daemon_threads = True
    threading.Thread(target=socketserver.ThreadingTCPServer(("", 2525), Smtp).serve_forever, daemon=True).start()
    ThreadingHTTPServer(("", 8080), Http).serve_forever()
