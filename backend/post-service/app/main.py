import io
import os
import sqlite3
import uuid
from datetime import datetime, timezone
from typing import Literal

from fastapi import BackgroundTasks, Depends, FastAPI, File, Form, HTTPException, Query, UploadFile
from fastapi.responses import FileResponse
from PIL import Image, ImageOps
from pydantic import BaseModel, Field

from .db import get_db, init_db
from .notification import announce_new_content, notify_user
from .security import CurrentUser, current_user, optional_user

app = FastAPI(title="Drunker · Post", root_path=os.getenv("ROOT_PATH", ""))
init_db()

MEDIA_DIR = os.getenv("MEDIA_DIR", "data/media")
os.makedirs(MEDIA_DIR, exist_ok=True)

TAGS = ["Beer", "Wine", "Vodka", "Rum", "Tequila"]
ORIGINS = ["CAMERA", "GALLERY"]
MAX_UPLOAD_BYTES = 10 * 1024 * 1024


# ------------------ Models ------------------

class PostOut(BaseModel):
    id: int
    user_id: int
    user_name: str
    tag: str
    description: str
    origin: str
    image: str
    thumb: str
    latitude: float | None = None
    longitude: float | None = None
    tilt: float | None = None
    view: int
    date: str
    avg_rating: float = 0.0
    rating_count: int = 0
    comment_count: int = 0
    my_rating: int | None = None


class CommentIn(BaseModel):
    text: str = Field(min_length=1, max_length=300)


class CommentOut(BaseModel):
    id: int
    post_id: int
    user_id: int
    user_name: str
    text: str
    date: str


class RatingIn(BaseModel):
    rate: int = Field(ge=1, le=5)


# ------------------ SQL------------------

BASE_SELECT = """
    SELECT
        p.*,
        (SELECT COUNT(*) FROM comments c WHERE c.post_id = p.id) AS comment_count,
        (SELECT COUNT(*) FROM rating r WHERE r.post_id = p.id) AS rating_count,
        (SELECT COALESCE(AVG(rate), 0) FROM rating r WHERE r.post_id = p.id) AS avg_rating
    FROM posts p
"""

SORTS = {
    "recent": "p.date DESC, p.id DESC",
    "rating": "avg_rating DESC, rating_count DESC, p.id DESC",
    "views": "p.view DESC, p.id DESC",
    "interactions": "(comment_count + rating_count) DESC, p.id DESC",
    "popular": "(p.view + 2 * (comment_count + rating_count) + 4 * avg_rating) DESC, p.id DESC",
}


def now_iso() -> str:
    return datetime.now(timezone.utc).isoformat()


def my_rating_of(db: sqlite3.Connection, post_id: int, user_id: int | None) -> int | None:
    if user_id is None:
        return None
    row = db.execute(
        "SELECT rate FROM rating WHERE post_id = ? AND user_id = ?",
        (post_id, user_id),
    ).fetchone()
    return row["rate"] if row else None


def to_out(row: sqlite3.Row, my_rating: int | None = None) -> PostOut:
    data = dict(row)
    data["avg_rating"] = round(float(data.get("avg_rating") or 0.0), 1)
    data["rating_count"] = int(data.get("rating_count") or 0)
    data["comment_count"] = int(data.get("comment_count") or 0)
    data["my_rating"] = my_rating
    return PostOut(**data)


def load_post(db: sqlite3.Connection, post_id: int) -> sqlite3.Row:
    row = db.execute(BASE_SELECT + " WHERE p.id = ?", (post_id,)).fetchone()
    if row is None:
        raise HTTPException(status_code=404, detail="Post not found")
    return row


# ------------------ Routes ------------------

@app.get("/health")
def health():
    return {"status": "ok", "service": "posts"}


@app.get("/tags", response_model=list[str])
def tags():
    return TAGS


@app.get("/media/{file_name}")
def media(file_name: str):
    safe_name = os.path.basename(file_name)
    path = os.path.join(MEDIA_DIR, safe_name)
    if not os.path.isfile(path):
        raise HTTPException(status_code=404, detail="File not found")
    return FileResponse(path, media_type="image/jpeg")


@app.get("/posts", response_model=list[PostOut])
def post_list(
        q: str = "",
        tag: str | None = None,
        user_id: int | None = None,
        sort: Literal["recent", "rating", "views", "interactions", "popular"] = "recent",
        limit: int = Query(default=30, ge=1, le=100),
        offset: int = Query(default=0, ge=0),
        db: sqlite3.Connection = Depends(get_db),
):
    conditions = []
    params: list = []

    if q:
        conditions.append("(p.description LIKE ? OR p.tag LIKE ? OR p.user_name LIKE ?)")
        params.extend([f"%{q}%", f"%{q}%", f"%{q}%"])
    if tag:
        conditions.append("p.tag = ?")
        params.append(tag)
    if user_id is not None:
        conditions.append("p.user_id = ?")
        params.append(user_id)

    sql = BASE_SELECT
    if conditions:
        sql += " WHERE " + " AND ".join(conditions)
    sql += f" ORDER BY {SORTS[sort]} LIMIT ? OFFSET ?"
    params.extend([limit, offset])
    rows = db.execute(sql, params).fetchall()
    return [to_out(r, my_rating_of(db, r["id"], user_id)) for r in rows]


@app.get("/posts/{id}", response_model=PostOut)
def get_post(id: int,user: CurrentUser | None = Depends(optional_user),
        db: sqlite3.Connection = Depends(get_db),):
    row = load_post(db, id)
    uid = user.id if user else None
    return to_out(row, my_rating_of(db, id, uid))


@app.post("/posts/{id}/view")
def add_view(id: int, db: sqlite3.Connection = Depends(get_db)):
    load_post(db, id)
    db.execute("UPDATE posts SET view = view + 1 WHERE id = ?", (id,))
    db.commit()
    updated = load_post(db, id)
    return {"view": updated["view"]}


@app.post("/posts", response_model=PostOut, status_code=201)
def create_post(background: BackgroundTasks, description: str = Form(default="", max_length=1000),
        tag: str = Form(...), origin: str = Form(...), latitude: float | None = Form(default=None),
        longitude: float | None = Form(default=None),tilt: float | None = Form(default=None),
        image: UploadFile = File(...),user: CurrentUser = Depends(current_user),
        db: sqlite3.Connection = Depends(get_db),):
    if tag not in TAGS:
        raise HTTPException(status_code=400, detail="Invalid tag")
    if origin not in ORIGINS:
        raise HTTPException(status_code=400, detail="Invalid origin")
    data = image.file.read()
    if len(data) > MAX_UPLOAD_BYTES:
        raise HTTPException(status_code=413, detail="Image is too big")
    try:
        picture = ImageOps.exif_transpose(Image.open(io.BytesIO(data))).convert("RGB")
    except Exception:
        raise HTTPException(status_code=400, detail="Invalid image")

    name = uuid.uuid4().hex
    image_path = f"media/{name}.jpg"
    thumb_path = f"media/{name}_t.jpg"
    full_img = picture.copy()
    full_img.thumbnail((1600, 1600))
    full_img.save(os.path.join(MEDIA_DIR, f"{name}.jpg"), "JPEG", quality=85)
    thumb_img = picture.copy()
    thumb_img.thumbnail((400, 400))
    thumb_img.save(os.path.join(MEDIA_DIR, f"{name}_t.jpg"), "JPEG", quality=75)

    date = now_iso()
    cursor = db.execute(
        """
        INSERT INTO posts (
            user_id, user_name, tag, description, origin,
            image, thumb, latitude, longitude, tilt, view, date
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?)
        """,
        (
            user.id, user.username, tag, description, origin, image_path, thumb_path,
            latitude, longitude, tilt, date,
        ),
    )
    db.commit()
    new_id = cursor.lastrowid
    background.add_task(announce_new_content, user.id, user.username, new_id, description or tag)
    return to_out(load_post(db, new_id), None)


@app.delete("/posts/{id}", status_code=204)
def delete_post(
        id: int, user: CurrentUser = Depends(current_user),
        db: sqlite3.Connection = Depends(get_db),):
    row = load_post(db, id)
    if row["user_id"] != user.id:
        raise HTTPException(status_code=403, detail="Only author can delete")
    db.execute("DELETE FROM posts WHERE id = ?", (id,))
    db.commit()
    for rel_path in (row["image"], row["thumb"]):
        file_path = os.path.join(MEDIA_DIR, os.path.basename(rel_path))
        if os.path.exists(file_path):
            os.remove(file_path)


@app.get("/posts/{id}/comments", response_model=list[CommentOut])
def list_comments(id: int, db: sqlite3.Connection = Depends(get_db)):
    load_post(db, id)
    rows = db.execute(
        "SELECT * FROM comments WHERE post_id = ? ORDER BY id ASC",
        (id,),
    ).fetchall()
    return [CommentOut(**dict(r)) for r in rows]


@app.post("/posts/{id}/comments", response_model=CommentOut, status_code=201)
def add_comment(
        id: int,
        body: CommentIn,
        background: BackgroundTasks,
        user: CurrentUser = Depends(current_user),
        db: sqlite3.Connection = Depends(get_db),
):
    post = load_post(db, id)
    date = now_iso()

    cursor = db.execute(
        """
        INSERT INTO comments (post_id, user_id, user_name, text, date)
        VALUES (?, ?, ?, ?, ?)
        """,
        (id, user.id, user.username, body.text, date),
    )
    db.commit()

    if post["user_id"] != user.id:
        background.add_task(
            notify_user,
            post["user_id"],
            "COMMENT",
            "New comment",
            f"{user.username} commented on post #{id}",
            id,
            user.id,
            user.username,
        )

    row = db.execute("SELECT * FROM comments WHERE id = ?", (cursor.lastrowid,)).fetchone()
    return CommentOut(**dict(row))


@app.put("/posts/{id}/rating", response_model=PostOut)
def rate_post(id: int, body: RatingIn, background: BackgroundTasks,
        user: CurrentUser = Depends(current_user), db: sqlite3.Connection = Depends(get_db),):
    post = load_post(db, id)
    date = now_iso()

    db.execute(
        """
        INSERT INTO rating (post_id, user_id, rate, date)
        VALUES (?, ?, ?, ?)
        ON CONFLICT (post_id, user_id)
        DO UPDATE SET rate = excluded.rate, date = excluded.date
        """,
        (id, user.id, body.rate, date),
    )
    db.commit()
    if post["user_id"] != user.id:
        background.add_task(
            notify_user,
            post["user_id"],
            "RATING",
            "New rating",
            f"{user.username} gave {body.rate}★ to post #{id}",
            id,
            user.id,
            user.username,
        )

    return to_out(load_post(db, id), body.rate)

@app.get("/stats/self", response_model=StatusOut)
def my_stats(user_id: int, db: sqlite3.Connection = Depends(get_db)):
    return 1
