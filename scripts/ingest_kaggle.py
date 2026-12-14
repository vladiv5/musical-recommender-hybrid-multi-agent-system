"""Minimal ingestion of Kaggle Spotify dataset.csv (114k tracks) into local SQLite."""

from __future__ import annotations

import argparse
import csv
import sqlite3
import sys
from pathlib import Path

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")


def ingest(csv_path: Path, db_path: Path) -> int:
    if not csv_path.exists():
        raise FileNotFoundError(f"Lipsește fișierul `{csv_path}`.")

    db_path.parent.mkdir(parents=True, exist_ok=True)
    if db_path.exists():
        db_path.unlink()

    conn = sqlite3.connect(str(db_path))
    conn.execute("PRAGMA journal_mode = OFF;")
    conn.execute("PRAGMA synchronous = OFF;")
    conn.execute(
        """
        CREATE TABLE tracks (
            id TEXT PRIMARY KEY,
            title TEXT NOT NULL,
            artist TEXT NOT NULL,
            genre TEXT NOT NULL,
            duration_sec INTEGER NOT NULL,
            bpm INTEGER NOT NULL,
            energy REAL NOT NULL,
            valence REAL NOT NULL,
            danceability REAL NOT NULL,
            popularity INTEGER NOT NULL,
            explicit INTEGER NOT NULL
        );
        """
    )

    batch: list[tuple] = []
    genres_seen: set[str] = set()

    with csv_path.open("r", encoding="utf-8-sig", errors="replace", newline="") as f:
        for row in csv.DictReader(f):
            tid = (row.get("track_id") or "").strip()
            title = (row.get("track_name") or "").strip()
            artist = (row.get("artists") or "").replace(";", ", ").strip()
            genre = (row.get("track_genre") or "").strip().lower()
            dur_sec = round(float(row.get("duration_ms") or 0) / 1000.0)
            bpm = round(float(row.get("tempo") or 0))
            if not tid or not title or not artist or not genre or dur_sec < 60 or bpm <= 0:
                continue

            energy = max(0.0, min(1.0, float(row.get("energy") or 0.5)))
            valence = max(0.0, min(1.0, float(row.get("valence") or 0.5)))
            danceability = max(0.0, min(1.0, float(row.get("danceability") or 0.5)))
            pop = max(0, min(100, int(float(row.get("popularity") or 0))))
            explicit = 1 if (row.get("explicit") or "").strip().lower() in {"true", "1", "yes"} else 0

            genres_seen.add(genre)
            batch.append((tid, title, artist, genre, dur_sec, bpm, round(energy, 3), round(valence, 3), round(danceability, 3), pop, explicit))
            if len(batch) >= 10000:
                conn.executemany("INSERT OR IGNORE INTO tracks VALUES (?,?,?,?,?,?,?,?,?,?,?)", batch)
                batch.clear()

    if batch:
        conn.executemany("INSERT OR IGNORE INTO tracks VALUES (?,?,?,?,?,?,?,?,?,?,?)", batch)

    conn.execute("CREATE INDEX idx_genre_pop ON tracks(genre, popularity);")
    conn.execute("CREATE INDEX idx_audio ON tracks(energy, valence, danceability);")
    conn.commit()
    total = conn.execute("SELECT COUNT(*) FROM tracks").fetchone()[0]
    conn.close()
    print(f"Importate {total:,} piese reale unice ({len(genres_seen)} genuri) în {db_path}")
    return total


def main() -> int:
    root = Path(__file__).resolve().parent.parent
    p = argparse.ArgumentParser()
    p.add_argument("--csv", type=Path, default=root / "data" / "raw" / "dataset.csv")
    p.add_argument("--db", type=Path, default=root / "data" / "spotify.db")
    args = p.parse_args()
    try:
        ingest(args.csv, args.db)
        return 0
    except FileNotFoundError as exc:
        print(f"EROARE: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
