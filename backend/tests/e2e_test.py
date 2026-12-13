"""Teste ponta-a-ponta do servidor: corre todos os requisitos pela API.

Uso:  python tests/e2e_test.py http://localhost:8080/api
(ou, sem gateway, passando os 4 endereços: users content social notifications)
"""
import io
import sys
import time

import requests
from PIL import Image

if len(sys.argv) == 2:
    base = sys.argv[1].rstrip("/")
    U, C, S, N = (f"{base}/{s}" for s in ("users", "content", "social", "notifications"))
else:
    U, C, S, N = sys.argv[1:5]


def ok(r, code=200):
    assert r.status_code == code, f"{r.request.method} {r.url} -> {r.status_code} {r.text}"
    return r.json() if r.content else None


def png_bytes(color):
    buf = io.BytesIO()
    Image.new("RGB", (800, 600), color).save(buf, "JPEG")
    return buf.getvalue()


stamp = str(int(time.time()))[-5:]
ana = ok(requests.post(f"{U}/register", json={"username": f"ana{stamp}", "password": "segredo1",
                                               "description": "Gosto de trilhos",
                                               "interests": ["Cerveja", "Vinho"]}), 201)
rui = ok(requests.post(f"{U}/register", json={"username": f"rui{stamp}", "password": "segredo2",
                                               "interests": ["Cocktail"]}), 201)
A = {"Authorization": f"Bearer {ana['token']}"}
R = {"Authorization": f"Bearer {rui['token']}"}
ok(requests.post(f"{U}/register", json={"username": f"ana{stamp}", "password": "x123456"}), 409)
ok(requests.post(f"{U}/login", json={"username": f"ana{stamp}", "password": "errada"}), 401)
login = ok(requests.post(f"{U}/login", json={"username": f"ANA{stamp}", "password": "segredo1"}))
assert login["user"]["id"] == ana["user"]["id"]
me = ok(requests.put(f"{U}/me", json={"description": "Nova bio", "interests": ["Cerveja"]}, headers=A))
assert me["interests"] == ["Cerveja"]
assert any(u["username"] == f"rui{stamp}" for u in ok(requests.get(f"{U}/users", params={"q": "rui"})))
ok(requests.get(f"{U}/me"), 401)
print("users OK")

# rui segue a ana (social) -> notificação FOLLOW para a ana
ok(requests.post(f"{S}/follow/{ana['user']['id']}", json={"username": ana["user"]["username"]}, headers=R), 204)
stats = ok(requests.get(f"{S}/users/{ana['user']['id']}/follow-stats", headers=R))
assert stats == {"followers": 1, "following": 0, "i_follow": True}, stats

# ana publica (conteúdo) -> rui recebe NEW_CONTENT
files = {"image": ("foto.jpg", png_bytes("green"), "image/jpeg")}
data = {"title": f"Imperial do teste {stamp}", "description": "Bem fresquinha", "category": "Cerveja",
        "source": "CAMERA", "latitude": "41.73", "longitude": "-8.16", "tilt": "2.5"}
post = ok(requests.post(f"{C}/contents", data=data, files=files, headers=A), 201)
files = {"image": ("f2.jpg", png_bytes("red"), "image/jpeg")}
post2 = ok(requests.post(f"{C}/contents", data={"title": "Vinho do Porto", "category": "Vinho",
                                                 "source": "GALLERY"}, files=files, headers=A), 201)
files = {"image": ("f3.jpg", png_bytes("blue"), "image/jpeg")}
post3 = ok(requests.post(f"{C}/contents", data={"title": "Caipirinha", "category": "Cocktail",
                                                 "source": "GALLERY"}, files=files, headers=R), 201)
ok(requests.post(f"{C}/contents", data={"title": "x", "category": "Nada", "source": "CAMERA"},
                 files={"image": ("a.jpg", png_bytes("red"), "image/jpeg")}, headers=A), 400)
ok(requests.post(f"{C}/contents", data={"title": "x", "category": "Outro", "source": "CAMERA"},
                 files={"image": ("a.jpg", b"not an image", "image/jpeg")}, headers=A), 400)
assert requests.get(f"{C}/{post['thumb_path']}").status_code == 200
assert post["latitude"] == 41.73 and post["tilt"] == 2.5

# ver, comentar, avaliar
ok(requests.post(f"{C}/contents/{post['id']}/view"))
ok(requests.post(f"{C}/contents/{post['id']}/view"))
ok(requests.post(f"{C}/contents/{post['id']}/comments", json={"text": "Que vista!"}, headers=R), 201)
rated = ok(requests.put(f"{C}/contents/{post['id']}/rating", json={"stars": 5}, headers=R))
assert rated["my_rating"] == 5 and rated["avg_rating"] == 5
rated = ok(requests.put(f"{C}/contents/{post['id']}/rating", json={"stars": 4}, headers=R))
assert rated["rating_count"] == 1 and rated["avg_rating"] == 4
ok(requests.put(f"{C}/contents/{post['id']}/rating", json={"stars": 9}, headers=R), 422)
detail = ok(requests.get(f"{C}/contents/{post['id']}", headers=R))
assert detail["views"] == 2 and detail["comment_count"] == 1 and detail["my_rating"] == 4
assert ok(requests.get(f"{C}/contents/{post['id']}"))["my_rating"] is None

# pesquisa, filtros, ordenações
for sort in ("recent", "rating", "views", "interactions", "popular"):
    ok(requests.get(f"{C}/contents", params={"sort": sort}))
ok(requests.get(f"{C}/contents", params={"sort": "batata"}), 400)
found = ok(requests.get(f"{C}/contents", params={"q": f"teste {stamp}"}))
assert [c["id"] for c in found] == [post["id"]], found
assert all(c["category"] == "Vinho" for c in ok(requests.get(f"{C}/contents", params={"category": "Vinho"})))
assert ok(requests.get(f"{C}/contents", params={"sort": "views", "author_id": ana["user"]["id"]}))[0]["id"] == post["id"]
feed = ok(requests.get(f"{C}/feed", params={"interests": "Cerveja", "following": str(ana["user"]["id"])}, headers=R))
assert feed[0]["id"] == post["id"] and all(c["author_id"] != rui["user"]["id"] for c in feed)
ok(requests.get(f"{C}/feed"), 401)
assert ok(requests.get(f"{C}/categories"))[0] == "Cerveja"

# estatísticas da ana
st = ok(requests.get(f"{C}/stats/me", headers=A))
assert st["total_contents"] == 2 and st["total_views"] == 2 and st["histogram"] == [0, 0, 0, 1, 0], st
print("content OK")

# mensagens, partilhas, listas
ok(requests.post(f"{S}/messages", json={"to_id": ana["user"]["id"], "to_name": ana["user"]["username"],
                                         "text": "Olá Ana!"}, headers=R), 201)
conv = ok(requests.get(f"{S}/messages/conversations", headers=A))
assert conv[0]["unread"] == 1 and conv[0]["other_name"] == rui["user"]["username"]
chat = ok(requests.get(f"{S}/messages/with/{rui['user']['id']}", headers=A))
assert chat[0]["text"] == "Olá Ana!"
assert ok(requests.get(f"{S}/messages/conversations", headers=A))[0]["unread"] == 0
ok(requests.post(f"{S}/shares", json={"content_id": post3["id"], "content_title": post3["title"],
                                       "to_id": ana["user"]["id"], "to_name": ana["user"]["username"],
                                       "note": "Olha isto"}, headers=R), 201)
assert ok(requests.get(f"{S}/shares/received", headers=A))[0]["content_id"] == post3["id"]
lst = ok(requests.post(f"{S}/lists", json={"name": "Para visitar"}, headers=R), 201)
ok(requests.post(f"{S}/lists/{lst['id']}/items", json={"content_id": post["id"], "content_title": post["title"],
                                                        "content_thumb": post["thumb_path"]}, headers=R), 204)
assert ok(requests.get(f"{S}/lists", headers=R))[0]["item_count"] == 1
assert ok(requests.get(f"{S}/lists/{lst['id']}/items", headers=R))[0]["content_id"] == post["id"]
ok(requests.get(f"{S}/lists/{lst['id']}/items", headers=A), 404)
ok(requests.delete(f"{S}/lists/{lst['id']}/items/{post['id']}", headers=R), 204)
print("social OK")

time.sleep(0.5)
na = ok(requests.get(f"{N}/notifications", headers=A))
types_a = sorted(n["type"] for n in na)
assert types_a == ["COMMENT", "FOLLOW", "MESSAGE", "RATING", "RATING", "SHARE"], types_a
nr = ok(requests.get(f"{N}/notifications", headers=R))
assert sorted(n["type"] for n in nr) == ["NEW_CONTENT", "NEW_CONTENT"], nr
assert ok(requests.get(f"{N}/notifications/unread-count", headers=A))["unread"] == 6
newest = na[0]["id"]
assert ok(requests.get(f"{N}/notifications", params={"after_id": newest}, headers=A)) == []
ok(requests.post(f"{N}/notifications/read-all", headers=A), 204)
assert ok(requests.get(f"{N}/notifications/unread-count", headers=A))["unread"] == 0
ok(requests.post(f"{N}/internal/notify", json={"user_id": 1, "type": "X", "title": "t", "body": "b"}), 403)
print("notifications OK")

ok(requests.delete(f"{C}/contents/{post2['id']}", headers=R), 403)
ok(requests.delete(f"{C}/contents/{post2['id']}", headers=A), 204)
ok(requests.get(f"{C}/contents/{post2['id']}"), 404)
print("TUDO OK ✔")
