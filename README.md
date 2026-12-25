# Практичні роботи №1–6 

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
| `sensors` | ПР5: потоки сенсорів телефону (SensorManager), телеметрія батареї (температура, напруга, струм), імітатор |
| `practical_17` | ПЗ17: сенсори в реальному часі, панель моніторингу з порогами, фільтром і сортуванням |
| `practical_18` | ПЗ18: локальні сповіщення, канали, WorkManager, дії в сповіщеннях, імітація push (FCM JSON) |
| `practical_19` | ПЗ19: графіки енергоспоживання на Canvas — лінійний, стовпчиковий, комбінований, масштаб, підказки |
| `practical_20` | ПЗ20: власні Compose-компоненти — рівень нахилу, шкала, векторний компас, індикатор вібрації |
| `npp` | ПР6 (варіант 4 — АЕС з радіаційним моніторингом): тема світла/темна, моделі постів ПРК і енергоблоків, генератор даних, аналіз фону, шкала дозиметра |
| `practical_21` | ПЗ21: анімації — spring, updateTransition, AnimatedContent, Animatable, нескінченний «пульс»; дозиметричний дашборд |
| `practical_22` | ПЗ22: CSV і JSON (Gson) у внутрішньому сховищі, обробка помилок, фільтр за періодом, графіки |
| `practical_23` | ПЗ23: фото й документи (Photo Picker, SAF, камера), перевірка типу за вмістом, PdfRenderer, DOCX, кеш мініатюр |
| `practical_24` | ПЗ24: PDF-звіти (PdfDocument) — таблиці, графіки, багатосторінковий звіт зі змістом, асинхронна генерація |
| `practical_25` | ПЗ25: unit-, інтеграційні, асинхронні та UI-тести (JUnit, coroutines-test, Robolectric, Compose UI Test), покриття JaCoCo |
| `practical_26` | ПЗ26: моніторинг CPU, пам'яті, батареї, мережі, сховища в окремих потоках; світла/темна тема зі збереженням |
| `practical_27` | ПЗ27: release «АЕС-Монітор» — підпис keystore, R8, build flavors demo/full, APK і AAB, самоперевірка, картка Google Play |

## Release-збірка (ПЗ27)
Ключ підпису не зберігається в репозиторії. Створіть його і передайте шлях та паролі через змінні середовища:
```
keytool -genkeypair -keystore npp-release.jks -alias npp -keyalg RSA -keysize 2048 -validity 10000
export NPP_KEYSTORE=$PWD/npp-release.jks NPP_STORE_PASSWORD=... NPP_KEY_PASSWORD=...
gradle :practical_27:assembleFullRelease :practical_27:bundleFullRelease
```
Без ключа release-збірка підписується debug-ключем.

## РГР
Розрахунково-графічна робота — окремий проєкт у теці [`rgr/`](rgr/README.md): застосунок радіаційного моніторингу АЕС (варіант 4).
