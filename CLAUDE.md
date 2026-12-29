# OwnMusic

Особистий Android-плеєр локальної музики без реклами й без доступу до інтернету.

Власник проєкту спілкується українською, відповідай українською. Назви в коді, коментарі та commit-повідомлення англійською.

## Джерела правди

- `docs/TZ.md`: функції, рішення, етапи й посилання на макети. Читай перед роботою над функціоналом. Неоднозначне питай, а не вгадуй.
- `docs/RELEASE.md`: ключ підпису й реліз через GitHub.

## Чого не робити

- Не додавати дозвіл `INTERNET`, рекламу, аналітику чи краш-репортинг. Не обходити `scripts/check-no-internet.sh`: якщо дозвіл приніс залежність, прибери залежність.
- Не змінювати ID пакета `com.nackie.ownmusic`.
- Не змінювати музичні файли користувача. Видаляти файл можна лише на пряму дію користувача (меню треку) і через системний запит `MediaStore.createDeleteRequest`.
- Не забігати вперед за етапами без запиту.

## Стек і структура

Kotlin, Jetpack Compose (Material 3), MVVM з Flow/StateFlow, DataStore, Koin, Navigation Compose, Media3, version catalog. Версії збігаються з OwnExpenses, де це можливо. Room (KSP) лише для плейлистів, улюбленого й лічильника прослуховувань; схеми лежать в `app/schemas`.

Один модуль `app`, пакети `com.nackie.ownmusic`:

- `domain`: моделі й інтерфейси репозиторіїв, без Android API. `LibrarySource` дає всім екранам одну бібліотеку: файли з MediaStore після фільтрів (`FolderRules`, мінімальна тривалість), згруповані в `buildLibrary`.
- `data`: реалізації (DataStore, MediaStore, Room, `CoverLoader` для обкладинок).
- `playback`: `PlaybackService` (ExoPlayer і MediaSession, живе довше за екрани) і `SessionPlayerController`, через який із ним говорить UI. Перемішування робить `QueueShuffler`, фізично переставляючи чергу; власний shuffle order ExoPlayer вимкнений. `QueueKeeper` зберігає чергу й позицію. З'єднання тримається лише між `onStart` і `onStop` активності.
- `di`: модуль Koin.
- `ui`: `App` (тема, навігація), `theme`, `navigation`, `components`, по пакету на екран.

UI-стан у ViewModel, у Composable лише відображення й події. Рядки лише через ресурси, одразу uk та en. Логіку покривай модульними тестами. Зміна схеми Room потребує міграції й тесту міграції.

## Команди

Потрібен JDK 21 (локально `JAVA_HOME` на JBR з Android Studio).

```
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew spotlessCheck        # spotlessApply виправляє
./gradlew :app:lintDebug
bash scripts/check-no-internet.sh <apk>   # потрібен ANDROID_HOME
```

CI запускає все це на push у master і PR. Кожен реліз піднімає `versionCode`.
