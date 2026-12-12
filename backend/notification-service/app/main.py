# Serviço de NOTIFICAÇÕES: guarda os avisos de cada utilizador.
# Os outros serviços criam avisos pelas rotas /internal; a app lê-os pelas rotas normais.
import logging
import os
import sqlite3
from datetime import datetime, timezone

import httpx
from fastapi import Depends, FastAPI
from pydantic import BaseModel

from .db import get_db, init_db
from .security import CurrentUser, INTERNAL_KEY, current_user, internal_only

app = FastAPI(title="Drunker · Notificações", root_path=os.getenv("ROOT_PATH", ""))
init_db()

SOCIAL_URL = os.getenv("SOCIAL_URL", "http://localhost:8003")
log = logging.getLogger("notifications")


def now_iso() -> str:
    return datetime.now(timezone.utc).isoformat()


# ---------- modelos ----------
class NotifyIn(BaseModel):
    user_id: int
    type: str                       # FOLLOW, COMMENT, RATING, MESSAGE, SHARE, NEW_CONTENT
    title: str
    body: str
    content_id: int | None = None
    from_user_id: int | None = None
    from_username: str | None = None


class NewContentIn(BaseModel):
    author_id: int
    author_name: str
    content_id: int
    title: str


class NotificationOut(BaseModel):
    id: int
    type: str
    title: str
    body: str
    content_id: int | None
    from_user_id: int | None
    from_username: str | None
    read: bool
    created_at: str


def insert(db: sqlite3.Connection, n: NotifyIn) -> None:
    db.execute(
        "INSERT INTO notifications (user_id, type, title, body, content_id, from_user_id, "
        "from_username, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
        (n.user_id, n.type, n.title, n.body, n.content_id, n.from_user_id, n.from_username,
         now_iso()),
    )


@app.get("/health")
def health():
    return {"status": "ok", "service": "notifications"}


# ---------- rotas internas (chamadas por outros serviços) ----------
@app.post("/internal/notify", status_code=204, dependencies=[Depends(internal_only)])
def notify(body: NotifyIn, db: sqlite3.Connection = Depends(get_db)):
    insert(db, body)
    db.commit()


@app.post("/internal/new-content", dependencies=[Depends(internal_only)])
def new_content(body: NewContentIn, db: sqlite3.Connection = Depends(get_db)):
    """Avisa todos os seguidores do autor. Pergunta ao serviço social quem são."""
    try:
        response = httpx.get(f"{SOCIAL_URL}/internal/followers/{body.author_id}",
                             headers={"X-Internal-Key": INTERNAL_KEY}, timeout=2.0)
        response.raise_for_status()
        follower_ids: list[int] = response.json()
    except httpx.HTTPError as error:
        log.warning("Serviço social indisponível, ninguém foi avisado: %s", error)
        return {"notified": 0}
    for follower_id in follower_ids:
        insert(db, NotifyIn(user_id=follower_id, type="NEW_CONTENT", title="Novo conteúdo",
                            body=f"{body.author_name} publicou \"{body.title}\"",
                            content_id=body.content_id, from_user_id=body.author_id,
                            from_username=body.author_name))
    db.commit()
    return {"notified": len(follower_ids)}


# ---------- rotas para a app ----------
@app.get("/notifications", response_model=list[NotificationOut])
def my_notifications(after_id: int = 0, user: CurrentUser = Depends(current_user),
                     db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute(
        "SELECT * FROM notifications WHERE user_id = ? AND id > ? ORDER BY id DESC LIMIT 100",
        (user.id, after_id)).fetchall()
    return [NotificationOut(**{k: r[k] for k in r.keys() if k != "user_id"}) for r in rows]


@app.get("/notifications/unread-count")
def unread_count(user: CurrentUser = Depends(current_user), db: sqlite3.Connection = Depends(get_db)):
    n = db.execute("SELECT COUNT(*) FROM notifications WHERE user_id = ? AND read = 0",
                   (user.id,)).fetchone()[0]
    return {"unread": n}


@app.post("/notifications/read-all", status_code=204)
def read_all(user: CurrentUser = Depends(current_user), db: sqlite3.Connection = Depends(get_db)):
    db.execute("UPDATE notifications SET read = 1 WHERE user_id = ?", (user.id,))
    db.commit()
