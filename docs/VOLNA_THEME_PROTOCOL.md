# Open Volna Host Theme Protocol v1 (`studio.alot.volna.launcher.theme`)

**Волна Лаунчер (Volna Launcher)** публикует открытый read-only контракт живой темы оформления (**`VolnaHostThemeContract v1`**) без единого опасного разрешения Android. Любое внешнее приложение, виджет (`AppWidgetProvider`) или компаньон (например, **«Запоминай» / Zapomin.ai**) может мгновенно подхватывать актуальный режим светлого/тёмного матового стекла, выбранный пользователем акцент, контрастные цвета текста, обводку `borderRim` и радиусы скруглений «Волны».

---

## 1. Три уровня визуальной гармонизации Android-приложений с «Волной»

1. **Автоматический системный Material You (`Monet`) для любых сторонних приложений (Android 12–16):**
   Когда активны живые обои **«Живая Аврора»** (`VolnaAuroraLiveWallpaperService`), лаунчер передаёт выбранный акцент и суточную палитру напрямую в `WallpaperService.Engine.onComputeColors()` и вызывает `notifyColorsChanged()`. Все приложения с поддержкой `DynamicColors` (Telegram, системные диалоги, Google-приложения, современные браузеры и Material 3 клиенты) перекрашиваются автоматически.
2. **Адаптивный встроенный пакет иконок `✦ Стекло Волны` (`studio.alot.volna.glass`) и тематические Custom Tabs:**
   Harmonizer-движок приводит любые сторонние иконки (даже без `<monochrome>`-слоя Android 13+) к матовому стеклу и акценту «Волны», а встроенные веб-вкладки открываются с `CustomTabColorSchemeParams` в тон карточкам лаунчера.
3. **Прямой контракт `VolnaHostThemeContract v1` (эталонная интеграция уровня «Запоминай»):**
   Передаёт полный набор токенов матового стекла, обводок, радиусов (`22dp` / `14dp`), шрифта и активного фокус-профиля.

---

## 2. Подключение `VolnaHostThemeContract v1` за 5 минут (Zero-Dependency Kotlin)

### Шаг 1. Добавьте видимость провайдера в `AndroidManifest.xml` вашего приложения

Никаких `<uses-permission>` не требуется — достаточно стандартного блока `<queries>` (Android 11+) и опционального `BroadcastReceiver` для мгновенных пуш-обновлений:

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <queries>
        <provider android:authorities="studio.alot.volna.launcher.theme" />
    </queries>

    <application>
        <!-- Опционально: мгновенное получение новой темы даже в фоне (например, для обновления виджетов) -->
        <receiver
            android:name=".VolnaThemeSyncReceiver"
            android:exported="true">
            <intent-filter>
                <action android:name="studio.alot.volna.launcher.action.THEME_CHANGED" />
            </intent-filter>
        </receiver>
    </application>
</manifest>
```

### Шаг 2. Чтение токенов (`ContentResolver.call` или `Cursor` + `ContentObserver`)

- **Authority:** `content://studio.alot.volna.launcher.theme/current`
- **Быстрый RPC-вызов (`Bundle`):** `contentResolver.call(Uri.parse("content://studio.alot.volna.launcher.theme"), "get_theme_tokens", null, null)`
- **Broadcast Action при смене акцента/темы/профиля:** `studio.alot.volna.launcher.action.THEME_CHANGED` (несли тот же набор ключей в `intent.extras` + JSON в ключе `"theme_json"`).

```kotlin
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper

data class VolnaSyncedTheme(
    val isDarkTheme: Boolean,
    val accentArgb: Int,
    val cardBackgroundArgb: Int,
    val cardSolidSurfaceArgb: Int,
    val accentContainerArgb: Int,
    val borderRimArgb: Int,
    val primaryTextArgb: Int,
    val secondaryTextArgb: Int,
    val onAccentTextArgb: Int,
    val cardCornerRadiusDp: Int,
    val innerCornerRadiusDp: Int,
    val fontFamily: String,
    val textScale: Float,
    val activeProfileId: String,
)

object VolnaThemeClient {
    private val PROVIDER_URI: Uri = Uri.parse("content://studio.alot.volna.launcher.theme")
    private val CURRENT_URI: Uri = Uri.parse("content://studio.alot.volna.launcher.theme/current")

    fun readCurrent(context: Context): VolnaSyncedTheme? = runCatching {
        val bundle = context.contentResolver.call(PROVIDER_URI, "get_theme_tokens", null, null)
            ?: return null
        fromBundle(bundle)
    }.getOrNull()

    fun fromBundle(b: Bundle): VolnaSyncedTheme = VolnaSyncedTheme(
        isDarkTheme = b.getBoolean("isDarkTheme", true),
        accentArgb = b.getInt("accentArgb", 0xFF5C9DFF.toInt()),
        cardBackgroundArgb = b.getInt("cardBackgroundArgb", 0xB8090B10.toInt()),
        cardSolidSurfaceArgb = b.getInt("cardSolidSurfaceArgb", 0xFF0E121B.toInt()),
        accentContainerArgb = b.getInt("accentContainerArgb", 0x295C9DFF),
        borderRimArgb = b.getInt("borderRimArgb", 0x29FFFFFF),
        primaryTextArgb = b.getInt("primaryTextArgb", 0xFFF8FAFC.toInt()),
        secondaryTextArgb = b.getInt("secondaryTextArgb", 0xB3CBD5E1.toInt()),
        onAccentTextArgb = b.getInt("onAccentTextArgb", 0xFFFFFFFF.toInt()),
        cardCornerRadiusDp = b.getInt("cardCornerRadiusDp", 22),
        innerCornerRadiusDp = b.getInt("innerCornerRadiusDp", 14),
        fontFamily = b.getString("fontFamily", "default"),
        textScale = b.getFloat("textScale", 1.0f),
        activeProfileId = b.getString("activeProfileId", "all"),
    )

    fun observeLive(context: Context, onChanged: (VolnaSyncedTheme) -> Unit): ContentObserver {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                readCurrent(context)?.let(onChanged)
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(CURRENT_URI, true, observer)
        }
        return observer
    }
}
```

---

## 3. Таблица всех экспортируемых токенов (`v1`)

| Ключ в `Bundle` / JSON | Колонка `Cursor` | Тип | Описание |
| :--- | :--- | :--- | :--- |
| `contractVersion` | `contract_version` | `Int` | Версия протокола (`1`) |
| `isDarkTheme` | `is_dark_theme` | `Boolean` / `Int` | `true` (`1`) для тёмного стекла, `false` (`0`) для светлого |
| `themeMode` | `theme_mode` | `String` | `"dark"` или `"light"` |
| `accentHex` / `accentArgb` | `accent_hex` / `accent_argb` | `String` / `Int` | Контрастно-адаптированный (WCAG AA+) акцент «Волны» |
| `cardBackgroundHex` / `cardBackgroundArgb` | `card_background_*` | `String` / `Int` | Полупрозрачное матовое стекло карточки (`#B8090B10` / `#E0FFFFFF`) |
| `cardSolidSurfaceHex` / `cardSolidSurfaceArgb` | `card_solid_surface_*` | `String` / `Int` | Непрозрачная базовая подложка экрана (`#0E121B` / `#F4F7FB`) |
| `elevatedChipHex` / `elevatedChipArgb` | `elevated_chip_*` | `String` / `Int` | Матовая заливка чипов и внутренних кнопок |
| `accentContainerHex` / `accentContainerArgb` | `accent_container_*` | `String` / `Int` | Акцентная подложка бейджей и активных пилюль |
| `borderRimHex` / `borderRimArgb` | `border_rim_*` | `String` / `Int` | Тонкая стеклянная обводка карточек (`0.75–1.0 dp`) |
| `primaryTextHex` / `primaryTextArgb` | `primary_text_*` | `String` / `Int` | Основной цвет текста |
| `secondaryTextHex` / `secondary_text_*` | `secondary_text_*` | `String` / `Int` | Приглушённый вторичный текст |
| `onAccentTextHex` / `onAccentTextArgb` | `on_accent_text_*` | `String` / `Int` | Контрастный текст поверх залитой акцентной кнопки |
| `cardCornerRadiusDp` / `innerCornerRadiusDp` | `*_corner_radius_dp` | `Int` | Фирменные радиусы карточек (`22`) и вложенных элементов (`14`) |
| `fontFamily` / `textScale` | `font_family` / `text_scale` | `String` / `Float` | Выбранное семейство шрифта (`default`, `sans`, `serif`, `mono`) и масштаб |
| `activeProfileId` / `activeProfileName` | `active_profile_*` | `String` | Активный профиль фокуса пользователя (например, `work`, `evening`, `all`) |
