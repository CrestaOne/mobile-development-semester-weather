# Семестровая работа по мобильной разработке. Приложение «Погода»

Оригинальное Android-приложение на Jetpack Compose, выполненное по всем
критериям семестровой работы: сетевой клиент **Open-Meteo**, несколько
экранов, **Room-кэш с оффлайн-режимом**, архитектура **MVVM**, Repository как
единственный источник правды, Retrofit, Kotlin Coroutines, `StateFlow`,
типизированная навигация и русскоязычный интерфейс.

Проект: [Weather/](Weather/). Пакет `com.example.weather`, приложение
«Погода», `minSdk = 24`, `targetSdk = 34`, `compileSdk = 37`.

| Список сохранённых городов | Подробный прогноз | Поиск города |
|---|---|---|
| ![Погода: сохранённые города](docs/screenshots/Home_list.png) | ![Погода: подробный прогноз](docs/screenshots/Details_top.png) | ![Погода: результаты поиска](docs/screenshots/Search_results.png) |

## 1. Соответствие критериям семестровой работы

| Критерий | Максимум | Как выполнено |
|---|---:|---|
| Разделение на данные, логику и представление; ViewModel не содержит логики работы с данными, только State и Event | 2 | `data` (Retrofit DTO, Room, репозиторий, DI), `domain` (модели, `AppResult`, WMO-коды), `ui` (экраны, `UiState`, события, `ViewModel`). ViewModel вызывает только методы `WeatherRepository`, не знает о Retrofit и Room |
| ViewModel и State: `UiState` каждого экрана — `data class`, состояние используется при отрисовке, события от UI идут через методы ViewModel | 2 | `HomeUiState`, `SearchUiState`, `DetailsUiState` — `data class`; `HomeEvent`, `SearchEvent`, `DetailsEvent` — sealed-события; UI вызывает `viewModel.onEvent(...)`, состояние собирается `collectAsState()` и `when`/`if` управляют отрисовкой |
| Repository как единственный источник правды, абстрагирующий сеть и кэш | 1 | `WeatherRepository` — интерфейс; `OfflineFirstWeatherRepository` объединяет Room и два Retrofit-сервиса. ViewModel видит только доменные `CityWeather`, `CitySearchResult`, `AppResult` |
| Retrofit/Ktor, корректный API-интерфейс, успех и ошибки через sealed `Result<T>` | 2 | `GeocodingApiService` и `ForecastApiService` с `@GET`/`@Query`; `AppResult<out T>` с `Success` и `Error(AppError, cause)`; ошибки `IOException`, `HttpException`, сериализации и SQLite преобразуются в типизированные `AppError` |
| Kotlin Coroutines: `viewModelScope.launch`, Flow, безопасная отмена | 2 | Сетевые вызовы `suspend`, debounce поиска через отменяемый `Job`, обновления в `viewModelScope`, Flow Room через `combine`; `CancellationException` не перехватывается как ошибка, а пробрасывается |
| Загрузка и ошибки в UI: ProgressBar/скелетон, Snackbar или экран ошибки на основе UiState | 1 | `CircularProgressIndicator` на главном экране, при поиске, в карточках и деталях; полноэкранный `ErrorContent` с кнопкой «Повторить»; `Snackbar` с действием «Повторить»; сохранённый прогноз остаётся видимым при сетевой ошибке |
| Реактивный UI на `StateFlow`, точечная рекомпозиция | 2 | Три `ViewModel` предоставляют `StateFlow`; неизменяемые копии состояния обновляются через `MutableStateFlow.update`; UI подписан на нужное состояние, тяжёлые формы и списки вынесены в отдельные `@Composable` |
| Сохранение состояния при конфигурационных изменениях: ViewModel и `rememberSaveable` | 1 | ViewModel переживают поворот и хранят состояние/результаты; текст поискового запроса хранится в `rememberSaveable`, поэтому восстанавливается после пересоздания Activity |
| Navigation Compose и безопасная передача аргументов | 1 | `NavHost` с `@Serializable` маршрутами `HomeRoute`, `SearchRoute`, `CityDetailsRoute(cityId: Long)`; переход `navigate(CityDetailsRoute(id))`, получение `backStackEntry.toRoute<CityDetailsRoute>()` — типизированный аргумент вместо строкового шаблона |
| Room-кэш и отображение данных без сети при повторном открытии | 2 | Две таблицы Room: `saved_cities` и `weather_snapshots` (JSON последнего успешного ответа + время обновления). После `force-stop` в авиарежиме все сохранённые города и прогнозы открываются из Room |
| Синхронизация и стратегия обновления: «сначала кэш, потом сеть» | 1 | UI всегда сначала получает данные из Flow Room; `HomeViewModel` сразу после показа кэша запускает refresh; `DetailsViewModel` показывает кэш и обновляет его. При ошибке сети старый снимок сохраняется, устанавливается пометка «показан сохранённый прогноз» |
| Качество Compose UI, переиспользуемые компоненты, Slot API | 1 | Выделены `ErrorContent`, `LoadingContent`, `InlineSpinner`, `MetricCard`, `HourlyCard`, `DailyCard`, `SearchResultCard`, `CityWeatherCard`; экраны принимают `modifier`, а `SnackbarHost`/`FloatingActionButton` переданы через слоты `Scaffold` |
| Реактивность, пустые состояния, отсутствие сети, UX | 1 | Пустой список с призывом добавить город, подсказка и популярные запросы в поиске, «ничего не найдено», индикаторы в карточках, оффлайн-баннер и Snackbar, подтверждение удаления, доступные `contentDescription` |
| Качество кода: Kotlin conventions, отсутствие блокирующих вызовов в main thread | 1 | Retrofit `suspend`, Room `suspend`/`Flow`, отсутствие блокирующих сетевых/БД-вызовов; именованные константы, небольшие функции, комментарии к offline-first и неочевидным решениям; 34 автоматических теста |

## 2. Архитектура

```text
Compose UI (Home / Search / Details)
        │  UiEvent из кнопок, полей и жестов
        ▼
ViewModel (StateFlow<UiState>, обработка событий, viewModelScope)
        │  только интерфейс WeatherRepository
        ▼
WeatherRepository = единственный источник правды
   ├── GeocodingApiService (Retrofit, suspend) ── Open-Meteo Geocoding API
   ├── ForecastApiService  (Retrofit, suspend) ── Open-Meteo Forecast API
   └── WeatherDao (Room, Flow / suspend) ─────── SQLite-кэш
```

### Пакеты

| Пакет | Содержимое |
|---|---|
| `domain` | `Models.kt` — `SavedCity`, `CitySearchResult`, `WeatherData`, `CurrentWeather`, `HourlyForecast`, `DailyForecast`, `CityWeather`, `Coordinates`; `AppResult.kt`; `WeatherCode.kt` — русские описания WMO-кодов и `WeatherKind` |
| `data.remote` | `WeatherDtos.kt` — `@Serializable` DTO с `@SerialName` для snake_case; `WeatherApiServices.kt` — два Retrofit-интерфейса; `WeatherMappers.kt` — DTO → домен |
| `data.local` | `SavedCityEntity`, `WeatherSnapshotEntity`, `WeatherDao`, `WeatherDatabase` |
| `data` | `WeatherRepository`, `OfflineFirstWeatherRepository`, `AppContainer`, `DefaultAppContainer` |
| `ui.home` | `HomeUiState`, `HomeEvent`, `HomeViewModel`, `HomeScreen` |
| `ui.search` | `SearchUiState`, `SearchMessage`, `SearchEvent`, `SearchViewModel`, `SearchScreen` |
| `ui.details` | `DetailsUiState`, `DetailsEvent`, `DetailsViewModel`, `DetailsScreen` |
| `ui.common`, `ui.components`, `ui.theme` | русские форматировщики дат/температуры, иконки и градиенты погоды, отображение `AppError`, состояния загрузки/ошибки, тема |
| корень | `WeatherApplication`, `MainActivity`, `ui/WeatherApp.kt` с типизированным `NavHost` |

### Состояние и события экранов

**`HomeUiState`** (`ui/home/HomeUiState.kt`):

```kotlin
data class HomeUiState(
    val cities: List<CityWeather> = emptyList(),
    val isInitialLoading: Boolean = true,
    val refreshingCityIds: Set<Long> = emptySet(),
    val error: AppError? = null
)
```

События: `RefreshAll`, `ErrorShown`. `HomeViewModel` собирает
`repository.observeCityWeather()`, сразу отдаёт кэш, для каждого нового
`id` запускает `refreshWeather`, обновляет `refreshingCityIds`, а при ошибке
сохраняет кэшированные карточки и выставляет `error`. Ручной RefreshAll
обновляет все города; успешное обновление снимает старую сетевую ошибку.
`HomeScreen` показывает `Snackbar` с кнопкой «Повторить» и отправляет
`ErrorShown`/`RefreshAll`.

**`SearchUiState`** (`ui/search/SearchUiState.kt`) содержит `query`,
`results`, `isSearching`, `hasSearched`, `error`, `savedCoordinates`,
`addingCoordinates`, `message`. События:
`QueryChanged(query)`, `Retry`, `AddCity(city)`, `MessageShown`, `ErrorShown`.
Поиск имеет debounce `450 мс`; предыдущая корутина отменяется при новом
символе. `observeCityWeather()` из репозитория даёт координаты уже
сохранённых городов, поэтому кнопка результата показывает «В избранном».
Ошибка добавления и сообщения показываются в Snackbar, ошибка поиска — на
экране с кнопкой «Повторить».

**`DetailsUiState`** (`ui/details/DetailsUiState.kt`):

```kotlin
data class DetailsUiState(
    val cityId: Long,
    val cityWeather: CityWeather? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isUsingCache: Boolean = false,
    val error: AppError? = null,
    val isDeleting: Boolean = false,
    val deleted: Boolean = false
)
```

События: `Refresh`, `Delete`, `ErrorShown`. `DetailsViewModel` в `init`
подписывается на `observeCityWeather(cityId)` и вызывает `refresh()`.
`isUsingCache` выставляется только когда сеть недоступна, но в Room уже есть
прогноз: тогда экран показывает предупреждающий баннер и оставляет контент.
Если кэша нет, `DetailsScreen` показывает полноэкранную ошибку с повтором.
После успешного удаления `deleted = true`, и экран через `LaunchedEffect`
вызывает `onDeleted()` (возврат назад).

### DI и жизненный цикл

`WeatherApplication.onCreate()` создаёт `DefaultAppContainer`: один
настроенный `Json`, два `Retrofit` (базовые адреса
`https://geocoding-api.open-meteo.com/` и `https://api.open-meteo.com/`),
`WeatherDatabase` и `OfflineFirstWeatherRepository`. Фабрики ViewModel
получают контейнер через `APPLICATION_KEY`. Короткие UI-состояния
(`showDeleteDialog`) локальны для Compose; состояние загрузки, результаты и
ошибки живут во ViewModel, поэтому переживают поворот и пересоздание
Activity. Все операции с сетью/БД приостанавливающие и запускаются в
`viewModelScope`, который отменяется при очистке ViewModel.

## 3. Сеть и типизированные ошибки

`GeocodingApiService`:

```kotlin
@GET("v1/search")
suspend fun searchCities(
    @Query("name") name: String,
    @Query("count") count: Int = 20,
    @Query("language") language: String = "ru",
    @Query("format") format: String = "json"
): GeocodingResponseDto
```

`ForecastApiService` запрашивает `current`, `hourly`, `daily`,
`timezone=auto`, `forecast_days=7`, `wind_speed_unit=kmh`. В запросе:
температура и ощущаемая температура, влажность, `is_day`, осадки,
WMO `weather_code`, ветер; почасовые температура/код/вероятность осадков;
дневные максимум/минимум, восход/закат, вероятность осадков.

Ответы десериализуются настроенным `Json` с `ignoreUnknownKeys = true`,
`coerceInputValues = true`, `explicitNulls = false`. Важно: в конвертер
передаётся именно этот экземпляр `json`, а не `Json.Default` — иначе
Open-Meteo возвращает дополнительные поля (`elevation`, `feature_code`,
`admin1_id`, `postcodes`), и поиск падал бы с ошибкой неизвестного ключа.
Это было обнаружено при живом прогоне и исправлено.

`ForecastResponseDto.toDomain()` проверяет обязательные `current.time` и
`current.temperature_2m`, необязательные массивы читает через `getOrNull`,
оставляет только ближайшие 24 часа от текущего времени города и 7 дней.
Ошибочный/неполный прогноз превращается в `AppError.DATA` и не затирает
старый кэш.

`AppResult`:

```kotlin
enum class AppError { NETWORK, SERVER, DATA, STORAGE, NOT_FOUND, UNKNOWN }
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val error: AppError, val cause: Throwable? = null) : AppResult<Nothing>
}
```

`OfflineFirstWeatherRepository.safely` не глотает `CancellationException`.
`IOException → NETWORK`, `HttpException → SERVER`,
`SerializationException/InvalidWeatherData → DATA`, `SQLiteException →
STORAGE`, отсутствующий город → `NOT_FOUND`. UI переводит `AppError` в
русские строки через `AppError.messageRes()`.

## 4. Room и оффлайн-режим

Таблица `saved_cities`: `id` (авто), `name`, `admin1`, `country`,
`latitude`, `longitude`, `countryCode`; уникальный индекс по паре
координат защищает от дублей. Таблица `weather_snapshots`: `cityId` как
первичный ключ и внешний ключ на `saved_cities` с `ON DELETE CASCADE`,
`payload` — JSON последнего успешного ответа Open-Meteo, `updatedAt` —
время получения.

`WeatherDao` предоставляет:

- `observeCities(): Flow<List<SavedCityEntity>>` с сортировкой по названию;
- `observeCity(id)` и `observeSnapshots()`/`observeSnapshot(cityId)` для
  реактивного наблюдения;
- `insertCity` с `IGNORE`, `upsertSnapshot` с `REPLACE`;
- `deleteCity(id)` с каскадным удалением снимка;
- `getCity(id)`, `findCityId(lat, lon)` для suspend-операций.

`OfflineFirstWeatherRepository` собирает `observeCities` и
`observeSnapshots` через `combine`, декодирует JSON в доменный
`WeatherData` и отдаёт `CityWeather(city, weather, updatedAt)`. Порядок
работы:

1. Открытие приложения: UI мгновенно получает города и снимки из Room.
2. `HomeViewModel`/`DetailsViewModel` запускают `refreshWeather(cityId)`.
3. Репозиторий делает `GET /v1/forecast`, маппит ответ, кодирует DTO в JSON
   и делает `upsertSnapshot` в Room.
4. Flow Room эмитит новый снимок — UI обновляется без ручного перезапуска.
5. При `IOException` старый снимок не удаляется; UI показывает кэш и
   сообщает об ошибке. Без сети при повторном открытии приложения данные
   по-прежнему отображаются.

Дополнительно `SearchViewModel` отменяет незавершённый запрос при новом
вводе, а `DetailsViewModel` при удалении города получает `null` из
`observeCityWeather(id)` и завершает навигацию.

## 5. Навигация, Compose и UI

`ui/WeatherApp.kt`:

```kotlin
@Serializable data object HomeRoute
@Serializable data object SearchRoute
@Serializable data class CityDetailsRoute(val cityId: Long)
```

`NavHost(startDestination = HomeRoute)` использует типизированные
`composable<HomeRoute>`, `composable<SearchRoute>`,
`composable<CityDetailsRoute>`; аргумент читается через
`backStackEntry.toRoute<CityDetailsRoute>()`. `DetailsViewModel` получает
`cityId` через фабрику с ключом `"city-details-$cityId"`.

Экраны и компоненты:

- **Главный экран** — список карточек городов: название, регион, крупная
  температура, русское описание погоды, «Ощущается как», максимум/минимум,
  время обновления, иконка состояния; индикатор обновления в карточке;
  `ExtendedFloatingActionButton` «Добавить город», кнопка обновления в
  `TopAppBar`, пустое состояние с солнцем и кнопкой «Найти город».
- **Поиск** — `OutlinedTextField` с иконкой очистки, подсказка и
  `SuggestionChip` популярных запросов, список результатов с регионом и
  страной, кнопки «Добавить»/«Добавляем…»/«В избранном», ошибка, пустой
  результат, Snackbar после добавления.
- **Детали** — градиентная hero-карточка (день/ночь, тип погоды), крупная
  температура, описание, ощущаемая температура, максимум/минимум,
  восход/закат; три метрические карточки; горизонтальный почасовой список
  на 24 часа с иконкой, температурой и вероятностью осадков; 7 дневных
  карточек с днём недели, датой, описанием, вероятностью осадков и
  максимумом/минимумом; «Обновлено: сегодня, ЧЧ:ММ», источник Open-Meteo;
  обновление и удаление с подтверждением; баннер кэша.

Погода и иконки: WMO-коды сопоставлены русским описаниям и видам
`WeatherKind` (`CLEAR`, `PARTLY_CLOUDY`, `CLOUDY`, `FOG`, `RAIN`, `SNOW`,
`THUNDERSTORM`, `UNKNOWN`). Неизвестный код не роняет приложение.
Температура форматируется с типографическим минусом (`−1°`), дробные
ветер/осадки — с русской запятой (`6,1`), даты и дни недели — по-русски
независимо от системной локали. Это проверено в том числе на эмуляторе с
английской локалью.

## 6. Автоматические тесты

| Вид | Классы | Тестов |
|---|---|---:|
| JVM, `testDebugUnitTest` | `WeatherCodeTest` (3), `WeatherFormattersTest` (4), `WeatherDtoMappingTest` (2), `HomeViewModelTest` (4), `SearchViewModelTest` (5), `DetailsViewModelTest` (5) | **23** |
| Инструментальные, `connectedDebugAndroidTest` | `WeatherDaoTest` (5), `OfflineFirstWeatherRepositoryTest` (6) | **11** |
| **Итого** | **8 классов** | **34** |

Все **34 из 34** теста пройдены, 0 ошибок и пропусков. JVM-тесты используют
`kotlinx-coroutines-test`, `StandardTestDispatcher` для проверки debounce и
`UnconfinedTestDispatcher` для событий ViewModel, подставной
`FakeWeatherRepository`. Инструментальные тесты работают с настоящим
in-memory Room и подставными Retrofit-сервисами и проверяют:

- вставку города, уникальность координат, сортировку, upsert снимка,
  каскадное удаление;
- успешное сохранение прогноза, отсутствие перезаписи кэша при сетевой
  ошибке и при некорректном ответе;
- чтение сохранённого прогноза новым экземпляром репозитория без сети;
- маппинг русского геокодинга, пустой запрос без обращения к API, дубликат
  города и удаление.

Отчёты лежат в [docs/tests/](docs/tests/), полный перечень тестов и
действий — в [docs/TEST_REPORT.md](docs/TEST_REPORT.md).

## 7. Сборка и запуск

Требования: JDK 17, Android SDK API 37, build-tools 36.0.0. Путь к SDK —
через `ANDROID_HOME` или локальный `local.properties` (в `.gitignore`).
Интернет нужен для API и первой загрузки Gradle-зависимостей, ключи
Open-Meteo не требуются.

```powershell
cd Weather
.\gradlew.bat assembleDebug testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
```

`connectedDebugAndroidTest` требует запущенный эмулятор/устройство API 26+.
Если debug-APK уже установлен вручную, перед тестовым прогоном удалите
`com.example.weather` и `com.example.weather.test`, чтобы AGP установил свои
APK.

Версии: Gradle 9.6.0, AGP 9.5.3, Kotlin/Compose plugin 2.5.0, Compose BOM
2026.09.00, Room 2.7.1 + KSP 2.3.16, Retrofit 2.11.0, OkHttp 4.12.0,
kotlinx.serialization 1.8.0, Navigation Compose 2.8.5, Material Icons
Extended.

## 8. Ручная проверка на эмуляторе

Окружение: Android 8.0 (API 26), 1080 × 1920, 420 dpi, английская системная
локаль, реальные запросы к `geocoding-api.open-meteo.com` и
`api.open-meteo.com`.

1. Чистое хранилище → главный экран «Погода / Прогноз для ваших городов» с
   призывом «Добавьте первый город» и кнопкой «Найти город».
2. Поиск `Moscow` → подсказка, затем результаты на русском: «Москва /
   Москва, Россия», «Москва / Айдахо, США» и другие. Кнопка первого
   результата стала «В избранном», Snackbar «Город добавлен в избранное».
3. Возврат на главный экран: карточка Москвы с реальными данными
   Open-Meteo: `−1°`, «Пасмурно», «Ощущается как −5°», «Макс. −1° · Мин.
   −3°», время обновления.
4. Аналогично добавлены `Kazan` → «Казань / Татарстан, Россия» (`−3°`,
   «Пасмурно») и `Sochi` → «Сочи / Краснодарский край, Россия» (`12°`,
   «Переменная облачность»). Список отсортирован по названию: Казань,
   Москва, Сочи.
5. Детали Москвы: влажность `90%`, ветер `6,1 км/ч`, осадки `0,0 мм`,
   восход `08:59`, закат `16:01`, почасовой ряд (16:00, 17:00, …) и 7 дней
   (27 дек. — 2 янв.) с погодой, вероятностью осадков, максимумом и
   минимумом. Скриншоты `Details_top`, `Details_daily`.
6. **Оффлайн:** после `adb root` включён авиарежим, Wi-Fi и мобильные данные
   отключены, процесс `com.example.weather` остановлен и запущен заново.
   Главный экран показал все три сохранённых города с прежними
   температурами/временем обновления и Snackbar «Нет подключения к
   интернету. Проверьте сеть. / Повторить». Открытие Москвы показало
   сохранённый подробный прогноз, баннер «Нет сети — показан сохранённый
   прогноз» и Snackbar с повтором. Скриншоты `Home_offline`,
   `Details_offline`.
7. После включения Wi-Fi ручное обновление деталей прошло успешно: баннер
   и ошибка исчезли, экран обновился. Это подтверждает цикл
   `кэш → ошибка сети → восстановление сети → свежие данные`.
8. Удаление Сочи: верхняя кнопка корзины → диалог «Удалить город? / Город
   «Сочи» и сохранённый прогноз будут удалены с устройства. / Отмена /
   Удалить». После подтверждения список показал Казань и Москву, а после
   `force-stop` и повторного запуска Сочи не вернулся — каскадное удаление
   Room работает.
9. В `logcat` нет `FATAL EXCEPTION` и падений процесса; активность остаётся
   `com.example.weather/.MainActivity`.

### Скриншоты

| Пустой экран | Подсказка поиска |
|---|---|
| ![Погода: пустой список](docs/screenshots/Home_empty.png) | ![Погода: подсказка поиска](docs/screenshots/Search_hint.png) |
| **Результаты поиска, Москва уже добавлена** | **Три города из Room** |
| ![Погода: поиск Москвы](docs/screenshots/Search_results.png) | ![Погода: список городов](docs/screenshots/Home_list.png) |
| **Подробный прогноз: текущая погода, метрики, часы** | **Прогноз на 7 дней** |
| ![Погода: текущий прогноз](docs/screenshots/Details_top.png) | ![Погода: недельный прогноз](docs/screenshots/Details_daily.png) |
| **Оффлайн: кэш на главном экране** | **Оффлайн: кэш в деталях** |
| ![Погода: главный экран без сети](docs/screenshots/Home_offline.png) | ![Погода: детали без сети](docs/screenshots/Details_offline.png) |
| **Удаление города с подтверждением** | |
| ![Погода: диалог удаления](docs/screenshots/Delete_dialog.png) | |

## 9. Ограничения

- Прогноз обновляется по запросу пользователя и при открытии экранов; фоновая
  периодическая синхронизация (WorkManager) не входит в задание.
- Кэшируется последний успешный прогноз по каждому городу; история прогнозов
  не хранится. Устаревший снимок не удаляется по таймеру — он показывается с
  явной пометкой об отсутствии сети, а при следующем успешном запросе
  заменяется.
- Поиск города работает онлайн; без сети показывается экран ошибки с
  повтором, при этом сохранённые города и их прогнозы доступны оффлайн.
- Проверка выполнена на одном эмуляторе Android 8.0 при `minSdk = 24`;
  на других версиях Android ручной прогон не выполнялся.

## Документация

- [docs/TEST_REPORT.md](docs/TEST_REPORT.md) — окружение, все 34 теста,
  ручные сценарии и найденные при проверке проблемы.
- [docs/tests/](docs/tests/) — 7 машиночитаемых XML-отчётов JUnit.
- [docs/screenshots/](docs/screenshots/) — 9 скриншотов с эмулятора.
- [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) — API и библиотеки.

