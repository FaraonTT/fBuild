# fBuild

**fBuild Builder** — open-source Android-приложение (Kotlin + Jetpack Compose), которое позволяет собирать собственные Android-приложения из **HTML / URL / ZIP** с полной кастомизацией настроек — прямо с телефона, без Android Studio.

## Возможности

- **Источники контента**
  - URL (любой сайт)
  - HTML-код (встроенный редактор)
  - HTML-файл (импорт с устройства)
  - ZIP-архив с готовым сайтом/приложением (распаковка на устройстве, защита от Zip-Slip)

- **Полная кастомизация**
  - Идентичность: название, package ID, версия, описание, автор
  - Иконка: эмодзи-пресеты, свой цвет, своё изображение
  - Сплэш-экран: цвет, логотип, текст, длительность
  - Тема: светлая/тёмная/системная, цвета (основной, фон, статус-бар, навигация)
  - Полный экран, скрытие системных баров, ориентация, keep screen on
  - WebView: JavaScript, DOM Storage, доступ к файлам, зум, mixed content, safe browsing, third-party cookies, кэш, кастомный User-Agent, pull-to-refresh, офлайн-страница
  - Навигация: верхняя/нижняя панель, поведение кнопки «назад»
  - Разрешения: камера, микрофон, геолокация, хранилище, уведомления, контакты, телефон
  - Продвинутое: инжекция CSS/JS, кастомные HTTP-заголовки, AdMob App ID, Analytics ID

- **Живой предпросмотр** — WebView с применёнными настройками проекта
- **Режим Runtime** — приложение работает как готовое standalone-приложение
- **Экспорт**
  - Готовый Android-проект (Kotlin) для сборки APK — с GitHub Actions workflow
  - Конфигурация JSON (импорт/экспорт/шаринг)
  - HTML-бандл (ZIP)

## Структура

```
android/            — Android-приложение fBuild Builder (Kotlin, Compose)
  app/src/main/java/com/fbuild/builder/
    data/           — модель проекта, хранилище, импорт ZIP, экспорт, генератор кода
    runtime/        — WebView-движок и standalone-режим (RuntimeActivity)
    ui/             — экраны: список проектов, редактор, предпросмотр
.github/workflows/  — сборка APK через GitHub Actions
```

## Сборка

Подробная инструкция — в [`android/README.md`](android/README.md).

Кратко: откройте папку `android/` в Android Studio (или выполните `./gradlew assembleDebug` при установленном Android SDK + JDK 17) — APK соберётся в `android/app/build/outputs/apk/debug/`.

## Лицензия

Apache License 2.0 — см. файл [LICENSE](LICENSE).
