"""Enche o servidor com dados de exemplo (para testar a app e gravar o vídeo).

Uso (com o Docker Compose a correr):   python3 tests/seed.py http://localhost:8080/api

Fotos: põe as fotos em backend/tests/fotos/ com nomes no formato
    "<categoria> - <título>.jpg"      ex.: "cerveja - Imperial na esplanada.jpg"
Categorias: cerveja, vinho, cocktail, destilado, sem alcool, outro.
Sem fotos na pasta, usa 6 imagens de exemplo (degradês).
Palavra-passe de todas as contas: segredo123
"""
import io
import random
import sys
import unicodedata
from pathlib import Path

import requests
from PIL import Image, ImageDraw, ImageOps

# ---- Contas (edita à vontade: nome de utilizador só com letras, números e _, 3 a 20 caracteres) ----
CONTAS = [
    ("felipe", "Cerveja artesanal e esplanadas ao sol.", ["Cerveja", "Sem álcool"]),
    ("lucas", "Provo os vinhos do Douro, um copo de cada vez.", ["Vinho", "Destilado"]),
    ("filipe", "Caço os melhores cocktails do Porto.", ["Cocktail", "Vinho"]),
]
PALAVRA_PASSE = "segredo123"

# Sítios do Porto usados como localização das fotos (vão rodando)
SITIOS = [(41.140, -8.613), (41.137, -8.613), (41.145, -8.614), (41.149, -8.606),
          (41.152, -8.676), (41.147, -8.611), (41.158, -8.629), (41.141, -8.618)]

CATEGORIAS = {"cerveja": "Cerveja", "vinho": "Vinho", "cocktail": "Cocktail",
              "destilado": "Destilado", "semalcool": "Sem álcool", "outro": "Outro"}

COMENTARIOS = ["Que bom aspeto!", "Tenho de provar!", "Onde é isto?", "Boa escolha 👌",
               "Esse eu já provei, recomendo.", "Fica para a próxima saída!"]

base = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080/api").rstrip("/")
U, C, S = f"{base}/users", f"{base}/content", f"{base}/social"
PASTA_FOTOS = Path(__file__).parent / "fotos"


def simples(texto):
    """'Sem Álcool' -> 'semalcool' (para reconhecer a categoria no nome do ficheiro)."""
    sem_acentos = unicodedata.normalize("NFKD", texto).encode("ascii", "ignore").decode()
    return "".join(ch for ch in sem_acentos.lower() if ch.isalnum())


def jpeg_de_foto(caminho):
    """Abre uma foto real, endireita-a, reduz para 1600 px e devolve JPEG (como faz a app)."""
    img = ImageOps.exif_transpose(Image.open(caminho)).convert("RGB")
    img.thumbnail((1600, 1600))
    buf = io.BytesIO()
    img.save(buf, "JPEG", quality=85)
    return buf.getvalue()


def degrade(color_a, color_b, label):
    img = Image.new("RGB", (1200, 900), color_a)
    draw = ImageDraw.Draw(img)
    for y in range(900):
        t = y / 900
        draw.line([(0, y), (1200, y)], fill=tuple(int(a + (b - a) * t) for a, b in zip(color_a, color_b)))
    draw.text((60, 800), label, fill=(255, 255, 255))
    buf = io.BytesIO()
    img.save(buf, "JPEG", quality=85)
    return buf.getvalue()


def publicacoes():
    """Lista de (título, categoria, bytes da imagem)."""
    fotos = sorted(p for p in PASTA_FOTOS.glob("*")
                   if p.suffix.lower() in (".jpg", ".jpeg", ".png", ".webp"))
    if fotos:
        lista = []
        for p in fotos:
            if " - " in p.stem:
                cat, titulo = p.stem.split(" - ", 1)
                categoria = CATEGORIAS.get(simples(cat), "Outro")
            else:
                categoria, titulo = "Outro", p.stem
            lista.append((titulo.strip(), categoria, jpeg_de_foto(p)))
        return lista
    exemplos = [("Imperial ao fim da tarde", "Cerveja", (200, 120, 10), (250, 220, 120)),
                ("Limonada de gengibre", "Sem álcool", (110, 170, 60), (220, 240, 160)),
                ("Vinho do Porto nas caves de Gaia", "Vinho", (90, 10, 40), (170, 40, 80)),
                ("Ginjinha à moda antiga", "Destilado", (110, 20, 30), (200, 90, 70)),
                ("Caipirinha na Ribeira", "Cocktail", (230, 110, 40), (250, 200, 90)),
                ("Gin tónico com vista", "Cocktail", (40, 110, 140), (170, 220, 230))]
    return [(t, c, degrade(a, b, t)) for t, c, a, b in exemplos]


def account(name, bio, interests):
    r = requests.post(f"{U}/register", json={"username": name, "password": PALAVRA_PASSE,
                                             "description": bio, "interests": interests})
    if r.status_code == 409:
        r = requests.post(f"{U}/login", json={"username": name, "password": PALAVRA_PASSE})
    r.raise_for_status()
    data = r.json()
    return data["user"], {"Authorization": f"Bearer {data['token']}"}


people = [account(*c) for c in CONTAS]

created = []
for i, (title, cat, image) in enumerate(publicacoes()):
    user, headers = people[i % len(people)]                 # os autores vão rodando
    lat, lng = SITIOS[i % len(SITIOS)]
    r = requests.post(f"{C}/contents", headers=headers,
                      data={"title": title, "description": f"{title}.",
                            "category": cat, "source": random.choice(["CAMERA", "GALLERY"]),
                            "latitude": lat, "longitude": lng, "tilt": round(random.uniform(-4, 4), 1)},
                      files={"image": ("foto.jpg", image, "image/jpeg")})
    r.raise_for_status()
    created.append(r.json())

# todos seguem todos
for user, headers in people:
    for other, _ in people:
        if other["id"] != user["id"]:
            requests.post(f"{S}/follow/{other['id']}", json={"username": other["username"]}, headers=headers)

# visualizações, estrelas e alguns comentários (ninguém avalia nem comenta o que é seu)
for post in created:
    for user, headers in people:
        requests.post(f"{C}/contents/{post['id']}/view")
        if post["author_id"] != user["id"]:
            requests.put(f"{C}/contents/{post['id']}/rating", json={"stars": random.randint(3, 5)}, headers=headers)
            if random.random() < 0.5:
                requests.post(f"{C}/contents/{post['id']}/comments",
                              json={"text": random.choice(COMENTARIOS)}, headers=headers)

if len(people) > 1:
    (a, _), (b, hb) = people[0], people[1]
    requests.post(f"{S}/messages", json={"to_id": a["id"], "to_name": a["username"],
                                         "text": "Bora beber um copo esta sexta?"}, headers=hb)

nomes = " / ".join(u["username"] for u, _ in people)
print(f"Pronto: {len(created)} publicações, {len(people)} contas ({nomes}, palavra-passe: {PALAVRA_PASSE}).")
