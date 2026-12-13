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

```bash
cd backend
docker compose up --build          # primeira vez demora uns minutos
# noutro terminal (opcional): dados de exemplo
python3 -m pip install --user requests pillow
python3 tests/seed.py http://localhost:8080/api
```

Documentação interativa de cada serviço (Swagger):
`http://localhost:8080/api/users/docs`, `.../content/docs`, `.../social/docs`, `.../notifications/docs`.

## Correr a app

1. Android Studio → **File → Open** → escolher a pasta `android/` → OK (o Gradle sincroniza sozinho).
2. Emulador com imagem "Google Play" (API 35/36) → ▶ Run.
3. A app fala com `http://10.0.2.2:8080/api/` (o computador visto de dentro do emulador).
   Num telemóvel real, trocar `BASE_URL` em `data/remote/ApiClient.kt` pelo IP do computador.

Contas de exemplo (depois do seed): `ana`, `rui`, `marta` — palavra-passe `segredo123`.
