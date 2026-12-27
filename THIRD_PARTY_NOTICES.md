# Сторонние материалы

## API и данные о погоде

Приложение получает данные от публичного сервиса
[Open-Meteo](https://open-meteo.com/):

- Geocoding API `https://geocoding-api.open-meteo.com/v1/search` —
  поиск координат и русского названия города;
- Forecast API `https://api.open-meteo.com/v1/forecast` — текущая,
  почасовая и семидневная погода.

API используется без ключа, в учебных целях. Условия использования и
атрибуция сервиса: [open-meteo.com/en/terms](https://open-meteo.com/en/terms).
Погодные данные и названия населённых пунктов загружаются во время работы
приложения и сохраняются в локальный кэш Room на устройстве пользователя;
сами данные в репозиторий не включены. В интерфейсе указан источник
«Данные: Open-Meteo».

## Оригинальность проекта

Приложение «Погода» — оригинальная семестровая работа: архитектура MVVM,
схема Room, offline-first репозиторий, Retrofit-клиенты, UiState и события,
три экрана Compose, типизированная навигация, русские форматировщики,
обработка погодных кодов, тесты, документация и скриншоты написаны для
этого проекта. Студенческие работы предыдущих лабораторных не копировались
как исходный код приложения.

## Графические ресурсы

Векторные иконки погоды и действий предоставлены библиотекой
`androidx.compose.material:material-icons-extended` (Apache License 2.0).
Фон и передний план адаптивной иконки запуска, а также растровые
`mipmap`-ресурсы взяты из учебных шаблонов Google Developer Training
(Apache License 2.0). Сторонние фотографии, иллюстрации и шрифты не
использовались.

## Библиотеки

Проект использует открытые библиотеки из Google Maven и Maven Central:
AndroidX Core, Activity Compose, Lifecycle/ViewModel, Navigation Compose,
Jetpack Compose Foundation/Material3/Material Icons, Kotlin Coroutines,
Room, KSP, Retrofit, OkHttp, Retrofit kotlinx.serialization converter,
kotlinx.serialization; тестовые JUnit, AndroidX Test, Espresso,
kotlinx-coroutines-test. Их исходный код в репозиторий не копировался,
зависимости подключаются Gradle; условия определяются лицензиями
библиотек (преимущественно Apache License 2.0). Версии перечислены в
[README.md](README.md) и `Weather/app/build.gradle.kts`.

## Скриншоты

Скриншоты в `docs/screenshots/` сняты с работающего приложения на эмуляторе
Android 8.0. Показанные города и погодные значения получены от Open-Meteo
27.12.2026 и являются реальными данными на момент запуска. Учебная
методичка в репозиторий не включена.
