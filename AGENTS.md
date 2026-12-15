# AGENTS.md — NORD SHEETS · Stage 4

> **Правило обновления (обязательно для всех агентов):**  
> При любом изменении архитектуры, инвариантов MIDI, схемы данных (`schemaVersion`), файлов или планов — обновляй `AGENTS.md` (кратко) и [DOCS.md](./DOCS.md) (подробно) в том же задании.

## О проекте и стек
- **NORD SHEETS · Stage 4** — офлайн-инструмент для управления синтезатором **Nord Stage 4** по USB MIDI со смартфона/планшета (и ПК).
- **Приоритетный вариант приложения:** **нативный Android APK (`android/`, Kotlin + Jetpack Compose, `com.nordsheets.stage4`)** с системным `MidiManager`, локальным хранилищем (`schemaVersion: 1`), `PdfRenderer`, прямым загрузчиком аккордов (`DirectChordFetcher`) и облачной синхронизацией. Все новые фичи и полировка UX в первую очередь проектируются и проверяются под APK на реальном телефоне.
- **Вторичный (web/desktop) вариант:** однофайловый офлайн-PWA (`index.html`, чистый HTML5 + CSS + vanilla JS, Web MIDI API) на GitHub Pages (`https://nbalykin.github.io/nord-sheets/`, ветка `main` в `https://github.com/nBalykin/nord-sheets`). Все пути в веб-версии обязаны оставаться относительными (`./...`), схема данных `schemaVersion: 1` и протокол синка сохраняют 100% совместимость с Android APK.
- **Дизайн и язык:** русский UI, тёмная контрастная тема **Material Design 3 Dark** + акцент Nord Red, тёмные stage-уведомления без ярких вспышек.

## Файлы
- `android/` — **основное** нативное Android-приложение (Kotlin + Jetpack Compose, `com.nordsheets.stage4`).
- `.github/workflows/android-apk.yml` — облачная CI-сборка только Release APK (`assembleRelease`, без debug) и публикация в GitHub Releases (`android-latest`). Release подписывается постоянным ключом из GitHub Secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`); без них сборка падает, fallback на debug-подпись убран.
- `index.html` — веб-версия PWA (UI, стили, Web MIDI движок, синхронизация и хранилище).
- `manifest.json`, `sw.js`, `icon.svg`, `icon-192.png`, `icon-512.png`, `.nojekyll` — PWA и статика для GitHub Pages (`sw.js` не кэширует `/api/`).
- `server/sync-server.mjs`, `server/README.md` — опциональный сервер синхронизации на чистом Node.js.
- `DOCS.md` — полная спецификация UI/UX, «Пюпитра», формул MIDI, `window.__nordSheets` и схемы данных (читай при работе над соответствующей подсистемой).

## Критичные инварианты (не ломать)
- **MIDI Nord Stage 4:** строгий порядок отправки `CC 0 (MSB)` → `CC 32 (LSB)` → `Program Change (PC)`, затем пауза `50 мс` (`DEFAULT_PROG_DELAY_MS`). По умолчанию `bankMode: 'ns4'` (`LSB = Math.floor(absIdx / 128)`, `PC = absIdx % 128`); `Live 1–8` использует `MSB = 1, LSB = 0`; CC слоёв: Organ `13/14`, Piano `34/63`, Synth `43/37/39`; Compressor `CC 117` + опционально NRPN `2:96` (Enable) и `2:97` (Fast).
- **Хранилище и синхронизация:** сохраняй обратную совместимость `schemaVersion: 1` (`nord_stage4_sheets_v1`) между Android APK и PWA, обновляй `updatedAt` при любых правках состояния. Бинарные PDF/фото храни строго локально (`filesDir/attachments/` в Android, IndexedDB `nord_stage4_attachments_v1` в PWA), а в состояние и синхронизацию пиши только лёгкие метаданные `attachments[]`. Для провайдера `textdb.dev` заголовок `Content-Type` при `POST` обязан быть строго `text/plain` **без** `; charset=utf-8` (иначе сервер зависает / возвращает HTTP 500), используется заголовок `Connection: close` и сжатие `enc: "gzip-b64"` (чтобы не упираться в 16 КБ отсечку ТСПУ на аплоад), таймаут сети 18 с с 1 автоповтором и обратная совместимость с несжатым `state`.
- **Импорт аккордов по ссылке (Android):** `DirectChordFetcher` принимает ссылки Ultimate Guitar, Freetar, AmDm и страницы поиска. Для UG-ссылки на песню сначала подставляется зеркало `freetar.de` с тем же путём `/tab/<artist>/<song>-<id>` (парсинг `div.tab` с сохранением `<br>` и `&nbsp;`), затем — прямой UG `div.js-store` (`tab_view.wiki_tab.content` с декодированием HTML-сущностей). Ссылка из «Поделиться» и кнопка «Вставить» в диалоге импорта запускают загрузку автоматически. В веб-PWA прямая загрузка по ссылке недоступна из-за CORS — там только вставка текста и внешние ссылки.
- **UX и сцена:** режим «Сцена» без лишнего визуального шума, защита от случайного повторного нажатия (`doubleTapGuardMs`), список плейлистов отдельной строкой над панелью `Сцена/Правка + Сборка + Песня`, увеличенный сценический нижний докбар (`76×78 dp` кнопки `◀`/`▶`), в редакторе скруглённые dark-filled поля ввода `NordTextField` с плавающими заголовками и OLED-калькулятор `Патч` (встроенная 4×2 сетка банков, OLED-дисплей, полноширинные вкладки режимов), в микшере громкости слоёв **отдельно физический фейдер и отдельно 11 LED-огоньков** на едином `Canvas` с zero-allocation отрисовкой (активируются только кнопкой `ON`, в выключенном состоянии не перехватывают скролл), защита рабочих сет-листов от удаления (`setlists[].locked` запрещает удаление сет-листа и песен, перенос из него и перезапись), модальные окна открываются как Full-screen Dialog.

## Планы на будущее (НЕ реализовывать без отдельного запроса)
1. **Расширение Android-клиента:** BLE MIDI мастер-сканирование, публикация подписанного Release APK в Google Play / F-Droid по отдельным тегам релизов.
