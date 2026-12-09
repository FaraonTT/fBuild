# fBuild Builder — Android-приложение

Kotlin + Jetpack Compose. Min SDK 24, Target/Compile SDK 34, JDK 17.

## Сборка через Android Studio (рекомендуется)

1. Установите [Android Studio](https://developer.android.com/studio) (Hedgehog или новее).
2. Откройте папку `android/` как проект.
3. Дождитесь синхронизации Gradle (зависимости скачаются автоматически).
4. Нажмите **Run ▶** или **Build → Build APK(s)**.

## Сборка через командную строку

Требуется JDK 17 и Android SDK (platforms;android-34, build-tools;34.0.0).

```bash
cd android
export ANDROID_HOME=$HOME/Android/Sdk   # путь к SDK
# если gradle-wrapper отсутствует — сгенерируйте его:
gradle wrapper --gradle-version 8.7
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Release-сборка (подпись вашим keystore):

```bash
./gradlew assembleRelease
# укажите signingConfigs в app/build.gradle.kts
```

## Сборка через GitHub Actions

Workflow [`.github/workflows/build-apk.yml`](../.github/workflows/build-apk.yml) собирает debug-APK при каждом push и загружает его как артефакт.

## Как пользоваться

1. **Главная** — список ваших приложений. Кнопка **+** создаёт новый проект.
2. **Источник** — выберите URL / HTML-код / HTML-файл / ZIP.
3. **Настройки** — вкладки «Идентичность», «Внешний вид», «WebView», «Навигация», «Разрешения», «Дополнительно».
4. **Предпросмотр** — живой WebView с применёнными настройками.
5. **Открыть** — режим Runtime: приложение работает как готовое standalone.
6. **Экспорт** (меню проекта):
   - **Android-проект (ZIP)** — готовый Kotlin-проект с вашим package ID, настройками и GitHub Actions workflow для автоматической сборки APK;
   - **Конфигурация (JSON)** — для переноса/шаринга;
   - **HTML-бандл (ZIP)** — сайт + конфиг.

## Импорт конфигурации

Меню на главном экране → «Импорт конфигурации» → выберите JSON, экспортированный ранее.

## Структура кода

| Файл | Назначение |
|---|---|
| `data/Project.kt` | Модель проекта (~60 настроек) + сериализация JSON |
| `data/ProjectRepository.kt` | Хранение проектов (DataStore) |
| `data/ZipImporter.kt` | Распаковка ZIP / импорт HTML / иконок |
| `data/Exporter.kt` | Экспорт ZIP-проекта, JSON, HTML-бандла, шаринг |
| `data/ProjectGenerator.kt` | Генератор standalone Android-приложения из проекта |
| `runtime/WebViewEngine.kt` | Настройка WebView по параметрам проекта |
| `runtime/RuntimeActivity.kt` | Standalone-режим (готовое приложение) |
| `ui/HomeScreen.kt` | Список проектов, создание, импорт, экспорт |
| `ui/EditorScreen.kt` | Редактор настроек (7 вкладок) |
| `ui/PreviewScreen.kt` | Живой предпросмотр |
| `ui/components/SettingsComponents.kt` | Компоненты настроек (цвет, свитч, дропдаун…) |
