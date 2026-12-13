import os
import httpx
from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel, Field

app = FastAPI(title="ULTRON PRIME API", version="0.1.0")
APP_AUTH_TOKEN = os.getenv("APP_AUTH_TOKEN", "")
GEMINI_API_KEY = os.getenv("GEMINI_API_KEY", "")
OPENAI_API_KEY = os.getenv("OPENAI_API_KEY", "")
OPENAI_BASE_URL = os.getenv("OPENAI_BASE_URL", "https://api.openai.com/v1")
OPENAI_MODEL = os.getenv("OPENAI_MODEL", "gpt-4o-mini")
GEMINI_MODEL = os.getenv("GEMINI_MODEL", "gemini-2.0-flash")

class ChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=12000)

@app.get("/health")
async def health():
    return {"status": "ok", "service": "ultron-prime"}

@app.post("/v1/chat")
async def chat(body: ChatRequest, authorization: str | None = Header(default=None)):
    if APP_AUTH_TOKEN and authorization != f"Bearer {APP_AUTH_TOKEN}":
        raise HTTPException(status_code=401, detail="Unauthorized")
    errors = []

    # Hybrid routing: try Gemini first, then OpenAI-compatible fallback.
    if GEMINI_API_KEY:
        try:
            url = f"https://generativelanguage.googleapis.com/v1beta/models/{GEMINI_MODEL}:generateContent"
            async with httpx.AsyncClient(timeout=35) as client:
                r = await client.post(
                    url,
                    params={"key": GEMINI_API_KEY},
                    json={"contents": [{"parts": [{"text": body.message}]}],
                          "generationConfig": {"temperature": 0.7}}
                )
                r.raise_for_status()
                data = r.json()
                reply = data["candidates"][0]["content"]["parts"][0]["text"]
                return {"reply": reply, "provider": "gemini"}
        except Exception as exc:
            errors.append(f"Gemini: {type(exc).__name__}")

    if OPENAI_API_KEY:
        try:
            async with httpx.AsyncClient(timeout=35) as client:
                r = await client.post(
                    f"{OPENAI_BASE_URL.rstrip('/')}/chat/completions",
                    headers={"Authorization": f"Bearer {OPENAI_API_KEY}"},
                    json={"model": OPENAI_MODEL,
                          "messages": [{"role": "system", "content": "You are ULTRON PRIME, a helpful multilingual assistant. Reply in the user's language."},
                                       {"role": "user", "content": body.message}]}
                )
                r.raise_for_status()
                data = r.json()
                return {"reply": data["choices"][0]["message"]["content"], "provider": "openai-compatible"}
        except Exception as exc:
            errors.append(f"Fallback: {type(exc).__name__}")

    raise HTTPException(status_code=503, detail="AI provider not configured or unavailable. " + "; ".join(errors))
