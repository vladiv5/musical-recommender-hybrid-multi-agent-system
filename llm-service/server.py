"""Minimal HTTP/JSON LLM sidecar (Ollama or offline mock) returning parse trace for FLASH-MAS."""

from __future__ import annotations

import argparse
import json
import re
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from typing import Any

import requests

SCHEMA = {
    "type": "object",
    "properties": {
        "title": {"type": ["string", "null"]},
        "artist": {"type": ["string", "null"]},
        "exclude_artist": {"type": ["string", "null"]},
        "genre": {"type": ["string", "null"]},
        "min_duration_seconds": {"type": ["integer", "null"]},
        "max_duration_seconds": {"type": ["integer", "null"]},
        "min_bpm": {"type": ["integer", "null"]},
        "max_bpm": {"type": ["integer", "null"]},
        "min_energy": {"type": ["number", "null"]},
        "max_energy": {"type": ["number", "null"]},
        "min_valence": {"type": ["number", "null"]},
        "max_valence": {"type": ["number", "null"]},
        "min_danceability": {"type": ["number", "null"]},
        "max_danceability": {"type": ["number", "null"]},
        "min_popularity": {"type": ["integer", "null"]},
        "max_popularity": {"type": ["integer", "null"]},
        "allow_explicit": {"type": ["boolean", "null"]},
        "limit": {"type": "integer"},
    },
    "required": [
        "title", "artist", "exclude_artist", "genre",
        "min_duration_seconds", "max_duration_seconds",
        "min_bpm", "max_bpm",
        "min_energy", "max_energy",
        "min_valence", "max_valence",
        "min_danceability", "max_danceability",
        "min_popularity", "max_popularity",
        "allow_explicit", "limit",
    ],
}


def mock_parse(prompt: str) -> dict[str, Any]:
    low = prompt.lower()
    genres = (
        "rock", "pop", "acoustic", "disco", "electronic", "metal", "jazz",
        "hip-hop", "soul", "folk", "indie", "classical", "funk", "dance",
    )
    genre = next((g for g in genres if g in low), None)
    artist_match = re.search(
        r"\bby\s+([A-Za-z0-9 '&-]+?)(?:\s+(?:without|with|for)\b|,|\.|$)",
        prompt.strip(),
        flags=re.IGNORECASE,
    )
    artist = artist_match.group(1).strip() if artist_match else None
    excl = re.search(r"\bwithout\s+([A-Za-z0-9 '&-]+?)(?:,|\.|$)", prompt.strip(), flags=re.IGNORECASE)
    exclude_artist = excl.group(1).strip() if excl else None
    min_energy = 0.70 if ("energetic" in low or "high energy" in low) else None
    max_energy = 0.45 if ("calm" in low or "chill" in low or "relaxing" in low) else None
    min_valence = 0.70 if ("happy" in low or "cheerful" in low or "upbeat" in low) else None
    max_valence = 0.35 if ("sad" in low or "melancholic" in low) else None
    min_danceability = 0.70 if ("danceable" in low or "party" in low) else None
    min_bpm = 120 if ("fast" in low or "running" in low) else None
    max_bpm = 95 if ("slow" in low) else None
    min_popularity = 70 if ("popular" in low or "hits" in low) else None
    max_popularity = 40 if ("underground" in low or "less known" in low) else None
    allow_explicit = True if ("allow explicit" in low) else None
    lim_match = re.search(r"\b(\d+)\s*(?:tracks|songs)\b", low)
    limit = int(lim_match.group(1)) if lim_match else 3
    return {
        "title": None,
        "artist": artist,
        "exclude_artist": exclude_artist,
        "genre": genre,
        "min_duration_seconds": None,
        "max_duration_seconds": None,
        "min_bpm": min_bpm,
        "max_bpm": max_bpm,
        "min_energy": min_energy,
        "max_energy": max_energy,
        "min_valence": min_valence,
        "max_valence": max_valence,
        "min_danceability": min_danceability,
        "max_danceability": None,
        "min_popularity": min_popularity,
        "max_popularity": max_popularity,
        "allow_explicit": allow_explicit,
        "limit": limit,
    }


def ollama_parse(prompt: str, system_prompt: str, model: str, ollama_url: str) -> tuple[dict[str, Any], str]:
    resp = requests.post(
        f"{ollama_url.rstrip('/')}/api/chat",
        json={
            "model": model,
            "messages": [{"role": "system", "content": system_prompt}, {"role": "user", "content": prompt}],
            "format": SCHEMA,
            "stream": False,
            "options": {"temperature": 0.1, "num_ctx": 2048},
        },
        timeout=180,
    )
    resp.raise_for_status()
    raw = resp.json()["message"]["content"].strip()
    return json.loads(raw), raw


def make_handler(mode: str, model: str, system_prompt: str, ollama_url: str) -> type[BaseHTTPRequestHandler]:
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, format: str, *args: Any) -> None:
            return

        def _json(self, code: int, body: dict[str, Any]) -> None:
            raw = json.dumps(body, ensure_ascii=False).encode("utf-8")
            try:
                self.send_response(code)
                self.send_header("Content-Type", "application/json; charset=utf-8")
                self.send_header("Content-Length", str(len(raw)))
                self.end_headers()
                self.wfile.write(raw)
            except (BrokenPipeError, ConnectionAbortedError, ConnectionResetError):
                pass

        def do_GET(self) -> None:
            if self.path != "/health":
                self._json(404, {"error": "Not found"})
                return
            if mode == "mock":
                self._json(200, {"status": "ok", "mode": mode, "model": f"mock-{model}"})
                return
            try:
                r = requests.get(f"{ollama_url.rstrip('/')}/api/tags", timeout=5)
                r.raise_for_status()
            except Exception as exc:
                self._json(503, {"status": "error", "error": str(exc)})
                return
            self._json(200, {"status": "ok", "mode": mode, "model": model})

        def do_POST(self) -> None:
            if self.path != "/parse":
                self._json(404, {"error": "Not found"})
                return
            try:
                n = int(self.headers.get("Content-Length", "0"))
                req = json.loads(self.rfile.read(n).decode("utf-8"))
                prompt = str(req["prompt"])
                t0 = time.perf_counter()
                if mode == "mock":
                    parsed = mock_parse(prompt)
                    raw = json.dumps(parsed, ensure_ascii=False)
                else:
                    parsed, raw = ollama_parse(prompt, system_prompt, model, ollama_url)
                latency_ms = round((time.perf_counter() - t0) * 1000)
                self._json(200, {
                    "filter": parsed,
                    "model": f"mock-{model}" if mode == "mock" else model,
                    "mode": mode,
                    "latency_ms": latency_ms,
                    "system_prompt": system_prompt,
                    "raw_response": raw,
                })
            except Exception as exc:
                self._json(500, {"error": str(exc)})

    return Handler


def main() -> int:
    root = Path(__file__).resolve().parent.parent
    p = argparse.ArgumentParser()
    p.add_argument("--host", default="127.0.0.1")
    p.add_argument("--port", type=int, default=8001)
    p.add_argument("--mode", choices=["ollama", "mock"], default="mock")
    p.add_argument("--model", default="qwen2.5:7b")
    p.add_argument("--ollama-url", default="http://127.0.0.1:11434")
    args = p.parse_args()

    sys_prompt = (root / "prompts" / "query_parser_system.txt").read_text(encoding="utf-8")
    srv = ThreadingHTTPServer((args.host, args.port), make_handler(args.mode, args.model, sys_prompt, args.ollama_url))
    print(f"LLM sidecar listening on http://{args.host}:{args.port} (mode={args.mode}, model={args.model})", flush=True)
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        srv.server_close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
