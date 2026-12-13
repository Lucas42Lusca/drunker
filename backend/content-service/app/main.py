# Serviço de CONTEÚDOS: publicações (com foto, GPS e inclinação), comentários,
# avaliações, visualizações, pesquisa/ordenação, feed personalizado e estatísticas.
import io
import math
import os
import sqlite3
import uuid
from datetime import datetime, timezone

from fastapi import (BackgroundTasks, Depends, FastAPI, File, Form, HTTPException,
                     Query, UploadFile)
from fastapi.responses import FileResponse
from PIL import Image, ImageOps
from pydantic import BaseModel, Field

from .db import get_db, init_db
from .notifier import announce_new_content, notify_user
from .security import CurrentUser, current_user, optional_user

app = FastAPI(title="Drunker · Conteúdos", root_path=os.getenv("ROOT_PATH", ""))
init_db()

MEDIA_DIR = os.getenv("MEDIA_DIR", "data/media")
os.makedirs(MEDIA_DIR, exist_ok=True)

CATEGORIES = ["Cerveja", "Vinho", "Cocktail", "Destilado", "Sem álcool", "Outro"]
SOURCES = ["CAMERA", "GALLERY"]
MAX_UPLOAD_BYTES = 10 * 1024 * 1024


# ---------- modelos ----------
class ContentOut(BaseModel):
    id: int
    author_id: int
    author_name: str
    title: str
    description: str
    category: str
    source: str
    image_path: str
    thumb_path: str
    latitude: float | None
    longitude: float | None
    tilt: float | None
    views: int
    created_at: str
    avg_rating: float
    rating_count: int
    comment_count: int
    my_rating: int | None = None


class CommentIn(BaseModel):
    text: str = Field(min_length=1, max_length=500)


class CommentOut(BaseModel):
    id: int
    content_id: int
    author_id: int
    author_name: str
    text: str
    created_at: str


class RatingIn(BaseModel):
    stars: int = Field(ge=1, le=5)


class ContentStat(BaseModel):
    id: int
    title: str
    thumb_path: str
    views: int
    comment_count: int
    rating_count: int
    avg_rating: float
    created_at: str


class StatsOut(BaseModel):
    total_contents: int
    total_views: int
    total_comments: int
    total_ratings: int
    avg_rating: float
    histogram: list[int]          # histogram[0] = nº de 1 estrela ... histogram[4] = 5 estrelas
    by_category: dict[str, int]
    contents: list[ContentStat]


# ---------- SQL partilhado ----------
BASE_SELECT = """
SELECT c.*,
  (SELECT COUNT(*) FROM comments m WHERE m.content_id = c.id)            AS comment_count,
  (SELECT COUNT(*) FROM ratings  r WHERE r.content_id = c.id)            AS rating_count,
  (SELECT COALESCE(AVG(stars), 0) FROM ratings r WHERE r.content_id = c.id) AS avg_rating
FROM contents c
"""

SORTS = {
    "recent": "c.created_at DESC",
    "rating": "avg_rating DESC, rating_count DESC",
    "views": "c.views DESC",
    "interactions": "(comment_count + rating_count) DESC",
    "popular": "(c.views + 3 * (comment_count + rating_count) + 5 * avg_rating) DESC",
}


def now_iso() -> str:
    return datetime.now(timezone.utc).isoformat()


def to_out(row: sqlite3.Row, my_rating: int | None = None) -> ContentOut:
    data = dict(row)
    data["avg_rating"] = round(data["avg_rating"], 2)
    return ContentOut(**data, my_rating=my_rating)


def load_content(db: sqlite3.Connection, content_id: int) -> sqlite3.Row:
    row = db.execute(BASE_SELECT + " WHERE c.id = ?", (content_id,)).fetchone()
    if row is None:
        raise HTTPException(status_code=404, detail="Conteúdo não encontrado")
    return row


def my_rating_of(db: sqlite3.Connection, content_id: int, user: CurrentUser | None) -> int | None:
    if user is None:
        return None
    row = db.execute(
        "SELECT stars FROM ratings WHERE content_id = ? AND user_id = ?", (content_id, user.id)
    ).fetchone()
    return row["stars"] if row else None


# ---------- rotas: informação geral ----------
@app.get("/health")
def health():
    return {"status": "ok", "service": "content"}


@app.get("/categories", response_model=list[str])
def categories():
    return CATEGORIES


@app.get("/media/{file_name}")
def media(file_name: str):
    """Devolve uma imagem guardada. basename() impede pedidos como ../../etc/passwd."""
    path = os.path.join(MEDIA_DIR, os.path.basename(file_name))
    if not os.path.isfile(path):
        raise HTTPException(status_code=404, detail="Imagem não encontrada")
    return FileResponse(path, media_type="image/jpeg")


# ---------- rotas: ver e pesquisar ----------
@app.get("/contents", response_model=list[ContentOut])
def list_contents(q: str = "", category: str | None = None, author_id: int | None = None,
                  sort: str = "recent", limit: int = Query(default=30, le=100),
                  offset: int = 0, db: sqlite3.Connection = Depends(get_db)):
    if sort not in SORTS:
        raise HTTPException(status_code=400, detail=f"Ordenação inválida. Use: {list(SORTS)}")
    where, params = [], []
    if q:
        where.append("(c.title LIKE ? OR c.description LIKE ?)")
        params += [f"%{q}%", f"%{q}%"]
    if category:
        where.append("c.category = ?")
        params.append(category)
    if author_id is not None:
        where.append("c.author_id = ?")
        params.append(author_id)
    sql = BASE_SELECT
    if where:
        sql += " WHERE " + " AND ".join(where)
    sql += f" ORDER BY {SORTS[sort]}, c.id DESC LIMIT ? OFFSET ?"
    rows = db.execute(sql, params + [limit, offset]).fetchall()
    return [to_out(r) for r in rows]


@app.get("/feed", response_model=list[ContentOut])
def personal_feed(interests: str = "", following: str = "",
                  user: CurrentUser = Depends(current_user),
                  db: sqlite3.Connection = Depends(get_db)):
    """Feed de quem tem conta: ordenado por uma pontuação pessoal."""
    interest_set = {i for i in interests.split(",") if i}
    following_set = {int(x) for x in following.split(",") if x.isdigit()}
    liked_categories = {
        r["category"] for r in db.execute(
            "SELECT c.category FROM ratings r JOIN contents c ON c.id = r.content_id "
            "WHERE r.user_id = ? AND r.stars >= 4", (user.id,))
    }
    rows = db.execute(
        BASE_SELECT + " WHERE c.author_id != ? ORDER BY c.created_at DESC LIMIT 200", (user.id,)
    ).fetchall()
    now = datetime.now(timezone.utc)

    def score(r: sqlite3.Row) -> float:
        s = 0.0
        if r["category"] in interest_set:
            s += 3
        if r["category"] in liked_categories:
            s += 1.5
        if r["author_id"] in following_set:
            s += 2
        s += r["avg_rating"]
        s += 0.5 * math.log1p(r["views"])
        s += 0.3 * math.log1p(r["comment_count"] + r["rating_count"])
        age_days = (now - datetime.fromisoformat(r["created_at"])).total_seconds() / 86400
        s -= 0.1 * age_days
        return s

    rows.sort(key=score, reverse=True)
    return [to_out(r) for r in rows[:50]]


@app.get("/contents/{content_id}", response_model=ContentOut)
def get_content(content_id: int, user: CurrentUser | None = Depends(optional_user),
                db: sqlite3.Connection = Depends(get_db)):
    return to_out(load_content(db, content_id), my_rating_of(db, content_id, user))


@app.post("/contents/{content_id}/view")
def register_view(content_id: int, db: sqlite3.Connection = Depends(get_db)):
    load_content(db, content_id)
    db.execute("UPDATE contents SET views = views + 1 WHERE id = ?", (content_id,))
    db.commit()
    return {"views": load_content(db, content_id)["views"]}


# ---------- rotas: publicar e apagar ----------
@app.post("/contents", response_model=ContentOut, status_code=201)
def create_content(
    background: BackgroundTasks,
    title: str = Form(min_length=1, max_length=80),
    description: str = Form(default="", max_length=1000),
    category: str = Form(),
    source: str = Form(),
    latitude: float | None = Form(default=None),
    longitude: float | None = Form(default=None),
    tilt: float | None = Form(default=None),
    image: UploadFile = File(),
    user: CurrentUser = Depends(current_user),
    db: sqlite3.Connection = Depends(get_db),
):
    if category not in CATEGORIES:
        raise HTTPException(status_code=400, detail="Categoria inválida")
    if source not in SOURCES:
        raise HTTPException(status_code=400, detail="Origem inválida")
    data = image.file.read()
    if len(data) > MAX_UPLOAD_BYTES:
        raise HTTPException(status_code=413, detail="Imagem demasiado grande (máx. 10 MB)")
    try:
        picture = ImageOps.exif_transpose(Image.open(io.BytesIO(data))).convert("RGB")
    except Exception:
        raise HTTPException(status_code=400, detail="O ficheiro enviado não é uma imagem válida")

    name = uuid.uuid4().hex
    image_path, thumb_path = f"media/{name}.jpg", f"media/{name}_t.jpg"
    picture.thumbnail((1600, 1600))
    picture.save(os.path.join(MEDIA_DIR, f"{name}.jpg"), "JPEG", quality=85)
    picture.thumbnail((400, 400))
    picture.save(os.path.join(MEDIA_DIR, f"{name}_t.jpg"), "JPEG", quality=75)

    cursor = db.execute(
        "INSERT INTO contents (author_id, author_name, title, description, category, source, "
        "image_path, thumb_path, latitude, longitude, tilt, created_at) "
        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
        (user.id, user.username, title, description, category, source,
         image_path, thumb_path, latitude, longitude, tilt, now_iso()),
    )
    db.commit()
    content_id = cursor.lastrowid
    background.add_task(announce_new_content, user.id, user.username, content_id, title)
    return to_out(load_content(db, content_id))


@app.delete("/contents/{content_id}", status_code=204)
def delete_content(content_id: int, user: CurrentUser = Depends(current_user),
                   db: sqlite3.Connection = Depends(get_db)):
    row = load_content(db, content_id)
    if row["author_id"] != user.id:
        raise HTTPException(status_code=403, detail="Só o autor pode apagar")
    db.execute("DELETE FROM contents WHERE id = ?", (content_id,))
    db.commit()
    for path in (row["image_path"], row["thumb_path"]):
        file = os.path.join(MEDIA_DIR, os.path.basename(path))
        if os.path.exists(file):
            os.remove(file)


# ---------- rotas: comentários e avaliações ----------
@app.get("/contents/{content_id}/comments", response_model=list[CommentOut])
def list_comments(content_id: int, db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute(
        "SELECT * FROM comments WHERE content_id = ? ORDER BY created_at ASC", (content_id,)
    ).fetchall()
    return [CommentOut(**dict(r)) for r in rows]


@app.post("/contents/{content_id}/comments", response_model=CommentOut, status_code=201)
def add_comment(content_id: int, body: CommentIn, background: BackgroundTasks,
                user: CurrentUser = Depends(current_user),
                db: sqlite3.Connection = Depends(get_db)):
    content = load_content(db, content_id)
    cursor = db.execute(
        "INSERT INTO comments (content_id, author_id, author_name, text, created_at) "
        "VALUES (?, ?, ?, ?, ?)",
        (content_id, user.id, user.username, body.text, now_iso()),
    )
    db.commit()
    if content["author_id"] != user.id:
        background.add_task(
            notify_user, content["author_id"], "COMMENT",
            "Novo comentário", f"{user.username} comentou \"{content['title']}\"",
            content_id, user.id, user.username,
        )
    row = db.execute("SELECT * FROM comments WHERE id = ?", (cursor.lastrowid,)).fetchone()
    return CommentOut(**dict(row))


@app.put("/contents/{content_id}/rating", response_model=ContentOut)
def rate(content_id: int, body: RatingIn, background: BackgroundTasks,
         user: CurrentUser = Depends(current_user),
         db: sqlite3.Connection = Depends(get_db)):
    content = load_content(db, content_id)
    db.execute(
        "INSERT INTO ratings (content_id, user_id, stars, created_at) VALUES (?, ?, ?, ?) "
        "ON CONFLICT (content_id, user_id) DO UPDATE SET stars = excluded.stars",
        (content_id, user.id, body.stars, now_iso()),
    )
    db.commit()
    if content["author_id"] != user.id:
        background.add_task(
            notify_user, content["author_id"], "RATING",
            "Nova avaliação", f"{user.username} deu {body.stars}★ a \"{content['title']}\"",
            content_id, user.id, user.username,
        )
    return to_out(load_content(db, content_id), body.stars)


# ---------- rotas: estatísticas (dashboard) ----------
@app.get("/stats/me", response_model=StatsOut)
def my_stats(user: CurrentUser = Depends(current_user), db: sqlite3.Connection = Depends(get_db)):
    rows = db.execute(
        BASE_SELECT + " WHERE c.author_id = ? ORDER BY c.created_at DESC", (user.id,)
    ).fetchall()
    histogram = [0, 0, 0, 0, 0]
    for r in db.execute(
        "SELECT r.stars, COUNT(*) AS n FROM ratings r JOIN contents c ON c.id = r.content_id "
        "WHERE c.author_id = ? GROUP BY r.stars", (user.id,)
    ):
        histogram[r["stars"] - 1] = r["n"]
    by_category: dict[str, int] = {}
    for r in rows:
        by_category[r["category"]] = by_category.get(r["category"], 0) + 1
    total_ratings = sum(histogram)
    weighted = sum((i + 1) * n for i, n in enumerate(histogram))
    return StatsOut(
        total_contents=len(rows),
        total_views=sum(r["views"] for r in rows),
        total_comments=sum(r["comment_count"] for r in rows),
        total_ratings=total_ratings,
        avg_rating=round(weighted / total_ratings, 2) if total_ratings else 0.0,
        histogram=histogram,
        by_category=by_category,
        contents=[
            ContentStat(id=r["id"], title=r["title"], thumb_path=r["thumb_path"],
                        views=r["views"], comment_count=r["comment_count"],
                        rating_count=r["rating_count"], avg_rating=round(r["avg_rating"], 2),
                        created_at=r["created_at"])
            for r in rows
        ],
    )
