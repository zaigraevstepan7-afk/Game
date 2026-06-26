# Публикация Neon Bird в Google Play (Wear OS)

Полный чек-лист: что нужно, чтобы выложить часовое приложение в Google Play.

---

## 1. Аккаунт разработчика
- Зарегистрируй **Google Play Developer account** — разовый платёж **$25**:
  https://play.google.com/console/signup
- Подтверди личность (паспорт/адрес/телефон). Для **личного** аккаунта,
  созданного после ноября 2023, Google требует **закрытое тестирование с 12+
  тестерами в течение 14 дней** перед публикацией в продакшн. Это самый долгий
  пункт — закладывай 2 недели.

## 2. Подпись релиза (release signing)
APK/AAB для Play должен быть подписан твоим ключом (debug-сборка с CI **не
подходит** для публикации).

**2.1. Создай upload-ключ:**
```bash
keytool -genkeypair -v -keystore neonbird-upload.jks \
  -keyalg RSA -keysize 2048 -validity 9000 \
  -alias neonbird
```
Запомни пароли. Файл `.jks` **не коммить** (уже в `.gitignore`).

**2.2. Создай `keystore.properties` в корне проекта** (тоже не коммитится):
```properties
storeFile=/абсолютный/путь/neonbird-upload.jks
storePassword=ТВОЙ_ПАРОЛЬ
keyAlias=neonbird
keyPassword=ТВОЙ_ПАРОЛЬ
```

**2.3. Добавь в `app/build.gradle.kts`** (вверху файла и в `android { }`):
```kotlin
import java.util.Properties
import java.io.FileInputStream

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) load(FileInputStream(keystorePropsFile))
}

android {
    signingConfigs {
        if (keystorePropsFile.exists()) {
            create("release") {
                storeFile = file(keystoreProps["storeFile"] as String)
                storePassword = keystoreProps["storePassword"] as String
                keyAlias = keystoreProps["keyAlias"] as String
                keyPassword = keystoreProps["keyPassword"] as String
            }
        }
    }
    buildTypes {
        release {
            if (keystorePropsFile.exists()) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
}
```

**2.4. Включи Play App Signing** в консоли (рекомендуется) — Google хранит
ключ подписи приложения, ты пользуешься только upload-ключом.

## 3. Сборка релиза (Android App Bundle)
Google Play принимает **`.aab`** (App Bundle), а не `.apk`:
```bash
./gradlew bundleRelease
# результат: app/build/outputs/bundle/release/app-release.aab
```

## 4. Соответствие требованиям Play
- **targetSdk**: проверь актуальное требование Play (на 2025 — API 34; в 2026
  скорее всего API 35). Сейчас в проекте `targetSdk = 34` — при необходимости
  подними `compileSdk`/`targetSdk`.
- **minSdk 30** = Wear OS 3+, это нормально (часы OnePlus Watch 4 на Wear OS 5).
- В манифесте уже есть всё для Wear:
  - `<uses-feature android:name="android.hardware.type.watch" />`
  - `com.google.android.wearable.standalone = true` (приложение работает без
    телефона).

## 5. Материалы для карточки (Store listing)
- **Название** (≤30 символов): Neon Bird
- **Краткое описание** (≤80), **полное описание** (≤4000).
- **Иконка** 512×512 PNG (32-бит, с альфой).
- **Feature graphic** 1024×500 PNG/JPG.
- **Скриншоты Wear OS**: минимум 1 (до 8), квадратные/круглые, сторона
  384–3840 px (например 454×454). Сними прямо с часов или эмулятора Wear OS.
- **Privacy policy URL** — обязателен (можно простую страницу; приложение не
  собирает данные — так и укажи).

## 6. Анкеты в Play Console
- **Data safety** — у Neon Bird нет сбора/передачи данных (всё локально в
  SharedPreferences), отметь соответствующе.
- **Content rating** — пройди опросник (получишь PEGI 3 / Everyone).
- **Target audience**, реклама (нет рекламы), категория = **Games / Arcade**.
- Отметь форм-фактор **Wear OS** в разделе устройств.

## 7. Тестирование и выпуск
1. Создай приложение в Play Console, выбери Wear OS.
2. Залей `.aab` в трек **Internal testing** → проверь установку на часах.
3. Для нового личного аккаунта: **Closed testing**, 12+ тестеров, 14 дней.
4. Заполни карточку, Data safety, рейтинг, политику.
5. Отправь на ревью в **Production**. Ревью Wear-приложений обычно несколько
   дней.

## 8. Установка на свои часы до публикации (sideload)
```bash
./gradlew assembleRelease   # или assembleDebug
adb connect <ip-часов>:<порт>
adb install -r app/build/outputs/apk/release/app-release.apk
```
(Включи Wireless debugging на часах — см. README.)

---

### Короткий путь, если цель — просто играть самому
Подписывать и публиковать необязательно: ставь debug-APK через `adb install`
(см. README). Магазин нужен только для публичного распространения.
