# Практичні роботи №1–4 (практичні заняття 1–16)

**Дисципліна:** Розробка програмного забезпечення мобільних пристроїв
**Виконав:** Гребенюк Ярослав Володимирович, група ТВ-31
**Тема варіанту:** вітрова електростанція (ВЕС) з моніторингом і прогнозуванням потужності

## Структура
| Модуль | Зміст |
|---|---|
| `core` | спільна тема (MaterialTheme), перемикач режимів `DisplayModeSelector`, модель турбіни `WindTurbineModel`, зображення турбіни |
| `practical_1` | ПЗ1: перший застосунок на Compose — показники ВЕС, кнопка оновлення, анімація значень |
| `practical_2` | ПЗ2: Gradle, розрахунок потужності `P = 0,5·ρ·A·v³·Cp`, логіка в пакеті `data`, графік P(v) |
| `practical_3` | ПЗ3: composable-функції, Column/Row/Box, текст, зображення, кнопки режимів, адаптивний layout |
| `practical_4` | ПЗ4: екрани авторизації та реєстрації, валідація, стан завантаження |
| `practical_5` | ПЗ5: головне меню і навігація (Navigation Compose, аргументи, SavedStateHandle) |
| `practical_6` | ПЗ6: форми введення, валідація, підказки, асинхронна перевірка |
| `practical_7` | ПЗ7: MVVM — ViewModel, StateFlow, LiveData, корутини, стани UI |
| `practical_8` | ПЗ8: Room — 3 таблиці, зв'язки, агрегація, offline-first репозиторій |
| `network` | ПР3: Retrofit + Gson + OkHttp, mock-сервер API диспетчерської, JWT-токени |
| `practical_9` | ПЗ9: Repository і Data Source (JSON-файл + REST), кеш, агрегація |
| `practical_10` | ПЗ10: REST API — реальний Open-Meteo + API станцій, повтори, офлайн-кеш |
| `practical_11` | ПЗ11: токен-автентифікація, Interceptor, ролі admin/operator/viewer |
| `practical_12` | ПЗ12: обробка мережевих помилок, Snackbar/діалог, retry, журнал у файлі |
| `geo` | ПР4: енергетичні об'єкти, мапа OpenStreetMap (osmdroid) + офлайн-схема, GPS як Flow |
| `practical_13` | ПЗ13: Flow і Coroutines — filter/map/debounce/catch, combine, retryWhen, shareIn |
| `practical_14` | ПЗ14: LazyColumn, картки, деталі, синхронізація списку з мапою |
| `practical_15` | ПЗ15: пошук, багаторівнева фільтрація, двоступеневе сортування, вибір |
| `practical_16` | ПЗ16: GPS (LocationManager), дозволи, маркери, InfoWindow, відстані |

Кожен застосунок має перемикач: **ДЗ / Базовий / Середній / Просунутий**.

## Запуск
1. Android Studio → *Open* → тека `MobileDev_PR1`, дочекатися Gradle Sync.
2. У списку конфігурацій обрати `practical_1` … `practical_4` і натиснути *Run*.

Тестовий обліковий запис у ПЗ4: `operator` / `wind2024`. У ПЗ11: `admin`/`admin123`, `operator`/`wind2024`, `viewer`/`view2024`.

Скриншоти всіх екранів (тека `screenshots/`) згенеровано тестами Paparazzi: `gradle recordPaparazziDebug`.
