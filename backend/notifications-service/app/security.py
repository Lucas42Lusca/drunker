# Segurança: validar o token JWT que o serviço de utilizadores emitiu.
import os
from dataclasses import dataclass

import jwt
from fastapi import Header, HTTPException

JWT_SECRET = os.getenv("JWT_SECRET", "segredo-de-desenvolvimento")
JWT_ALGORITHM = "HS256"
INTERNAL_KEY = os.getenv("INTERNAL_KEY", "chave-interna-de-desenvolvimento")


@dataclass
class CurrentUser:
    id: int
    username: str


def current_user(authorization: str | None = Header(default=None)) -> CurrentUser:
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="Precisa de iniciar sessão")
    token = authorization.removeprefix("Bearer ")
    try:
        data = jwt.decode(token, JWT_SECRET, algorithms=[JWT_ALGORITHM])
    except jwt.PyJWTError:
        raise HTTPException(status_code=401, detail="Sessão inválida ou expirada")
    return CurrentUser(id=int(data["sub"]), username=data["username"])


def optional_user(authorization: str | None = Header(default=None)) -> CurrentUser | None:
    """Igual a current_user, mas devolve None para visitantes em vez de dar erro."""
    if not authorization:
        return None
    try:
        return current_user(authorization)
    except HTTPException:
        return None


def internal_only(x_internal_key: str | None = Header(default=None)) -> None:
    """Só outros serviços (que conhecem a chave interna) podem chamar estas rotas."""
    if x_internal_key != INTERNAL_KEY:
        raise HTTPException(status_code=403, detail="Rota interna")
