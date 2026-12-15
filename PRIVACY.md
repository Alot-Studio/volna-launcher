# Политика конфиденциальности — Волна Лаунчер (Volna Launcher)

**Русская версия** · **[English Version below](#privacy-policy--volna-launcher-english)**

**Дата вступления в силу:** 15 декабря 2026 г.  
**Приложение:** Волна Лаунчер (`studio.alot.volna.launcher`)  
**Разработчик:** [Alot Studio](https://alot.studio)  
**Открытый исходный код:** [`https://github.com/Alot-Studio/volna-launcher`](https://github.com/Alot-Studio/volna-launcher)

---

## 1. Главное в двух словах

**«Волна Лаунчер» не собирает, не хранит на внешних серверах, не продаёт и никому не передаёт ваши личные данные.**

В приложении нет рекламы, нет аналитических и трекинговых SDK, нет регистрации аккаунтов и нет собственных облачных серверов. Все настройки, заметки, список приложений и обрабатываемые на экране данные остаются исключительно в памяти вашего устройства. Поскольку исходный код проекта полностью открыт под лицензией Apache 2.0, это легко проверить в любой момент.

---

## 2. Как используются разрешения Android (строго на вашем устройстве)

Все чувствительные разрешения в «Волна Лаунчер» **необязательны**. Лаунчер работает сразу после установки, а дополнительные функции включаются только по вашему явному выбору:

| Разрешение / служба | Зачем используется (только локально на телефоне) | Передача в сеть |
| :--- | :--- | :--- |
| **Календарь** (`READ_CALENDAR`, по желанию) | Отображает ближайшие встречи из системного календаря Android на главном экране и извлекает из описания встречи кнопку быстрого входа на онлайн-звонок или вебинар. Только чтение — приложение никогда не изменяет и не удаляет события. | **Никогда** |
| **Контакты** (`READ_CONTACTS`, по желанию) | Позволяет находить контакты в поиске лаунчера и подставлять имя к скопированному номеру телефона локально на устройстве. | **Никогда** |
| **Микрофон** (`RECORD_AUDIO`, по желанию) | Записывает короткий голосовой фрагмент (до 40 секунд) исключительно в момент нажатия вами кнопки микрофона для локального офлайн-распознавания речи прямо на процессоре телефона (`sherpa-onnx`). Аудиозаписи никуда не отправляются и не сохраняются после распознавания. | **Никогда** |
| **Доступ к уведомлениям** (`NotificationListenerService`, по желанию) | Показывает счётчики и предпросмотр новых сообщений рядом с избранными приложениями, позволяет отложить уведомления на 1 час, управлять текущим аудиоплеером и видеть подсказки активного маршрута навигатора на главном экране. Содержимое уведомлений не записывается в логи и не покидает телефон. | **Никогда** |
| **Специальные возможности** (`AccessibilityService`, по желанию) | Используется **только** для выполнения двух стандартных жестов домашнего экрана по вашему действию: блокировки экрана двойным касанием (`GLOBAL_ACTION_LOCK_SCREEN`) и раскрытия шторки уведомлений (`GLOBAL_ACTION_NOTIFICATIONS`). Служба **не читает** текст с экрана, не анализирует содержимое чужих окон, не перехватывает ввод и не передаёт данные. Приложение не является специализированным средством для людей с ограниченными возможностями (`isAccessibilityTool = false`). | **Никогда** |
| **Буфер обмена** (локальная проверка) | При возвращении на главный экран приложение локально в оперативной памяти проверяет, не скопирован ли телефонный номер, адрес или ссылка, чтобы предложить быстрые кнопки действия (звонок, чат, маршрут в картах). Буфер обмена никуда не отправляется. | **Никогда** |
| **Интернет** (`INTERNET`) | Используется **только по вашему явному нажатию** для разового скачивания открытой офлайн-модели распознавания речи (с публичного репозитория GitHub). В фоновом режиме приложение не совершает сетевых запросов. Если вы открываете поисковый запрос в браузере (Google / Яндекс) или переходите по ссылке, открывается выбранный вами браузер или приложение. | Только скачивание модели по запросу |
| **Биометрия / экран блокировки** (`USE_BIOMETRIC`) | Позволяет защитить скрытые приложения системной проверкой отпечатка пальца или кода блокировки Android. Биометрические данные обрабатываются самой ОС Android и недоступны приложению. | **Никогда** |
| **Виджеты, шторка, удаление приложений и виброотклик** (`BIND_APPWIDGET`, `EXPAND_STATUS_BAR`, `REQUEST_DELETE_PACKAGES`, `VIBRATE`) | Стандартные системные функции домашнего экрана: размещение выбранных вами виджетов Android, открытие системной шторки уведомлений, вызов стандартного системного окна удаления приложения и тактильный отклик. | **Никогда** |

---

## 3. Взаимодействие с приложениями-компаньонами (`VolnaPluginContract v1`)

Если на вашем устройстве установлены совместимые приложения-компаньоны (например, напоминания), обмен карточками виджетов между ними и «Волной» происходит локально внутри Android только после вашего явного разрешения для конкретного приложения в настройках лаунчера.

---

## 4. Хранение, резервные копии и удаление данных

- Все ваши настройки (избранные приложения, папки, цветовая тема, правила тихих каналов уведомлений) хранятся только во внутренней памяти приложения на вашем смартфоне.
- Вы можете экспортировать настройки в локальный JSON-файл резервной копии на своём устройстве и распоряжаться им самостоятельно.
- **Как полностью удалить все данные:** откройте системные *Настройки Android → Приложения → Волна Лаунчер → Хранилище и кэш → Очистить хранилище* либо удалите приложение с телефона. Поскольку у нас нет серверов и аккаунтов, после этого никаких копий ваших данных нигде не остаётся.

---

## 5. Защита детей

«Волна Лаунчер» подходит для пользователей любого возраста, не содержит встроенных покупок, рекламы, чатов или немодерируемого сетевого контента и не собирает персональные данные детей или взрослых.

---

## 6. Изменения и контакты

Если в будущих версиях приложения появятся новые функции, требующие уточнения настоящей политики, обновлённый текст будет опубликован по этому же адресу в открытом репозитории проекта до выхода обновления.

По любым вопросам вы можете связаться с командой **Alot Studio**:
- Сайт разработчика: [https://alot.studio](https://alot.studio)
- Обращения и вопросы на GitHub: [https://github.com/Alot-Studio/volna-launcher/issues](https://github.com/Alot-Studio/volna-launcher/issues)

---
---

# Privacy Policy — Volna Launcher (English)

**Effective date:** December 15, 2026  
**Application:** Volna Launcher (`studio.alot.volna.launcher`)  
**Developer:** [Alot Studio](https://alot.studio)  
**Open-Source Repository:** [`https://github.com/Alot-Studio/volna-launcher`](https://github.com/Alot-Studio/volna-launcher)

## 1. Summary

**Volna Launcher does not collect, store on external servers, sell, or share any personal or sensitive user data.**

The app contains zero ads, zero analytics or crash-reporting SDKs, zero user accounts, and zero developer-operated cloud servers. Every preference, note, and on-screen signal stays strictly on your device. Because Volna Launcher is 100% open-source under the Apache License 2.0, anyone can inspect and verify its behavior directly in the source code.

## 2. How Optional Android Permissions Are Used (Strictly On-Device)

Every sensitive permission in Volna Launcher is **optional** and requested only when you choose to enable the corresponding feature:

- **Calendar (`READ_CALENDAR`, optional):** Reads upcoming events from your local Android Calendar provider to display your schedule card and extract 1-tap video-call / webinar join links on the home screen. Read-only; calendar data never leaves your device.
- **Contacts (`READ_CONTACTS`, optional):** Allows local contact search and matching a phone number to a saved contact name on your device. Contact data is never uploaded or shared.
- **Microphone (`RECORD_AUDIO`, optional):** Captures up to 40 seconds of audio solely when you tap the microphone button to transcribe speech into text locally on your phone's processor via `sherpa-onnx`. Audio is processed in memory, never transmitted over the internet, and discarded immediately after transcription.
- **Notification Access (`NotificationListenerService`, optional):** Displays notification counts, inline message previews, 1-hour snooze, active media playback controls, and live navigation cues on your home screen. Notification contents are never logged to disk or sent anywhere.
- **Accessibility Service (`AccessibilityService`, optional):** Used **exclusively** to perform two user-triggered home-screen gestures: double-tap to lock the screen (`GLOBAL_ACTION_LOCK_SCREEN`) and swipe to expand the Android notification shade (`GLOBAL_ACTION_NOTIFICATIONS`). The service **never** reads screen text, never inspects third-party UI hierarchies, never captures keystrokes, and never transmits data (`isAccessibilityTool = false`).
- **Clipboard (local in-memory check):** When returning to the home screen, Volna checks clipboard format locally in RAM to offer 1-tap call, chat, or map shortcuts for copied phone numbers, addresses, or URLs. Clipboard contents never leave your device.
- **Internet (`INTERNET`):** Used **solely upon explicit user action** to download the open-source offline speech recognition model archive from GitHub. Volna performs zero background network requests, telemetry pings, or tracking calls.
- **Biometrics (`USE_BIOMETRIC`) & Standard Launcher Capabilities (`BIND_APPWIDGET`, `EXPAND_STATUS_BAR`, `REQUEST_DELETE_PACKAGES`, `VIBRATE`):** Used exclusively for OS-handled biometric unlocking of hidden apps, hosting user-selected Android widgets, opening the system notification shade, invoking Android's standard uninstall confirmation dialog, and tactile haptics.

## 3. Data Storage, Backups & Deletion

All launcher preferences are stored locally inside the app's private storage on your Android device. You can erase 100% of stored data at any time via **Android Settings → Apps → Volna Launcher → Storage & cache → Clear storage** or by uninstalling the application. No server-side data exists to delete.

## 4. Children's Privacy

Volna Launcher is safe for all ages, contains no ads or in-app purchases, and collects no personal information from anyone, including children.

## 5. Contact Us

If you have questions about this Privacy Policy, please reach **Alot Studio** via:
- Website: [https://alot.studio](https://alot.studio)
- GitHub Issues: [https://github.com/Alot-Studio/volna-launcher/issues](https://github.com/Alot-Studio/volna-launcher/issues)
