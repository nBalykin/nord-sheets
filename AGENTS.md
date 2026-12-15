# AGENTS.md — NORD SHEETS · Stage 4

> **Правило обновления (обязательно для всех агентов):**  
> При любом изменении архитектуры, инвариантов MIDI, схемы данных (`schemaVersion`), файлов или планов — обновляй `AGENTS.md` (кратко) и [DOCS.md](./DOCS.md) (подробно) в том же задании.

## О проекте и стек
- **NORD SHEETS** — однофайловый офлайн-PWA (`index.html`) для управления синтезатором **Nord Stage 4** по USB MIDI (Web MIDI API) со смартфона/планшета или ПК.
- **Стек:** чистый HTML5 + CSS + vanilla JS в одном файле, без внешних CDN, библиотек и бэкенда; русский UI, тема **Material Design 3 Dark** + акцент Nord Red.
- **Хостинг:** GitHub Pages (`https://nbalykin.github.io/nord-sheets/`, ветка `main` в `https://github.com/nBalykin/nord-sheets`). Все пути в проекте обязаны оставаться относительными (`./...`).

## Файлы
- `index.html` — весь UI, стили, Web MIDI движок, синхронизация и хранилище.
- `manifest.json`, `sw.js`, `icon.svg`, `icon-192.png`, `icon-512.png`, `.nojekyll` — PWA и статика для GitHub Pages (`sw.js` не кэширует `/api/`).
- `server/sync-server.mjs`, `server/README.md` — опциональный сервер синхронизации на чистом Node.js.
- `android/` — нативное Android-приложение (Kotlin + Jetpack Compose, `com.nordsheets.stage4`) с системным `MidiManager`, локальным хранилищем (`schemaVersion: 1`), `PdfRenderer`, прямым загрузчиком аккордов (`DirectChordFetcher`) и облачной синхронизацией.
- `.github/workflows/android-apk.yml` — облачная CI-сборка Debug/Release APK и публикация в GitHub Releases.
- `DOCS.md` — полная спецификация UI/UX, «Пюпитра», формул MIDI, `window.__nordSheets` и схемы данных (читай при работе над соответствующей подсистемой).

## Критичные инварианты (не ломать)
- **MIDI Nord Stage 4:** строгий порядок отправки `CC 0 (MSB)` → `CC 32 (LSB)` → `Program Change (PC)`, затем пауза `50 мс` (`DEFAULT_PROG_DELAY_MS`). По умолчанию `bankMode: 'ns4'` (`LSB = Math.floor(absIdx / 128)`, `PC = absIdx % 128`); `Live 1–8` использует `MSB = 1, LSB = 0`; CC слоёв: Organ `13/14`, Piano `34/63`, Synth `43/37/39`; Compressor `CC 117` + опционально NRPN `2:96` (Enable) и `2:97` (Fast).
- **Хранилище и синхронизация:** сохраняй обратную совместимость `schemaVersion: 1` (`nord_stage4_sheets_v1`) между PWA и Android APK, обновляй `updatedAt` при любых правках состояния. Бинарные PDF/фото храни строго локально (IndexedDB `nord_stage4_attachments_v1` в PWA, `filesDir/attachments/` в Android), а в состояние и синхронизацию пиши только лёгкие метаданные `attachments[]`.
- **UX и сцена:** режим «Сцена» без лишнего визуального шума, защита от случайного повторного нажатия (`doubleTapGuardMs`), фейдеры громкости в редакторе активируются только кнопкой `ON`, защита рабочих сет-листов от удаления (`setlists[].locked` запрещает удаление сет-листа и песен, перенос из него и перезапись), на мобильных экранах модальные окна открываются как Full-screen Dialog.

## Планы на будущее (НЕ реализовывать без отдельного запроса)
1. **Расширение Android-клиента:** BLE MIDI мастер-сканирование, публикация подписанного Release APK в Google Play / F-Droid по отдельным тегам релизов.
