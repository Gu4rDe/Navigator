# Navigator

[![CI](https://github.com/Gu4rDe/Navigator/actions/workflows/ci.yml/badge.svg?branch=dev)](https://github.com/Gu4rDe/Navigator/actions/workflows/ci.yml)

Навигатор на Kotlin Multiplatform для Android и iOS. Клиентский KMP-монорепозиторий для автомобильной навигации с учётом дорожной обстановки; взаимодействует с внешним API навигатора через стабильные DTO и репозитории.

**Стек:** Kotlin Multiplatform, Compose Multiplatform, Decompose, kotlinx.serialization и MapLibre Compose для Android-карты.

**Версии:** Kotlin 2.4.21, Compose Multiplatform 1.12.2, AGP 9.5.1, Decompose 3.5.0, Gradle 9.9. Android: minSdk 26, target/compileSdk 36.

## Структура

| Модуль | Назначение |
|---|---|
| `core/model` | DTO внешнего API: `Route`, `Maneuver`, `TrafficSegment`, `RoadEvent`, `DataSourceStatus` и др. |
| `app/shared/domain` | Географические модели, демо-репозитории и состояние навигационных сценариев |
| `app/shared/map` | Общий API карты и Android-рендерер MapLibre с canvas-фолбэком |
| `app/shared/ui` | Дизайн-система из KUI-токенов и 12 экранов макета (Welcome, Map, Search, Point, Build, Preview, Guidance, Arrival, Event, Settings, Status, About) |
| `app/shared/navigation` | Decompose-компоненты, стек экранов, `NavigatorApp` |
| `app/androidApp` | Android-приложение (Compose + `@Preview` всех экранов) |
| `.kimi-design` | Синхронизированный исходник дизайн-системы (KUI: токены, компоненты, страницы) |

## API

Клиент работает с внешним API `/v1`. Контракт, примеры ответов и сводка для бэкенда — в [`docs/api`](docs/api/README.md):

- [`openapi.yaml`](docs/api/openapi.yaml) — источник истины (OpenAPI 3.1);
- [`examples/`](docs/api/examples/) — эталонные JSON-ответы для контрактных тестов;
- [`README.md`](docs/api/README.md) — соглашения, лимиты и границы ответственности клиента и сервера.

Готовый пакет для передачи бэкенд-команде — [`forBackend/`](forBackend/README.md).

## Запуск

```bash
# Android (APK: app/androidApp/build/outputs/apk/debug/)
./gradlew :app:androidApp:assembleDebug
adb install -r app/androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

Для сборки нужен Android SDK и JDK; Gradle сам скачивает daemon JVM 25 (см. `gradle/gradle-daemon-jvm.properties`). `local.properties` с `sdk.dir` создаётся локально и не коммитится.

## Проверки

```bash
# Стиль и форматирование (ktlint)
./gradlew ktlintCheck
./gradlew ktlintFormat   # автоисправление

# Статический анализ (detekt + правила для Compose)
./gradlew detekt

# Android Lint
./gradlew :app:androidApp:lintDebug

# Всё сразу
./gradlew check
```

Настройки лежат в `.editorconfig` (ktlint, стиль `android_studio`) и `config/detekt/detekt.yml`. Длинные строки в UI-коде и SVG-путях иконок не ограничиваются, `@Composable`-функции именуются в PascalCase — это разрешено и для ktlint, и для detekt.

Те же проверки выполняет CI (`.github/workflows/ci.yml`) на каждый push в `dev`/`main` и на pull request: `ktlintCheck`, `detekt`, `:app:androidApp:lintDebug` и `:app:androidApp:assembleDebug`. Отчёты и debug-APK сохраняются артефактами запуска.

**Статус:** Android использует интерактивную карту MapLibre Compose с OpenFreeMap (стили `liberty` и `dark`) и географическими маршрутами/маркерами. Canvas-карта используется как резервное отображение при ошибке загрузки стиля. Реальная геолокация запрашивается на Android; если разрешения или фикса нет, используется демо-позиция. Остальные данные пока предоставляет in-memory слой; серверная маршрутизация и голосовые подсказки не подключены.

### Карта и атрибуция

По умолчанию Android загружает стили с `https://tiles.openfreemap.org/styles/liberty` и `https://tiles.openfreemap.org/styles/dark`. URI можно переопределить при создании `NvMapConfig`. Для работы с тайлами требуется сеть; если стиль не загрузился, приложение показывает географический canvas-фолбэк и позволяет повторить загрузку.

Картографические данные © OpenStreetMap contributors, лицензия ODbL 1.0. Стили предоставляет OpenFreeMap; рендеринг — MapLibre. Подробности доступны на экране «О программе».

## Ветки
- `main` — стабильная ветка.
- `dev` — рабочая ветка; изменения попадают в `main` через merge/PR.
