# Base de dados do serviço social.
import os
import sqlite3

DB_PATH = os.getenv("DB_PATH", "data/social.db")

SCHEMA = """
CREATE TABLE IF NOT EXISTS follows (
    follower_id   INTEGER NOT NULL,
    follower_name TEXT    NOT NULL,
    followee_id   INTEGER NOT NULL,
    followee_name TEXT    NOT NULL,
    created_at    TEXT    NOT NULL,
    PRIMARY KEY (follower_id, followee_id)
);

CREATE TABLE IF NOT EXISTS messages (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    from_id    INTEGER NOT NULL,
    from_name  TEXT    NOT NULL,
    to_id      INTEGER NOT NULL,
    to_name    TEXT    NOT NULL,
    text       TEXT    NOT NULL,
    read       INTEGER NOT NULL DEFAULT 0,
    created_at TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS shares (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    content_id    INTEGER NOT NULL,
    content_title TEXT    NOT NULL,
    from_id       INTEGER NOT NULL,
    from_name     TEXT    NOT NULL,
    to_id         INTEGER NOT NULL,
    to_name       TEXT    NOT NULL,
    note          TEXT    NOT NULL DEFAULT '',
    created_at    TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS lists (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    owner_id   INTEGER NOT NULL,
    name       TEXT    NOT NULL,
    created_at TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS list_items (
    list_id       INTEGER NOT NULL REFERENCES lists(id) ON DELETE CASCADE,
    content_id    INTEGER NOT NULL,
    content_title TEXT    NOT NULL,
    content_thumb TEXT    NOT NULL,
    added_at      TEXT    NOT NULL,
    PRIMARY KEY (list_id, content_id)
);
"""


def connect() -> sqlite3.Connection:
    folder = os.path.dirname(DB_PATH)
    if folder:
        os.makedirs(folder, exist_ok=True)
    conn = sqlite3.connect(DB_PATH, check_same_thread=False)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    return conn


def init_db() -> None:
    conn = connect()
    conn.executescript(SCHEMA)
    conn.commit()
    conn.close()


def get_db():
    conn = connect()
    try:
        yield conn
    finally:
        conn.close()
