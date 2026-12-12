import logging
import os
import httpx

NOTIFICATIONS_URL = os.getenv("NOTIFICATIONS_URL", "http://localhost:8004")
INTERNAL_KEY = os.getenv("INTERNAL_KEY", "chave-interna-de-desenvolvimento")

log = logging.getLogger("notification")

def _post(path: str, payload: dict) -> None:
    try:
        httpx.post(
            f"{NOTIFICATIONS_URL}{path}",
            json=payload,
            headers={"X-Internal-Key": INTERNAL_KEY},
            timeout=2.0,
        )
    except httpx.HTTPError as error:
        log.warning("Serviço de notificações indisponível: %s", error)

def notify_user(
        id: int, type: str, title: str,
        body: str, content_id: int | None = None, from_user_id: int | None = None,
        from_username: str | None = None,) -> None:
    _post("/internal/notify",
        {
            "user_id": id, "type": type, "title": title, "body": body,
            "content_id": content_id, "from_user_id": from_user_id,
            "from_username": from_username,
        },
    )


def announce_new_content(
        author_id: int, author_name: str,
        content_id: int, title: str,) -> None:
    _post(
        "/internal/new-content",
        { "author_id": author_id, "author_name": author_name,
            "content_id": content_id, "title": title,
        },
    )