# Navigator — инструкции для работы в репозитории

Клиентский KMP-монорепозиторий навигатора: Android и iOS, общий UI на Compose
Multiplatform, навигация на Decompose. Backend — внешний `/v1`, его в этом
репозитории нет и он не реализуется здесь. Рабочая ветка — `dev`, стабильная —
`main`.

## Команды

```bash
# Сборка Android (APK: app/androidApp/build/outputs/apk/debug/)
./gradlew :app:androidApp:assembleDebug

# Проверки как в CI (verify)
./gradlew ktlintCheck detekt :app:androidApp:lintDebug :app:androidApp:assembleDebug

# По отдельности
./gradlew ktlintCheck
./gradlew ktlintFormat          # автоисправление стиля
./gradlew detekt
./gradlew :app:androidApp:lintDebug

# UI-тесты на эмуляторе/устройстве
./gradlew :app:androidApp:connectedDebugAndroidTest

# Один модуль
./gradlew :app:shared:domain:assemble
```

Для сборки нужны Android SDK (Platform 36, Build-tools 36.0.0) и JDK: Gradle
сам скачивает daemon JVM 25 (`gradle/gradle-daemon-jvm.properties`).
`local.properties` создаётся локально и не коммитится.

## Модули

| Модуль | Ответственность |
|---|---|
| `core/model` | DTO внешнего API. Пока не используются и расходятся с UI-моделями |
| `app/shared/domain` | Геомодели, состояние сценариев (`NavigatorSession`), репозитории и демо-данные |
| `app/shared/map` | Общий API карты (`NvMap`) и Android-рендерер MapLibre с canvas-фолбэком |
| `app/shared/ui` | Дизайн-система и экраны; только `commonMain`, без сети |
| `app/shared/navigation` | Decompose-компоненты, стек экранов, `NavigatorApp` |
| `app/androidApp` | Точка входа Android, `@Preview` и UI-тесты |

Зависимости: `ui → domain, map`, `navigation → domain, map, ui`,
`androidApp → все`. Новые модули подключаются в `settings.gradle.kts`;
каждый KMP-модуль использует плагины `ktlint`, `kotlinMultiplatform`,
`androidKmpLibrary` (+ `composeMultiplatform`/`composeCompiler` для UI),
namespace вида `ru.navigator.<путь>`.

`app/desktopApp` и `app/webApp` в `settings.gradle.kts` не входят: там остались
только артефакты старых сборок без исходников. Не считать их частью проекта.

## Стиль кода

- Kotlin official style, ktlint `android_studio`, отступ 4 пробела, LF, финальный
  перевод строки. Настройки — в `.editorconfig`, правила анализа — в
  `config/detekt/detekt.yml`.
- Длинные строки не ограничены; `@Composable`-функции именуются в PascalCase;
  trailing comma допустима.
- Комментарии, KDoc и тексты интерфейса — на русском; идентификаторы — на
  английском. Пользовательские строки не хардкодить в разметке экрана, если они
  уже есть в моделях.
- Общий код — в `commonMain`. Платформенные API (LocationManager, MapLibre,
  TTS) — только в `androidMain`/`iosMain` за общим интерфейсом.
- В Composable не должно быть сетевых вызовов, подписок и бизнес-логики:
  экран получает состояние и колбэки. Состояние живёт в
  `NavigatorSession`/Decompose-компоненте.
- Не расширять демо-слой: `DemoData` и `InMemory*Repository` — временная
  замена сети. Новые фичи делаются через интерфейсы репозиториев.

## Тесты

- Модульные тесты — `src/commonTest`, `kotlin.test`, имена методов в camelCase
  (`fun buildRoutesCreatesThreeVariants()`), без backtick-имён.
- UI-тесты — `app/androidApp/src/androidTest`, Compose Test + `NvTestTags`.
  Проверяют реальный сценарий кликами и вводом, а не наличие узлов.
- Важно: на Linux модульные тесты **не запускаются** — у модулей нет JVM-таргета,
  а Android host tests не включены (`allTests` → `NO-SOURCE`). Компиляция тестов
  под iOS проверяется, запуск требует macOS. Не считай зелёный `assemble`
  доказательством прохождения тестов; для UI нужен эмулятор.

## API и данные

- Источник истины контракта — `docs/api/openapi.yaml` (OpenAPI 3.1). Сводка для
  бэкенда — `docs/api/README.md`, эталонные ответы — `docs/api/examples/*.json`.
- При изменении контракта обновляй `openapi.yaml` **и** примеры, затем копии в
  `forBackend/` и `api.html` (команды — в конце `forBackend/README.md`).
  Проверка: `npx @redocly/cli lint docs/api/openapi.yaml`.
- Координаты — GeoJSON `[lon, lat]`, WGS84, 6 знаков. `null` означает «нет
  данных», а не ноль. Маршрут — `LineString`, манёвры ссылаются на геометрию
  через `shapeIndex`.
- Клиент не считает пробки, маршруты, ETA и map matching — это делает сервер.
- Задачи по замене демо-данных ведутся в aven, префикс `NVG`, эпик
  `NVG-SK67`. Перед началом работы сверяйся с `aven list` / `aven show`.

## Подводные камни

- В `gradle.properties` отключена проверка `compileSdk` для AAR-метаданных:
  Compose 1.12 собран против API 37, которого нет в публичном SDK. Не «чинить»
  это обновлением SDK и не включать проверку без причины.
- MapLibre на Android работает с OpenFreeMap; при ошибке загрузки стиля
  показывается canvas-фолбэк. Не удалять фолбэк и не переносить сетевую
  загрузку стиля в domain.
- `NavigatorState` содержит демо-значения по умолчанию (позиция, ЕТА, история).
  Не тиражировать их в новом коде: реальные данные приходят из репозиториев.
- В репозиторий не коммитятся `build/`, `local.properties`, `.idea/`,
  `.kotlin/`, `.kimi-design/*.lock`.
