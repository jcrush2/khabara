# Khabara Android Wrapper (GitHub Actions) — v2

Исправленный проект Android-оболочки для **https://khabara.ru**:
- В `.github/workflows/build-apk.yml` зафиксирован **Gradle 8.7** (под AGP 8.5.2), обновлён `actions/setup-java@v5` и исправлены YAML-отступы.
- В `RssNotificationWorker.kt` исправлена ошибка `return` внутри `use {}` и убраны лишние импорты.
- В `MainActivity.kt` и `AdBlocker.kt` очищены неиспользуемые импорты.
- Сохранены все иконки, логотип, офлайн-заглушка (`offline.html`), кнопки навигации и отключение скриптов/рекламы/попапов.

## Сборка через GitHub Actions
1. Загрузите содержимое архива в корень репозитория (с заменой старых файлов).
2. Откройте **Actions** → **Build Khabara APK** → **Run workflow**.
3. Скачайте готовый `app-debug.apk` из раздела **Artifacts** (`khabara-debug-apk`).
