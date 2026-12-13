# Drunker

Rede social de **bebidas**: tira uma foto da tua bebida (ou escolhe da galeria), o telemóvel junta o
GPS e a inclinação (acelerómetro) e a publicação fica disponível para todos verem, pesquisarem,
comentarem, avaliarem (1–5 ★), guardarem em listas e partilharem.

Trabalho prático de Programação de Dispositivos Móveis — FCUP 2026/27.

## Estrutura

```
drunker/
├── backend/                 servidor: 4 microsserviços + gateway (Docker Compose)
│   ├── users-service/       contas, login (JWT), perfis, pesquisa de pessoas
│   ├── content-service/     publicações, fotos, comentários, avaliações, feed, estatísticas
│   ├── social-service/      seguir, mensagens, partilhas, listas de favoritos
│   ├── notifications-service/  avisos para cada utilizador
│   ├── gateway/nginx.conf   porta única :8080 → encaminha /api/<serviço>/...
│   ├── docker-compose.yml
│   └── tests/               e2e_test.py (testa tudo) e seed.py (dados de exemplo)
└── android/app/             app Android (Kotlin + Jetpack Compose + MVVM)
```

## Arrancar o servidor

Requisitos: Docker com Docker Compose e Python 3 (só para os scripts de dados e de teste).

```bash
cd backend
docker compose up -d --build       # 5 contentores: 4 serviços + gateway (a 1.ª vez demora uns minutos)
docker compose ps                  # confirmar que os 5 estão "Up"
```

No Linux, se o Docker não estiver a correr: `sudo systemctl start docker`.

## Popular as bases de dados (dados de exemplo)

Esperar uns 10 segundos depois de arrancar (os serviços ainda estão a iniciar) e correr:

```bash
python3 -m pip install --user requests pillow
python3 tests/seed.py http://localhost:8080/api
```

Cria as contas `felipe`, `lucas` e `filipe` (palavra-passe `segredo123`), relações de seguir,
avaliações, comentários e uma publicação por cada foto em `backend/tests/fotos/`.
O nome de cada foto indica a categoria e o título: `cerveja - Imperial ao fim da tarde.jpg`.

## Testar o servidor

```bash
python3 tests/e2e_test.py http://localhost:8080/api   # termina em "TUDO OK"
```

Documentação interativa de cada serviço (Swagger):
`http://localhost:8080/api/users/docs`, `.../content/docs`, `.../social/docs`, `.../notifications/docs`.

## Parar o servidor

```bash
docker compose down        # para tudo (os dados ficam nos volumes)
docker compose down -v     # para tudo e apaga os dados
```

## Correr a app

1. Android Studio → **File → Open** → escolher a pasta `android/` → OK (o Gradle sincroniza sozinho).
2. Emulador com imagem "Google Play" (API 35/36) → ▶ Run.
3. A app fala com `http://10.0.2.2:8080/api/` (o computador visto de dentro do emulador).
   Num telemóvel real, trocar `BASE_URL` em `data/remote/ApiClient.kt` pelo IP do computador.

Contas de exemplo (depois do seed): `felipe`, `lucas`, `filipe` — palavra-passe `segredo123`.
