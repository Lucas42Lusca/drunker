import os
import sqlite3

DB_PATH = os.getenv("DB_PATH", "data/users.db")

BASE = """
CREATE TABLE IF NOT EXISTS users(
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password TEXT NOT NULL,
    description TEXT,
    date TEXT NOT NULL
);
"""


def connect() -> sqlite3.Connection:
    folder = os.path.dirname(DB_PATH)
    if folder:
        os.makedirs(folder,exist_ok = True)
    con = sqlite3.connect(DB_PATH,check_same_thread = False)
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