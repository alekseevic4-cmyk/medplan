# Приложение — здоровое меню, забота о печени

Локальное приложение: меню на 31 день (диета №5), счёт соли и воды,
свои рецепты, замены блюд и порций, напоминания, обновление из GitHub.

## Сборка без Android Studio

1. Загрузите все файлы репозитория в GitHub (ветка `main`).
2. Откройте вкладку **Actions** — workflow `Build APK` соберёт APK автоматически
   (Gradle ставится сам, gradlew в репозитории не нужен).
3. Скачайте артефакт `mealplan-debug-apk` и установите APK на телефон.

## Обязательно перед первым пушем

Замените `OWNER` и `REPO` на ваш логин и имя репозитория в двух файлах:

- `app/src/main/java/com/alisa/mealplan/data/MenuRepository.kt` — константа `RAW_URL`;
- `app/src/main/java/com/alisa/mealplan/update/UpdateChecker.kt` — константа `REPO_URL`.

## Как работают обновления

- **Меню** синхронизируется из `app/src/main/assets/menu_data.json` в репозитории:
  правите JSON → пуш → приложение при запуске подтягивает новую версию без переустановки.
- **Код**: поднимите `versionCode` в `app/build.gradle.kts`, соберите APK в Actions,
  создайте GitHub Release и прикрепите APK. Приложение увидит релиз и предложит
  обновление поверх — данные (рецепты, отметки, вода) сохранятся.

## Splash-экран

- Системный splash: мятный фон + векторная эмблема (`drawable/splash_logo.xml`),
  тема `Theme.SplashScreen` — показывается мгновенно при старте.
- Дальше включается Compose-экран загрузки (LoadingScreen) по макету
  `design/splash_final.png`: силуэт печени сверху, эмблема в центре, подпись
  «ЗДОРОВОЕ МЕНЮ — ЗАБОТА О ПЕЧЕНИ», полоса загрузки у нижнего края. Прогресс
  привязан к реальным шагам: чтение меню → проверка обновления → применение.

## Состав

```
app/src/main/assets/menu_data.json        меню на 31 день, v2 (вес и единицы у каждого приёма)
app/src/main/java/com/alisa/mealplan/
  App.kt                                  каналы уведомлений, планирование ReminderWorker
  MainActivity.kt                         splash → LoadingScreen → навигация
  data/Menu.kt, MenuRepository.kt         парсинг JSON, синхронизация с GitHub
  data/Recipes.kt                         Room: рецепты, замены порций/блюд, вода, отметки
  data/DishLibrary.kt                     КБЖУ блюд и списки замен
  notif/ReminderWorker.kt                 напоминания за 15 минут до приёма пищи
  notif/NotifHelper.kt                    каналы, цветные уведомления, белая иконка
  notif/BootReceiver.kt                   перезапуск напоминаний после перезагрузки
  update/UpdateChecker.kt                 GitHub Releases: проверка и установка APK
  ui/LoadingScreen.kt                     экран загрузки с полосой
  ui/TodayScreen.kt                       «Сегодня»: приёмы, вес, соль, вода, замены, порции
  ui/MonthScreen.kt                       «Месяц»: список дней с раскрытием
  ui/RecipesScreen.kt                     «Рецепты»: свои рецепты, форма с КБЖУ и солью
  ui/RulesScreen.kt                       «Правила»: диета, проверка обновления
