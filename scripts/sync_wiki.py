#!/usr/bin/env python3
"""
Polite MediaWiki API fetcher & SQLite FTS5 indexer for https://hypixelskyblock.minecraft.wiki/
Usage:
  python3 scripts/sync_wiki.py sync
  python3 scripts/sync_wiki.py search "Bazaar"
  python3 scripts/sync_wiki.py get "Hyperion"
"""

import json
import os
import sqlite3
import sys
import time
import urllib.parse
import urllib.request
from pathlib import Path

API_URL = "https://hypixelskyblock.minecraft.wiki/api.php"
USER_AGENT = "SkylineWikiResearch/0.1 (offline mod-dev reference)"
DB_PATH = Path(__file__).resolve().parent.parent / "memory" / "wiki" / "skyblock_wiki.db"


def init_db(conn: sqlite3.Connection) -> None:
    conn.execute("PRAGMA journal_mode=WAL;")
    conn.execute(
        """
        CREATE TABLE IF NOT EXISTS pages (
            pageid INTEGER PRIMARY KEY,
            title TEXT NOT NULL UNIQUE,
            content TEXT NOT NULL,
            updated_at TEXT NOT NULL DEFAULT (datetime('now'))
        );
        """
    )
    conn.execute(
        """
        CREATE VIRTUAL TABLE IF NOT EXISTS pages_fts USING fts5(
            title, content, content='pages', content_rowid='pageid'
        );
        """
    )
    conn.execute(
        """
        CREATE TRIGGER IF NOT EXISTS pages_ai AFTER INSERT ON pages BEGIN
            INSERT INTO pages_fts(rowid, title, content) VALUES (new.pageid, new.title, new.content);
        END;
        """
    )
    conn.execute(
        """
        CREATE TRIGGER IF NOT EXISTS pages_au AFTER UPDATE ON pages BEGIN
            INSERT INTO pages_fts(pages_fts, rowid, title, content) VALUES('delete', old.pageid, old.title, old.content);
            INSERT INTO pages_fts(rowid, title, content) VALUES (new.pageid, new.title, new.content);
        END;
        """
    )
    conn.commit()


def fetch_json(params: dict) -> dict:
    qs = urllib.parse.urlencode(params)
    req = urllib.request.Request(f"{API_URL}?{qs}", headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(req, timeout=20) as resp:
        return json.loads(resp.read().decode("utf-8"))


def sync_all() -> None:
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(DB_PATH)
    init_db(conn)

    params = {
        "action": "query",
        "generator": "allpages",
        "gapnamespace": "0",
        "gapfilterredir": "nonredirects",
        "gaplimit": "50",
        "prop": "revisions",
        "rvprop": "content",
        "rvslots": "main",
        "format": "json",
        "formatversion": "2",
    }

    total_saved = 0
    batch_num = 0

    while True:
        data = fetch_json(params)
        pages = data.get("query", {}).get("pages", [])
        with conn:
            for p in pages:
                pageid = p.get("pageid")
                title = p.get("title")
                revs = p.get("revisions", [])
                if not pageid or not title or not revs:
                    continue
                content = revs[0].get("slots", {}).get("main", {}).get("content", "")
                conn.execute(
                    """
                    INSERT INTO pages(pageid, title, content) VALUES(?, ?, ?)
                    ON CONFLICT(pageid) DO UPDATE SET title=excluded.title, content=excluded.content, updated_at=datetime('now')
                    """,
                    (pageid, title, content),
                )
                total_saved += 1

        batch_num += 1
        if batch_num % 20 == 0:
            print(f"Synced {total_saved} articles ({batch_num} batches)...", flush=True)

        cont = data.get("continue")
        if not cont:
            break
        params.update(cont)
        time.sleep(0.35)

    conn.close()
    size_mb = DB_PATH.stat().st_size / (1024 * 1024)
    print(f"DONE: {total_saved} articles saved to {DB_PATH} ({size_mb:.2f} MB)")


def search(query: str, limit: int = 10) -> None:
    conn = sqlite3.connect(DB_PATH)
    rows = conn.execute(
        """
        SELECT p.title, snippet(pages_fts, 1, '[', ']', '...', 24)
        FROM pages_fts
        JOIN pages p ON p.pageid = pages_fts.rowid
        WHERE pages_fts MATCH ?
        ORDER BY rank
        LIMIT ?
        """,
        (query, limit),
    ).fetchall()
    conn.close()
    for title, snip in rows:
        print(f"- {title}: {snip}")


def get_page(title: str) -> None:
    conn = sqlite3.connect(DB_PATH)
    row = conn.execute("SELECT title, content FROM pages WHERE lower(title) = lower(?)", (title,)).fetchone()
    conn.close()
    if not row:
        print(f"Not found: {title}")
    else:
        print(f"# {row[0]}\n\n{row[1][:4000]}")


if __name__ == "__main__":
    cmd = sys.argv[1] if len(sys.argv) > 1 else "sync"
    if cmd == "sync":
        sync_all()
    elif cmd == "search" and len(sys.argv) > 2:
        search(" ".join(sys.argv[2:]))
    elif cmd == "get" and len(sys.argv) > 2:
        get_page(" ".join(sys.argv[2:]))
    else:
        print(__doc__)
