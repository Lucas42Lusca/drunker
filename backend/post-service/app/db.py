import os
import sqlite3

DB_PATH = os.getenv("DB_PATH", "data/posts.db")

BASE = """
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS posts(
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    user_name TEXT NOT NULL,
    tag TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    origin TEXT NOT NULL,
    image TEXT NOT NULL,
    thumb TEXT NOT NULL,
    latitude REAL,
    longitude REAL,
    tilt REAL,
    view INTEGER NOT NULL DEFAULT 0,
    date TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS comments(
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    post_id INTEGER NOT NULL REFERENCES post(id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL,
    user_name TEXT NOT NULL,
    text TEXT NOT NULL DEFAULT '',
    date TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS rating(
    post_id INTEGER NOT NULL REFERENCES post(id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL,
    rate INTEGER NOT NULL CHECK (rate BETWEEN 1 AND 5),
    date TEXT NOT NULL,
    PRIMARY KEY (post_id, user_id)
);
"""


def connect() -> sqlite3.Connection:
    folder = os.path.dirname(DB_PATH)
    if folder:
        os.makedirs(folder, exist_ok=True)
    con = sqlite3.connect(DB_PATH, check_same_thread=False)
    con.execute("PRAGMA foreign_keys = ON;")
    con.row_factory = sqlite3.Row
    return con

def init_db():
    con = connect()
    con.executescript(BASE)
    con.commit()
    con.close()

def get_db():
    con = connect()
    try:
        yield con
    finally:
        con.close()
