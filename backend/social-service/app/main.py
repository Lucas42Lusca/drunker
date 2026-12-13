# Serviço SOCIAL: seguir utilizadores, mensagens, partilhas e listas de favoritos.
import os
import sqlite3
from datetime import datetime, timezone

from fastapi import BackgroundTasks, Depends, FastAPI, HTTPException
from pydantic import BaseModel, Field

from .db import get_db, init_db
from .notifier import notify_user
from .security import CurrentUser, current_user, internal_only, optional_user

app = FastAPI(title="Drunker · Social", root_path=os.getenv("ROOT_PATH", ""))
init_db()


def now_iso() -> str:
    return datetime.now(timezone.utc).isoformat()


# ---------- modelos ----------
class FollowIn(BaseModel):
    username: str                      # nome de quem vou seguir (guardamos uma cópia)


class FollowStats(BaseModel):
    followers: int
    following: int
    i_follow: bool


class PersonOut(BaseModel):
    id: int
    username: str


class MessageIn(BaseModel):
    to_id: int
    to_name: str
    text: str = Field(min_length=1, max_length=1000)


class MessageOut(BaseModel):
    id: int
    from_id: int
    from_name: str
    to_id: int
    to_name: str
    text: str
    read: bool
    created_at: str


class ConversationOut(BaseModel):
    other_id: int
    other_name: str
    last_text: str
    last_at: str
    unread: int


class ShareIn(BaseModel):
    content_id: int
    content_title: str
    to_id: int
    to_name: str
    note: str = Field(default="", max_length=300)


class ShareOut(BaseModel):
    id: int
    content_id: int
    content_title: str
    from_id: int
    from_name: str
    to_id: int
    to_name: str
    note: str
    created_at: str


class ListIn(BaseModel):
    name: str = Field(min_length=1, max_length=40)


class ListOut(BaseModel):
    id: int
    name: str
    item_count: int
    created_at: str


class ListItemIn(BaseModel):
    content_id: int
    content_title: str
    content_thumb: str


class ListItemOut(BaseModel):
    content_id: int
    content_title: str
    content_thumb: str
    added_at: str


@app.get("/health")
def health():
    return {"status": "ok", "service": "social"}


# ---------- seguir ----------
@app.post("/follow/{user_id}", status_code=204)
def follow(user_id: int, body: FollowIn, background: BackgroundTasks,
           user: CurrentUser = Depends(current_user), db: sqlite3.Connection = Depends(get_db)):
    if user_id == user.id:
        raise HTTPException(status_code=400, detail="Não se pode seguir a si próprio")
    cursor = db.execute(
        "INSERT OR IGNORE INTO follows (follower_id, follower_name, followee_id, followee_name, "
        "created_at) VALUES (?, ?, ?, ?, ?)",
        (user.id, user.username, user_id, body.username, now_iso()),
    )
    db.commit()
    if cursor.rowcount == 1:          # só avisa se for um "seguir" novo
        background.add_task(notify_user, user_id, "FOLLOW", "Novo seguidor",
                            f"{user.username} começou a seguir-te", None, user.id, user.username)


@app.delete("/follow/{user_id}", status_code=204)
def unfollow(user_id: int, user: CurrentUser = Depends(current_user),
             db: sqlite3.Connection = Depends(get_db)):
    db.execute("DELETE FROM follows WHERE follower_id = ? AND followee_id = ?", (user.id, user_id))
    db.commit()


@app.get("/users/{user_id}/follow-stats", response_model=FollowStats)
def follow_stats(user_id: int, viewer: CurrentUser | None = Depends(optional_user),
                 db: sqlite3.Connection = Depends(get_db)):
    followers = db.execute("SELECT COUNT(*) FROM follows WHERE followee_id = ?", (user_id,)).fetchone()[0]
    following = db.execute("SELECT COUNT(*) FROM follows WHERE follower_id = ?", (user_id,)).fetchone()[0]
    i_follow = False
    if viewer is not None:
        i_follow = db.execute(
            "SELECT 1 FROM follows WHERE follower_id = ? AND followee_id = ?", (viewer.id, user_id)
        ).fetchone() is not None
    return FollowStats(followers=followers, following=following, i_follow=i_follow)


@app.get("/users/{user_id}/followers", response_model=list[PersonOut])
def followers_of(user_id: int, db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute(
        "SELECT follower_id AS id, follower_name AS username FROM follows WHERE followee_id = ? "
        "ORDER BY created_at DESC", (user_id,)).fetchall()
    return [PersonOut(**dict(r)) for r in rows]


@app.get("/users/{user_id}/following", response_model=list[PersonOut])
def following_of(user_id: int, db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute(
        "SELECT followee_id AS id, followee_name AS username FROM follows WHERE follower_id = ? "
        "ORDER BY created_at DESC", (user_id,)).fetchall()
    return [PersonOut(**dict(r)) for r in rows]


@app.get("/internal/followers/{user_id}", response_model=list[int],
         dependencies=[Depends(internal_only)])
def follower_ids(user_id: int, db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute("SELECT follower_id FROM follows WHERE followee_id = ?", (user_id,)).fetchall()
    return [r[0] for r in rows]


# ---------- mensagens ----------
@app.post("/messages", response_model=MessageOut, status_code=201)
def send_message(body: MessageIn, background: BackgroundTasks,
                 user: CurrentUser = Depends(current_user),
                 db: sqlite3.Connection = Depends(get_db)):
    if body.to_id == user.id:
        raise HTTPException(status_code=400, detail="Não pode enviar mensagens a si próprio")
    cursor = db.execute(
        "INSERT INTO messages (from_id, from_name, to_id, to_name, text, created_at) "
        "VALUES (?, ?, ?, ?, ?, ?)",
        (user.id, user.username, body.to_id, body.to_name, body.text, now_iso()),
    )
    db.commit()
    background.add_task(notify_user, body.to_id, "MESSAGE", f"Mensagem de {user.username}",
                        body.text[:80], None, user.id, user.username)
    row = db.execute("SELECT * FROM messages WHERE id = ?", (cursor.lastrowid,)).fetchone()
    return MessageOut(**dict(row))


@app.get("/messages/conversations", response_model=list[ConversationOut])
def conversations(user: CurrentUser = Depends(current_user),
                  db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute(
        "SELECT * FROM messages WHERE from_id = ? OR to_id = ? ORDER BY created_at DESC",
        (user.id, user.id)).fetchall()
    result: dict[int, ConversationOut] = {}
    for m in rows:                         # a mais recente aparece primeiro
        mine = m["from_id"] == user.id
        other_id = m["to_id"] if mine else m["from_id"]
        other_name = m["to_name"] if mine else m["from_name"]
        if other_id not in result:
            result[other_id] = ConversationOut(other_id=other_id, other_name=other_name,
                                               last_text=m["text"], last_at=m["created_at"],
                                               unread=0)
        if not mine and not m["read"]:
            result[other_id].unread += 1
    return list(result.values())


@app.get("/messages/with/{other_id}", response_model=list[MessageOut])
def chat_with(other_id: int, user: CurrentUser = Depends(current_user),
              db: sqlite3.Connection = Depends(get_db)):
    db.execute("UPDATE messages SET read = 1 WHERE from_id = ? AND to_id = ?", (other_id, user.id))
    db.commit()
    rows = db.execute(
        "SELECT * FROM messages WHERE (from_id = ? AND to_id = ?) OR (from_id = ? AND to_id = ?) "
        "ORDER BY created_at ASC", (user.id, other_id, other_id, user.id)).fetchall()
    return [MessageOut(**dict(r)) for r in rows]


# ---------- partilhas ----------
@app.post("/shares", response_model=ShareOut, status_code=201)
def share(body: ShareIn, background: BackgroundTasks, user: CurrentUser = Depends(current_user),
          db: sqlite3.Connection = Depends(get_db)):
    cursor = db.execute(
        "INSERT INTO shares (content_id, content_title, from_id, from_name, to_id, to_name, note, "
        "created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
        (body.content_id, body.content_title, user.id, user.username, body.to_id, body.to_name,
         body.note, now_iso()),
    )
    db.commit()
    background.add_task(notify_user, body.to_id, "SHARE", "Partilharam um conteúdo contigo",
                        f"{user.username} partilhou \"{body.content_title}\"",
                        body.content_id, user.id, user.username)
    row = db.execute("SELECT * FROM shares WHERE id = ?", (cursor.lastrowid,)).fetchone()
    return ShareOut(**dict(row))


@app.get("/shares/received", response_model=list[ShareOut])
def received_shares(user: CurrentUser = Depends(current_user),
                    db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute("SELECT * FROM shares WHERE to_id = ? ORDER BY created_at DESC",
                      (user.id,)).fetchall()
    return [ShareOut(**dict(r)) for r in rows]


# ---------- listas de favoritos ----------
def own_list(db: sqlite3.Connection, list_id: int, user: CurrentUser) -> sqlite3.Row:
    row = db.execute("SELECT * FROM lists WHERE id = ?", (list_id,)).fetchone()
    if row is None or row["owner_id"] != user.id:
        raise HTTPException(status_code=404, detail="Lista não encontrada")
    return row


@app.get("/lists", response_model=list[ListOut])
def my_lists(user: CurrentUser = Depends(current_user), db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute(
        "SELECT l.*, (SELECT COUNT(*) FROM list_items i WHERE i.list_id = l.id) AS item_count "
        "FROM lists l WHERE l.owner_id = ? ORDER BY l.created_at DESC", (user.id,)).fetchall()
    return [ListOut(id=r["id"], name=r["name"], item_count=r["item_count"],
                    created_at=r["created_at"]) for r in rows]


@app.post("/lists", response_model=ListOut, status_code=201)
def create_list(body: ListIn, user: CurrentUser = Depends(current_user),
                db: sqlite3.Connection = Depends(get_db)):
    created = now_iso()
    cursor = db.execute("INSERT INTO lists (owner_id, name, created_at) VALUES (?, ?, ?)",
                        (user.id, body.name, created))
    db.commit()
    return ListOut(id=cursor.lastrowid, name=body.name, item_count=0, created_at=created)


@app.delete("/lists/{list_id}", status_code=204)
def delete_list(list_id: int, user: CurrentUser = Depends(current_user),
                db: sqlite3.Connection = Depends(get_db)):
    own_list(db, list_id, user)
    db.execute("DELETE FROM lists WHERE id = ?", (list_id,))
    db.commit()


@app.get("/lists/{list_id}/items", response_model=list[ListItemOut])
def list_items(list_id: int, user: CurrentUser = Depends(current_user),
               db: sqlite3.Connection = Depends(get_db)):
    own_list(db, list_id, user)
    rows = db.execute("SELECT * FROM list_items WHERE list_id = ? ORDER BY added_at DESC",
                      (list_id,)).fetchall()
    return [ListItemOut(content_id=r["content_id"], content_title=r["content_title"],
                        content_thumb=r["content_thumb"], added_at=r["added_at"]) for r in rows]


@app.post("/lists/{list_id}/items", status_code=204)
def add_to_list(list_id: int, body: ListItemIn, user: CurrentUser = Depends(current_user),
                db: sqlite3.Connection = Depends(get_db)):
    own_list(db, list_id, user)
    db.execute(
        "INSERT OR IGNORE INTO list_items (list_id, content_id, content_title, content_thumb, "
        "added_at) VALUES (?, ?, ?, ?, ?)",
        (list_id, body.content_id, body.content_title, body.content_thumb, now_iso()),
    )
    db.commit()


@app.delete("/lists/{list_id}/items/{content_id}", status_code=204)
def remove_from_list(list_id: int, content_id: int, user: CurrentUser = Depends(current_user),
                     db: sqlite3.Connection = Depends(get_db)):
    own_list(db, list_id, user)
    db.execute("DELETE FROM list_items WHERE list_id = ? AND content_id = ?", (list_id, content_id))
    db.commit()
