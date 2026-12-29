# Khabara Android Wrapper (GitHub Actions)

Готовый проект Android-оболочки для сайта **https://khabara.ru**:
- Кнопки **Назад / Вперёд / Обновить** + свайп вниз + аппаратная кнопка «Назад».
- Иконка приложения и логотип собраны из приложенного изображения.
- **Отключены скрипты и всплывающие окна** (`javaScriptEnabled = false`, `setSupportMultipleWindows(false)`), плюс блокировка рекламных и аналитических запросов (`AdBlocker.kt`).
- **Заглушка при недоступности сайта** (`app/src/main/assets/offline.html`).
- **Уведомления из RSS** (`https://khabara.ru/rss.xml`) через `WorkManager` (`RssNotificationWorker.kt`).

## Сборка через GitHub Actions
1. Создайте репозиторий на GitHub и загрузите содержимое архива в корень.
2. Перейдите во вкладку **Actions** -> **Build Khabara APK** -> **Run workflow**.
3. После сборки скачайте артефакт `khabara-debug-apk` (`app-debug.apk`).
