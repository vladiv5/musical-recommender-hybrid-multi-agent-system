# Real Spotify Dataset (`dataset.csv`)

Place the Kaggle Spotify Tracks dataset (`maharshipandya/spotify-tracks-dataset`) as `dataset.csv` in this directory (`track_id, artists, album_name, track_name, popularity, duration_ms, explicit, danceability, energy, ..., valence, tempo, track_genre`).

Ingest it into SQLite (`data/spotify.db`) with:

```powershell
cd d:\licenta\mockup
.venv\Scripts\python.exe scripts\ingest_kaggle.py
```
