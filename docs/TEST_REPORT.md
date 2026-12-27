# Отчёт о тестировании семестровой работы «Погода»

Дата проверки: 27.12.2026.

## Окружение

- эмулятор Android 8.0 (API 26), `semester-test`, `sdk_phone_x86_64`,
  1080 × 1920, 420 dpi, английская системная локаль;
- JDK 17, Gradle 9.6.0, Android Gradle Plugin 9.5.3, Kotlin/Compose plugin
  2.5.0, Compose BOM 2026.09.00;
- Room 2.7.1 (`room-runtime`, `room-ktx`, KSP `room-compiler`), KSP 2.3.16;
- Retrofit 2.11.0, OkHttp 4.12.0,
  `retrofit2-kotlinx-serialization-converter` 1.0.0,
  kotlinx.serialization-json 1.8.0;
- Navigation Compose 2.8.5, Lifecycle/ViewModel 2.8.7, Material 3,
  Material Icons Extended;
- JUnit 4.13.2, `kotlinx-coroutines-test` 1.10.1, AndroidX Test JUnit 1.2.1,
  Espresso 3.6.1;
- настоящие HTTP-запросы к Open-Meteo Geocoding API и Forecast API.

Финальные команды (после всех исправлений):

```powershell
cd Weather
.\gradlew.bat assembleDebug testDebugUnitTest connectedDebugAndroidTest
```

Итог: `BUILD SUCCESSFUL`, **23 JVM-теста** и **11 инструментальных тестов**,
всего **34 из 34**, 0 ошибок, 0 пропусков.

## Сводка

| Вид | Класс | Тестов | Результат |
|---|---|---:|---|
| JVM | `WeatherCodeTest` | 3 | 3/3 |
| JVM | `WeatherFormattersTest` | 4 | 4/4 |
| JVM | `WeatherDtoMappingTest` | 2 | 2/2 |
| JVM | `HomeViewModelTest` | 4 | 4/4 |
| JVM | `SearchViewModelTest` | 5 | 5/5 |
| JVM | `DetailsViewModelTest` | 5 | 5/5 |
| Инструментальные | `WeatherDaoTest` | 5 | 5/5 |
| Инструментальные | `OfflineFirstWeatherRepositoryTest` | 6 | 6/6 |
| **Итого** | **8 классов** | **34** | **34/34** |

Машиночитаемые XML-отчёты скопированы в `docs/tests/`.

## JVM-тесты

### `com.example.weather.WeatherCodeTest` — 3

- `wmoCodes_mapToRussianDescriptionsAndKinds` — коды 0, 3, 45, 65, 75, 95
  дают ожидаемые русские описания и `WeatherKind`.
- `unknownCode_isHandledWithoutException` — код 404 → «Неизвестная погода»,
  `WeatherKind.UNKNOWN`.
- `differentCodes_haveDifferentDescriptions`.

Отчёт: [tests/weather-code-unit-tests.xml](tests/weather-code-unit-tests.xml).

### `com.example.weather.WeatherFormattersTest` — 4

- `temperature_roundsAndUsesTypographicMinus` — `−4.2 → −4°`,
  `−0.4 → 0°`, `12.6 → 13°`.
- `decimal_usesRussianComma` — `5.4 → 5,4`, `12.345 → 12,35`.
- `dateAndTime_areFormattedInRussian` — `08:59`, `Вс`, `27 дек.`.
- `updatedAt_detectsTodayYesterdayAndOlderDate` — проверка сегодня/вчера/
  более ранней даты и времени в локальном часовом поясе.

Отчёт: [tests/weather-formatters-unit-tests.xml](tests/weather-formatters-unit-tests.xml).

### `com.example.weather.WeatherDtoMappingTest` — 2

- `forecastJson_mapsCurrentNext24HoursAndSevenDays` — разбор реалистичного
  JSON Open-Meteo: текущая температура −1°, ощущаемая −4.2°, влажность 90,
  ветер 5.4, код 3; часовой ряд отбрасывает 14:00 (раньше текущего 15:00) и
  оставляет 15:00 и 16:00; дневной ряд содержит 27 и 28 декабря, код 77,
  восход/закат.
- `geocodingJson_mapsLocalizedNameAndGracefullyHandlesMissingSections` —
  обрезка пробелов в « Москва », строка региона «Москва, Россия»,
  `countryCode=RU`; пустой объект вместо прогноза → `toDomain()` возвращает
  `null`, а не исключение.

Отчёт: [tests/weather-mapping-unit-tests.xml](tests/weather-mapping-unit-tests.xml).

### `com.example.weather.HomeViewModelTest` — 4

Использует `UnconfinedTestDispatcher` и `FakeWeatherRepository`.

- `cachedCities_areShownAndRefreshedAutomatically` — кэшированный город
  сразу в состоянии, `isInitialLoading=false`, вызван один refresh.
- `failedRefresh_keepsCachedWeatherAndShowsError` — при `NETWORK` карточка с
  прогнозом остаётся, `error=NETWORK`; `ErrorShown` очищает ошибку.
- `refreshAllEvent_refreshesEverySavedCity` — `RefreshAll` вызывает refresh
  для обоих городов.
- `successfulRefresh_clearsPreviousNetworkError` — после ошибки успешный
  refresh очищает устаревший баннер/ошибку.

Отчёт: [tests/weather-home-viewmodel-unit-tests.xml](tests/weather-home-viewmodel-unit-tests.xml).

### `com.example.weather.SearchViewModelTest` — 5

Использует `StandardTestDispatcher`, общий планировщик с `runTest`,
виртуальное время.

- `query_isDebouncedAndProducesResults` — через 449 мс запроса нет, через
  451 мс — один запрос, результаты и `hasSearched=true`.
- `blankQuery_clearsPreviousResultsWithoutNewRequest`.
- `networkError_showsErrorAndRetryLoadsResults` — первая попытка `NETWORK`,
  `Retry` делает второй запрос и загружает результаты.
- `addCity_reportsSuccessThenDuplicateWithoutSecondInsert` — `CITY_ADDED`
  после первого добавления; после появления координат в потоке повторное
  нажатие даёт `ALREADY_SAVED` и не вызывает репозиторий второй раз.
- `addCityError_isExposedInState` — `STORAGE` показывается в `error`,
  спиннер добавления снимается, `ErrorShown` очищает ошибку.

Отчёт: [tests/weather-search-viewmodel-unit-tests.xml](tests/weather-search-viewmodel-unit-tests.xml).

### `com.example.weather.DetailsViewModelTest` — 5

- `cachedForecast_isShownAndRefreshedOnOpen`.
- `failedRefreshWithCache_setsOfflineNoticeAndKeepsWeather` — при ошибке с
  кэшем `isUsingCache=true`, погода не теряется.
- `failedRefreshWithoutCache_showsErrorAndNoWeather` — без кэша ошибка
  остаётся для полноэкранного состояния.
- `deleteSuccess_setsDeletedAndCallsRepository`.
- `deleteFailure_keepsCityAndShowsStorageError`.

Отчёт: [tests/weather-details-viewmodel-unit-tests.xml](tests/weather-details-viewmodel-unit-tests.xml).

## Инструментальные тесты

### `com.example.weather.WeatherDaoTest` — 5

Настоящая in-memory Room (`Room.inMemoryDatabaseBuilder(...).allowMainThreadQueries()`),
`runBlocking`, `Flow.first()`:

- `insertCity_generatesIdAndCanBeFoundByCoordinates`;
- `insertCity_ignoresDuplicateCoordinates` — второй `insert` с теми же
  координатами возвращает `-1`, в таблице один город;
- `observeCities_returnsCitiesSortedByName` — Казань, Москва, Сочи;
- `upsertSnapshot_replacesCachedPayloadAndTimestamp` — повторный снимок
  заменяет JSON и `updatedAt`, строка одна;
- `deleteCity_cascadesSnapshotAndRemovesCityFromFlows` — удаление города
  удаляет снимок по внешнему ключу, оба Flow пусты.

### `com.example.weather.OfflineFirstWeatherRepositoryTest` — 6

Настоящая in-memory Room + настроенный `Json` (тот же конфиг, что в
`DefaultAppContainer`) + подставные `GeocodingApiService` и
`ForecastApiService`. Фиксированный `TimeProvider` позволяет проверить
`updatedAt`.

- `refreshSuccess_storesSnapshotInRoomAndEmitsDomainForecast` — прогноз
  температура −3.5, код 71; репозиторий передал в API координаты
  55.75204/37.61781; Flow отдаёт −3.5, 71, два часа, `updatedAt=1000`.
- `networkFailure_keepsOldCacheAndErrorIsTyped` — после успешного снимка
  `IOException` даёт `AppError.NETWORK`, старый прогноз −1° и `updatedAt=1000`
  остаются.
- `reopenedRepositoryWithoutNetwork_stillReadsCachedForecast` — после
  успешного сохранения создаётся новый экземпляр репозитория с тем же Room
  и отключённой сетью; refresh возвращает `NETWORK`, но чтение города и
  прогноза из кэша успешно, старые данные не затёрты (ключевой критерий
  оффлайн-режима).
- `searchCities_mapsLocalizedGeocodingResultsAndBlankQuerySkipsApi` — имя
  « Казань » обрезается, регион «Татарстан, Россия», код `RU`; пустой запрос
  возвращает пустой список и не увеличивает счётчик вызовов API.
- `duplicateCity_returnsExistingIdAndDeleteRemovesCache` — повторное
  добавление возвращает тот же `id`; удаление убирает город и прогноз;
  refresh удалённого города → `NOT_FOUND`.
- `invalidForecastResponse_returnsDataErrorAndKeepsCache` — пустой ответ
  прогноза без `current` даёт `AppError.DATA`, старый снимок и его
  `updatedAt` сохраняются.

Отчёт:
[tests/weather-room-offline-instrumented-tests.xml](tests/weather-room-offline-instrumented-tests.xml).

## Ручная проверка на эмуляторе

Установлен `app-debug.apk`, приложение запущено на чистом хранилище.

### Поиск и сохранение городов

1. Главный экран: «Погода / Прогноз для ваших городов», пустое состояние
   «Добавьте первый город», пояснение про доступность сохранённых данных без
   интернета, кнопка «Найти город». Кнопка обновления вверху отключена без
   городов. Скриншот `Home_empty`.
2. «Найти город» открывает «Поиск города»: поле «Название города»,
   подсказка, популярные запросы «Москва», «Санкт-Петербург», «Казань»,
   «Сочи». Скриншот `Search_hint`.
3. В поле введено `Moscow` (латиница через `adb`, чтобы проверить запрос на
   английском). После debounce и реального запроса `geocoding-api.open-meteo.com`
   появились 20 результатов на русском: «Москва / Москва, Россия»,
   «Москва / Айдахо, США», «Москва / Пенсильвания, США» и др. Нажатие
   «Добавить» у первого результата сменило кнопку на «В избранном», показало
   Snackbar «Город добавлен в избранное». Скриншот `Search_results` снят с
   клавиатурой скрытой.
4. Возврат «Назад»: главный экран показал Москву — `−1°`, «Пасмурно»,
   «Ощущается как −5°», «Макс. −1° · Мин. −3°», «Обновлено: 12:26».
   Это реальный ответ Forecast API, а не подставные данные.
5. Аналогично добавлены `Kazan` → «Казань / Татарстан, Россия» (`−3°`,
   «Пасмурно») и `Sochi` → «Сочи / Краснодарский край, Россия» (`12°`,
   «Переменная облачность»). Главный экран: три карточки, сортировка по
   названию — Казань, Москва, Сочи. Скриншот `Home_list`.

### Подробный прогноз

1. Нажата карточка Москвы. Hero-карточка: «Москва / Москва, Россия»,
   `−1°`, «Пасмурно», «Ощущается как −5°», «Макс. −1° · Мин. −3°»,
   «Восход 08:59 · Закат 16:01».
2. Метрики: влажность `90%`, ветер `6,1 км/ч`, осадки `0,0 мм`.
3. Почасовой ряд «Ближайшие 24 часа»: 16:00 `−1°`, 17:00 `−2°`, 18:00
   `−2°`, 19:00 `−2°` с иконками облачности и вероятностью осадков.
   Скриншот `Details_top`.
4. После прокрутки: «Прогноз на 7 дней», строки 27 дек. (Вс, Туман, 0%,
   −1°/−3°), 28 дек. (Пн, Снежные зёрна, 68%, −1°/−2°), 29 дек. (Вт,
   Снежные зёрна, 58%, 0°/−2°), 30 дек. (Ср, 25%), 31 дек. (Чт, Пасмурно,
   12%), 1 янв. (Пт, Небольшой снег, 69%) и далее. Скриншот `Details_daily`.
5. Прокруткой проверено, что достижимы нижние строки и строка «Обновлено:
   сегодня, …» / «Данные: Open-Meteo» (список не обрезан).

### Оффлайн-режим

1. Получены права root для `adbd`, включён авиарежим broadcast-командой,
   выполнены `svc wifi disable` и `svc data disable`. `dumpsys wifi`
   подтвердил `Wi-Fi is disabled`.
2. Процесс `com.example.weather` принудительно остановлен, затем запущен
   заново. Главный экран **сразу после холодного старта без сети** показал
   все три города с температурами, описаниями, максимумом/минимумом и
   прежним временем обновления (12:27). Внизу Snackbar «Нет подключения к
   интернету. Проверьте сеть.» с действиями «Повторить» и закрытия.
   Скриншот `Home_offline`.
3. Без сети открыта Москва: показан сохранённый подробный прогноз (текущая
   погода, метрики, почасовой ряд), оранжевый баннер «Нет сети — показан
   сохранённый прогноз» и Snackbar с ошибкой сети. Падения нет, данные
   совпадают с полученными ранее. Скриншот `Details_offline`.
4. Авиарежим выключен, `svc wifi enable`, `svc data enable`; `dumpsys wifi`
   подтвердил `Wi-Fi is enabled`. Нажата кнопка обновления в `TopAppBar`
   деталей. Через несколько секунд баннер и Snackbar исчезли, экран
   перерисовался свежим прогнозом. Это подтверждает полный цикл
   `кэш → сетевая ошибка → восстановление сети → обновление`.

### Удаление и повторный запуск

1. На деталях Сочи нажата корзина. Появился `AlertDialog`: «Удалить город? /
   Город «Сочи» и сохранённый прогноз будут удалены с устройства. / Отмена /
   Удалить». Скриншот `Delete_dialog`.
2. Подтверждение «Удалить» вернуло к списку: остались Казань и Москва.
   Snackbar о старой сетевой ошибке на главном экране был связан с
   предыдущим оффлайн-состоянием; после успешного ручного обновления он
   очищается, а после `force-stop`/повторного запуска главный экран сразу
   показал Казань и Москву без ошибки. Сочи не вернулся — удаление и
   каскадный снимок сохранены в SQLite.
3. В `logcat` финальных прогонов нет `FATAL EXCEPTION`/падений
   `com.example.weather`; активность — `com.example.weather/.MainActivity`.

## Найденные при живом тестировании проблемы и исправления

1. **Неизвестные ключи JSON Open-Meteo.** Изначально конвертер Retrofit
   создавался через `Json.asConverterFactory(...)`, то есть с
   `Json.Default`, а не с настроенным экземпляром. Живой поиск вернул
   `JsonDecodingException: Encountered an unknown key 'elevation'` и
   `AppError.DATA`. Исправлено на
   `json.asConverterFactory("application/json".toMediaType())`; для
   `toMediaType()` добавлена явная зависимость OkHttp 4.12.0 (Retrofit
   подтягивал OkHttp 3.14.9, где этого расширения нет). После пересборки
   живой поиск и прогноз заработали.
2. **Устаревшая сетевая ошибка на главном экране.** Если пользователь ушёл с
   главного экрана во время показа Snackbar об оффлайн-ошибке, ошибка могла
   остаться в `HomeUiState` и после восстановления сети. Успешный
   `refreshCity` теперь очищает `error`; добавлен тест
   `successfulRefresh_clearsPreviousNetworkError` (JVM-тестов стало 23).
3. **Диагностика репозитория.** В `safely` добавлено `Log.w` с причиной
   ошибки (тег `WeatherRepository`), что позволило увидеть исходное
   исключение конвертера и полезно при отладке; UI по-прежнему получает
   только типизированный `AppError`.

## Ограничения проверки

- Ручной прогон выполнен на одном эмуляторе Android 8.0 (API 26). Другие
  версии Android и физические устройства не проверялись.
- Тестовые названия городов вводились латиницей через `adb shell input text`
  (он не передаёт кириллицу). API вызывался с `language=ru`, поэтому все
  отображаемые названия и описания — русские; ввод с клавиатуры устройства
  поддерживает любой язык.
- Кэш хранит последний успешный снимок, история и фоновая синхронизация не
  реализованы и не требуются заданием.
