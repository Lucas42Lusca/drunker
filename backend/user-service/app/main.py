import os
import sqlite3
from datetime import datetime, timezone

from fastapi import Depends, FastAPI, HTTPException
from pydantic import BaseModel, Field

from .db import get_db, init_db
from .security import CurrentUser, create_token, current_user, hash_password, verify_password

app = FastAPI(title="Drunker · Users", root_path=os.getenv("ROOT_PATH", ""))
init_db()


class Register(BaseModel):
    username: str = Field(min_length=2, pattern=r"^[A-Za-z0-9_]+$")
    password: str = Field(min_length=5)
    description: str = Field(default="", max_length=30)


class Login(BaseModel):
    username: str
    password: str


class UpdateProfile(BaseModel):
    description: str = Field(max_length=30)


class UserOut(BaseModel):
    id: int
    username: str
    description: str
    date: str


class LoginOut(BaseModel):
    token: str
    user: UserOut


@app.get("/health")
def health():
    return {"status": "ok", "service": "users"}


@app.post("/register", response_model=LoginOut, status_code=201)
def register(body: Register, db: sqlite3.Connection = Depends(get_db)):
    exists = db.execute(
        "SELECT * FROM users WHERE lower(username) = lower(?)",
        (body.username,),
    ).fetchone()
    if exists is not None:
        raise HTTPException(status_code=409, detail="User exists")

    now = datetime.now(timezone.utc).isoformat()
    password_hash = hash_password(body.password)
    add = db.execute(
        "INSERT INTO users (username, password, description, date) VALUES (?, ?, ?, ?)",
        (body.username, password_hash, body.description, now),
    )
    db.commit()
    user = row_user(find_user(db, add.lastrowid))
    token = create_token(user.id, user.username)
    return LoginOut(token=token, user=user)


@app.post("/login", response_model=LoginOut)
def login(body: Login, db: sqlite3.Connection = Depends(get_db)):
    row = db.execute(
        "SELECT * FROM users WHERE lower(username) = lower(?)",
        (body.username,),
    ).fetchone()
    if row is None or not verify_password(body.password, row["password"]):
        raise HTTPException(status_code=401, detail="User or password is wrong")

    user = row_user(row)
    token = create_token(user.id, user.username)
    return LoginOut(token=token, user=user)


@app.get("/users", response_model=list[UserOut])
def get_users(q: str = "", db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute(
        "SELECT * FROM users WHERE username LIKE ? ORDER BY username LIMIT 40",
        (f"%{q}%",),
    ).fetchall()
    return [row_user(r) for r in rows]


@app.get("/users/{id}", response_model=UserOut)
def get_user(id: int, db: sqlite3.Connection = Depends(get_db)):
    return row_user(find_user(db, id))


@app.put("/users/{id}/profile", response_model=UserOut)
def update_profile(
        id: int,
        body: UpdateProfile,
        user: CurrentUser = Depends(current_user),
        db: sqlite3.Connection = Depends(get_db),
):
    find_user(db, id)
    if user.id != id:
        raise HTTPException(status_code=403, detail="Cannot edit another user's profile")

    db.execute(
        "UPDATE users SET description = ? WHERE id = ?",
        (body.description, id),
    )
    db.commit()
    return row_user(find_user(db, id))


def row_user(row: sqlite3.Row) -> UserOut:
    return UserOut( id=row["id"],username=row["username"],description=row["description"],
        date=row["date"],
    )


def find_user(db: sqlite3.Connection, id: int) -> sqlite3.Row:
    row = db.execute("SELECT * FROM users WHERE id = ?", (id,)).fetchone()
    if row is None:
        raise HTTPException(status_code=404, detail="User not found")
    return row