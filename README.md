# Кинозавр (film-app-mobile)

Android-клиент сервиса подбора фильмов и сериалов: свайп-колоды, библиотека решений,
дневная и персональная рекомендации, редакционные паки. Монетизация — Яндекс Ads.
Приложение полностью server-driven: локальной БД нет, всё состояние приходит от Ktor-бэкенда
(контракт — [`docs/backend-api-migration.md`](docs/backend-api-migration.md)).

## Модули

| Модуль | Назначение |
| --- | --- |
| `:app` | Фичи: auth, home, deck, folder, library, profile, premium; навигация, реклама |
| `:core:designsystem` | Тема, типографика, базовые компоненты |
| `:core:network` | Retrofit/OkHttp стек, DTO, API-интерфейсы |
| `:core:storage` | DataStore (тема, premium, тип контента) |

## Стек

Kotlin 2.4, Jetpack Compose + Material3, Navigation3, Hilt, Retrofit 3 / OkHttp 5 /
kotlinx.serialization, Coil 3, DataStore. minSdk 24, target/compileSdk 37, Java 21, AGP 9.4.

## Требования

- JDK 21 (проект собирается через Gradle toolchain).
- Android SDK (compileSdk 37).
- Для debug-запросов к локальному бэкенду: `adb reverse tcp:8081 tcp:8081`.

## Конфигурация

Базовые URL API задаются в [`gradle.properties`](gradle.properties) и переопределяются
через `-PAPI_BASE_URL_DEBUG=…` / `-PAPI_BASE_URL_RELEASE=…`:

```
API_BASE_URL_DEBUG=http://127.0.0.1:8081/api/
API_BASE_URL_RELEASE=https://705f36a753615a71.c11.vm.mydomain.zone/api/
```

Release требует HTTPS (проверяется в `NetworkStack`). Рекламные блоки Yandex Ads
(`BANNER_ID`, `INTERSTITIAL_ID`) заданы в `app/build.gradle.kts` по типам сборки.

## Подпись release

Подпись читается из `keystore.properties` в корне (файл в `.gitignore`, как и `*.jks`).
Формат:

```
storeFile=kinozavr-release.jks
storePassword=…
keyAlias=kinozavr
keyPassword=…
```

Если `keystore.properties` отсутствует, release собирается без подписи (для CI/черновых сборок).

> **Важно:** `kinozavr-release.jks` и пароль из `keystore.properties` — единственная возможность
> выпускать обновления под тем же applicationId. Сделайте резервную копию в надёжном месте.
> Без этого ключа обновить приложение в магазине невозможно.

## Сборка

```
gradlew :app:assembleDebug      # debug (applicationId com.kinozavr.app.debug)
gradlew :app:assembleRelease    # release, R8 + подпись (applicationId com.kinozavr.app)
gradlew :app:bundleRelease      # AAB для загрузки в магазин
```

### R8 / keep rules

В AGP 9 правила лежат в [`app/src/main/keepRules/`](app/src/main/keepRules) (файлы `*.keep`),
а не в `proguard-rules.pro`. Дефолтные правила включены через `keepRules.includeDefault`.
Там же keep-правила для Yandex Ads, kotlinx.serialization и Retrofit-интерфейсов.

## Premium

`BuildConfig.PREMIUM_ENABLED = true` (`app/build.gradle.kts`): premium-паки показываются
в «Подборках» с бейджем, тап по заблокированному паку открывает экран подписки
(`PremiumViewModel.checkout()` на RuStore Pay SDK). ID приложения в консоли RuStore
(`RUSTORE_CONSOLE_APP_ID = 2063801567`, выдан 2026-12-09) подставлен в `gradle.properties`
и `@string/rustore_console_app_id` — биллинг активен. Серверная валидация покупок
(`POST /api/premium/validate`, `/api/premium/sync`) использует `RUSTORE_KEY_ID/SERVICE_KEY`
на бэкенде.

## Тесты

```
gradlew :app:testDebugUnitTest            # unit-тесты
gradlew :app:connectedDebugAndroidTest    # instrumented (нужно устройство/эмулятор)
```

Часть instrumented-тестов ходит в живой API и включается аргументом `-PliveApi=true`.