# Serviço de UTILIZADORES: registo, login, perfis e pesquisa de utilizadores.
import os
import sqlite3
from datetime import datetime, timezone

from fastapi import Depends, FastAPI, HTTPException
from pydantic import BaseModel, Field

from .db import get_db, init_db
from .security import CurrentUser, create_token, current_user, hash_password, verify_password

app = FastAPI(title="Drunker · Utilizadores", root_path=os.getenv("ROOT_PATH", ""))
init_db()


# ---------- modelos (o "formato" do JSON que entra e sai) ----------
class RegisterIn(BaseModel):
    username: str = Field(min_length=3, max_length=20, pattern=r"^[A-Za-z0-9_]+$")
    password: str = Field(min_length=6, max_length=100)
    description: str = Field(default="", max_length=300)
    interests: list[str] = []


class LoginIn(BaseModel):
    username: str
    password: str


class ProfileUpdateIn(BaseModel):
    description: str = Field(max_length=300)
    interests: list[str]


class UserOut(BaseModel):
    id: int
    username: str
    description: str
    interests: list[str]
    created_at: str


class AuthOut(BaseModel):
    token: str
    user: UserOut


# ---------- funções auxiliares ----------
def row_to_user(row: sqlite3.Row) -> UserOut:
    interests = [i for i in row["interests"].split(",") if i]
    return UserOut(
        id=row["id"],
        username=row["username"],
        description=row["description"],
        interests=interests,
        created_at=row["created_at"],
    )


def find_user(db: sqlite3.Connection, user_id: int) -> sqlite3.Row:
    row = db.execute("SELECT * FROM users WHERE id = ?", (user_id,)).fetchone()
    if row is None:
        raise HTTPException(status_code=404, detail="Utilizador não encontrado")
    return row


# ---------- rotas ----------
@app.get("/health")
def health():
    return {"status": "ok", "service": "users"}


@app.post("/register", response_model=AuthOut, status_code=201)
def register(body: RegisterIn, db: sqlite3.Connection = Depends(get_db)):
    exists = db.execute(
        "SELECT id FROM users WHERE lower(username) = lower(?)", (body.username,)
    ).fetchone()
    if exists:
        raise HTTPException(status_code=409, detail="Esse nome de utilizador já existe")
    now = datetime.now(timezone.utc).isoformat()
    cursor = db.execute(
        "INSERT INTO users (username, password_hash, description, interests, created_at) "
        "VALUES (?, ?, ?, ?, ?)",
        (body.username, hash_password(body.password), body.description,
         ",".join(body.interests), now),
    )
    db.commit()
    user = row_to_user(find_user(db, cursor.lastrowid))
    return AuthOut(token=create_token(user.id, user.username), user=user)


@app.post("/login", response_model=AuthOut)
def login(body: LoginIn, db: sqlite3.Connection = Depends(get_db)):
    row = db.execute(
        "SELECT * FROM users WHERE lower(username) = lower(?)", (body.username,)
    ).fetchone()
    if row is None or not verify_password(body.password, row["password_hash"]):
        raise HTTPException(status_code=401, detail="Utilizador ou palavra-passe errados")
    user = row_to_user(row)
    return AuthOut(token=create_token(user.id, user.username), user=user)


@app.get("/me", response_model=UserOut)
def me(user: CurrentUser = Depends(current_user), db: sqlite3.Connection = Depends(get_db)):
    return row_to_user(find_user(db, user.id))


@app.put("/me", response_model=UserOut)
def update_me(body: ProfileUpdateIn, user: CurrentUser = Depends(current_user),
              db: sqlite3.Connection = Depends(get_db)):
    db.execute(
        "UPDATE users SET description = ?, interests = ? WHERE id = ?",
        (body.description, ",".join(body.interests), user.id),
    )
    db.commit()
    return row_to_user(find_user(db, user.id))


@app.get("/users", response_model=list[UserOut])
def search_users(q: str = "", db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute(
        "SELECT * FROM users WHERE username LIKE ? ORDER BY username LIMIT 50",
        (f"%{q}%",),
    ).fetchall()
    return [row_to_user(r) for r in rows]


@app.get("/users/{user_id}", response_model=UserOut)
def get_user(user_id: int, db: sqlite3.Connection = Depends(get_db)):
    return row_to_user(find_user(db, user_id))
