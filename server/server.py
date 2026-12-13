"""Minimal AI relay for TEXMERCH OS. Keeps the model API key on the server.

POST /ask  {"prompt": "..."}  with header  Authorization: Bearer <APP_TOKEN>
Returns    {"reply": "..."}

Environment: ANTHROPIC_API_KEY, APP_TOKEN (long random string), optional ANTHROPIC_MODEL, PORT.
Run it behind HTTPS (your host's TLS or a reverse proxy); the app refuses plain http.
"""
import hmac
import json
import os
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

API_KEY = os.environ["ANTHROPIC_API_KEY"]
APP_TOKEN = os.environ["APP_TOKEN"]
MODEL = os.environ.get("ANTHROPIC_MODEL", "claude-sonnet-5-5")
SYSTEM = ("You assist textile engineers and apparel merchandisers. Be concise and practical. "
          "State assumptions, and say when a standard or buyer manual must be checked.")


def ask_model(prompt):
    body = {"model": MODEL, "max_tokens": 2000, "system": SYSTEM,
            "messages": [{"role": "user", "content": prompt}]}
    request = urllib.request.Request(
        "https://api.anthropic.com/v1/messages", json.dumps(body).encode(),
        {"x-api-key": API_KEY, "anthropic-version": "2023-06-01", "content-type": "application/json"})
    with urllib.request.urlopen(request, timeout=55) as response:
        data = json.load(response)
    return "".join(block.get("text", "") for block in data["content"] if block.get("type") == "text")


class Handler(BaseHTTPRequestHandler):
    timeout = 30

    def reply(self, code, payload):
        data = json.dumps(payload).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_POST(self):
        expected = f"Bearer {APP_TOKEN}".encode()
        given = self.headers.get("Authorization", "").encode()
        if self.path != "/ask" or not hmac.compare_digest(given, expected):
            return self.reply(401, {"error": "unauthorised"})
        try:
            length = int(self.headers.get("Content-Length", 0))
            if not 0 < length <= 20000:
                return self.reply(413, {"error": "request size"})
            prompt = str(json.loads(self.rfile.read(length))["prompt"])
        except (ValueError, KeyError, TypeError):
            return self.reply(400, {"error": "bad request"})
        try:
            self.reply(200, {"reply": ask_model(prompt)})
        except Exception as error:
            print("model call failed:", type(error).__name__)
            self.reply(502, {"error": "model unavailable"})


if __name__ == "__main__":
    ThreadingHTTPServer(("0.0.0.0", int(os.environ.get("PORT", "8080"))), Handler).serve_forever()
