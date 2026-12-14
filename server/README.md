# NORD SHEETS · Sync Server (Production)

Лёгкий сервер синхронизации для `NORD SHEETS` без внешних зависимостей (`node:http`, `node:fs/promises`, `node:crypto`). Хранит зашифрованные ключом записи комнаты в JSON-файлах на диске и поддерживает CORS для работы с GitHub Pages или собственного домена.

## Быстрый запуск (Node.js 18+)

```bash
node server/sync-server.mjs
```

Переменные окружения:
- `PORT` — порт (по умолчанию `8787`)
- `HOST` — адрес прослушивания (по умолчанию `0.0.0.0`)
- `DATA_DIR` — папка хранения комнат (по умолчанию `./server/data`)

Проверка здоровья:
```bash
curl http://127.0.0.1:8787/api/health
```

## API протокол

- `POST /api/sync` — создать комнату (`{ updatedAt, state }`) → `201 { id, writeKey, updatedAt }`
- `GET /api/sync/:id` — получить состояние комнаты → `200 { id, updatedAt, state }`
- `PUT /api/sync/:id` — обновить комнату (заголовок `X-Sync-Key: <writeKey>`, тело `{ updatedAt, state }`) → `200 { ok: true, updatedAt }`

Защита:
- `writeKey` хранится на сервере только в виде SHA-256 хэша (сравнение через `crypto.timingSafeEqual`).
- Ограничение размера JSON: `512 KB`.
- Rate limit: `60` запросов в минуту с одного IP.
- Атомарная запись через временный `.tmp` файл и `rename`.
- Защита от перезаписи более свежей версии (`409` при `updatedAt < stored.updatedAt`).

## Подключение к приложению

### Вариант А — Через настройки в UI (без пересборки)
Откройте **Настройки → Синхронизация двух телефонов → Свой Sync-сервер (для продакшна)** и укажите URL (например `https://sync.example.com`). При создании пары на первом телефоне ссылка `#sync=...` автоматически передаст адрес сервера на второй телефон.

### Вариант Б — Вшить URL по умолчанию для всех пользователей (продакшн)
В файле `index.html` задайте константу:
```js
const DEFAULT_SYNC_API_URL = 'https://sync.example.com';
```

## Пример Nginx (HTTPS reverse proxy)

```nginx
server {
    listen 443 ssl http2;
    server_name sync.example.com;

    location /api/ {
        proxy_pass http://127.0.0.1:8787;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```
