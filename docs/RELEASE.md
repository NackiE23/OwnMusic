# Реліз без Google Play

Оновлення ставиться поверх старої версії зі збереженням даних, якщо збігаються ID пакета й ключ підпису, а `versionCode` більший.

## Один раз: ключ підпису

Загублений ключ або пароль означає, що оновити встановлений застосунок уже не вийде. Зберігайте їх у менеджері паролів.

1. Створіть ключ (PowerShell; пароль вводиться в терміналі):

   ```powershell
   New-Item -ItemType Directory -Force "$HOME\keys" | Out-Null; & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$HOME\keys\ownmusic-release.jks" -alias ownmusic -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=OwnMusic, C=UA"
   ```

2. Подивіться відбиток SHA-256:

   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -list -v -keystore "$HOME\keys\ownmusic-release.jks" -alias ownmusic
   ```

   Впишіть його в `EXPECTED_CERT_SHA256` у `.github/workflows/release.yml`: малими літерами й без двокрапок. Відбиток не секретний. Поки поле порожнє, реліз зупиняється з помилкою, у якій є потрібне значення.

3. GitHub → Settings → Secrets and variables → Actions → New repository secret:
   - `RELEASE_KEYSTORE_PASSWORD`: пароль ключа.
   - `RELEASE_KEYSTORE_BASE64`: файл ключа текстом. Команда кладе його в буфер обміну:

     ```powershell
     [Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\keys\ownmusic-release.jks")) | Set-Clipboard
     ```

## Кожен реліз

1. Підніміть `versionCode` на 1 і `versionName` в `app/build.gradle.kts`, закомітьте й запуште в master.
2. GitHub → Releases → Draft a new release → новий тег `v` + `versionName` (наприклад `v0.1.0`) на master → Publish release.
3. За кілька хвилин у релізі з'явиться `OwnMusic-0.1.0.apk`.

Збірка зупиниться, якщо тег не збігається з `versionName`, немає секретів, APK підписано не тим ключем або він просить доступ до інтернету. Повторити для наявного тегу: Actions → Release APK → Run workflow. Береться код саме з цього тегу, тож виправлення в master потребує нового тегу.

## Локально

Скопіюйте `keystore.properties.example` у `keystore.properties` (git його ігнорує), заповніть і запустіть `./gradlew :app:assembleRelease`. Файл: `app/build/outputs/apk/release/app-release.apk`.

Debug-збірка має ID `com.nackie.ownmusic.debug` і ставиться поруч із релізом.
