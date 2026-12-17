package com.example.control

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.example.service.ArfinWallpaperService
import java.net.URLEncoder

data class InstalledAppInfo(
    val appName: String,
    val packageName: String
)

data class ContactMatch(
    val name: String,
    val phoneNumber: String
)

class PhoneControlEngine(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    var isTorchOn: Boolean = false
        private set

    fun listInstalledApps(): List<InstalledAppInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pm = context.packageManager
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved.map { info ->
            InstalledAppInfo(
                appName = info.loadLabel(pm).toString(),
                packageName = info.activityInfo.packageName
            )
        }.distinctBy { it.packageName }.sortedBy { it.appName.lowercase() }
    }

    fun launchAppByNameOrPackage(query: String): Boolean {
        val raw = query.trim().lowercase()
        val normalized = normalizeAppAlias(raw)
        val apps = listInstalledApps()
        val match = apps.firstOrNull {
            it.packageName.equals(raw, ignoreCase = true) ||
                it.packageName.equals(normalized, ignoreCase = true) ||
                it.appName.equals(raw, ignoreCase = true) ||
                it.appName.equals(normalized, ignoreCase = true) ||
                it.appName.contains(normalized, ignoreCase = true) ||
                it.appName.contains(raw, ignoreCase = true) ||
                it.packageName.contains(normalized, ignoreCase = true)
        } ?: return false
        val launchIntent = context.packageManager.getLaunchIntentForPackage(match.packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return true
    }

    private fun normalizeAppAlias(raw: String): String = when {
        "ইউটিউব" in raw || "youtube" in raw -> "youtube"
        "হোয়াটসঅ্যাপ" in raw || "হোয়াটসঅ্যাপ" in raw || "whatsapp" in raw -> "whatsapp"
        "ফেসবুক" in raw || "facebook" in raw -> "facebook"
        "ইনস্টাগ্রাম" in raw || "instagram" in raw -> "instagram"
        "ক্রোম" in raw || "ব্রাউজার" in raw || "chrome" in raw -> "chrome"
        "ক্যামেরা" in raw || "camera" in raw -> "camera"
        "সেটিংস" in raw || "সেটিং" in raw || "settings" in raw -> "settings"
        "প্লে স্টোর" in raw || "play store" in raw -> "play store"
        "ম্যাপ" in raw || "maps" in raw -> "maps"
        "মেসেজ" in raw || "sms" in raw || "messages" in raw -> "messages"
        "ফোন" in raw || "ডায়াল" in raw || "dialer" in raw -> "phone"
        "টিকটক" in raw || "tiktok" in raw -> "tiktok"
        "মেসেঞ্জার" in raw || "messenger" in raw -> "messenger"
        "গ্যালারি" in raw || "ফটো" in raw || "gallery" in raw || "photos" in raw -> "photos"
        "জিমেইল" in raw || "ইমেইল" in raw || "gmail" in raw -> "gmail"
        "টেলিগ্রাম" in raw || "telegram" in raw -> "telegram"
        "স্পটিফাই" in raw || "গান" in raw || "spotify" in raw -> "spotify"
        "ক্যালকুলেটর" in raw || "calculator" in raw -> "calculator"
        "ঘড়ি" in raw || "অ্যালার্ম" in raw || "clock" in raw -> "clock"
        else -> raw
    }

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    fun openOverlayPermissionSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            openAndroidSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        }
    }

    fun toggleFlashlight(enable: Boolean? = null): Result<Boolean> = runCatching {
        val target = enable ?: !isTorchOn
        val camId = cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: throw IllegalStateException("No camera flash available on this device.")
        cameraManager.setTorchMode(camId, target)
        isTorchOn = target
        target
    }

    fun getMediaVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur * 100) / max
    }

    fun setMediaVolumePercent(percent: Int) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }

    fun canWriteSystemSettings(): Boolean = Settings.System.canWrite(context)

    fun getBrightnessPercent(): Int {
        val raw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)
        return (raw.coerceIn(0, 255) * 100) / 255
    }

    fun setBrightnessPercent(percent: Int): Boolean {
        if (!Settings.System.canWrite(context)) return false
        Settings.System.putInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        )
        val val255 = ((percent.coerceIn(5, 100) / 100f) * 255f).toInt().coerceIn(10, 255)
        return Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, val255)
    }

    fun openWriteSettingsPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openAndroidSettings(action: String = Settings.ACTION_SETTINGS) {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openAccessibilitySettings() = openAndroidSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)

    fun openNotificationListenerSettings() = openAndroidSettings("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")

    fun openLiveWallpaperPicker() {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(context, ArfinWallpaperService::class.java)
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            openAndroidSettings(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
        }
    }

    fun searchContacts(query: String): List<ContactMatch> {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return emptyList()
        }
        val list = mutableListOf<ContactMatch>()
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = if (query.isNotBlank()) "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?" else null
        val selectionArgs = if (query.isNotBlank()) arrayOf("%$query%") else null
        context.contentResolver.query(uri, projection, selection, selectionArgs, "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC")?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && list.size < 30) {
                val name = cursor.getString(nameIdx).orEmpty()
                val num = cursor.getString(numIdx).orEmpty()
                if (name.isNotBlank() && num.isNotBlank()) {
                    list.add(ContactMatch(name, num))
                }
            }
        }
        return list.distinctBy { it.phoneNumber }
    }

    fun initiatePhoneCall(phoneNumber: String, directCallIfPermitted: Boolean = false) {
        val hasCallPerm = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        val action = if (directCallIfPermitted && hasCallPerm) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun prepareSms(phoneNumber: String, body: String) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}")).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openWhatsAppMessage(phoneNumber: String, message: String, business: Boolean = false): Boolean {
        val cleanDigits = phoneNumber.filter { it.isDigit() }
        val encodedMsg = URLEncoder.encode(message, "UTF-8")
        val targetPackage = if (business) "com.whatsapp.w4b" else "com.whatsapp"
        val url = if (cleanDigits.isNotBlank()) "https://wa.me/$cleanDigits?text=$encodedMsg"
        else "https://api.whatsapp.com/send?text=$encodedMsg"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage(targetPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }
    }

    fun isPackageInstalled(pkg: String): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(pkg, 0)
        }
        true
    }.getOrDefault(false)

    fun sendMediaKey(keyCode: Int) {
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    fun searchYouTube(query: String) {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val ytAppIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra("query", query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(ytAppIntent) }.onFailure {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
        }
    }

    fun playMusicSearch(query: String) {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(android.app.SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            searchYouTube(query)
        }
    }

    fun setSystemAlarm(hour: Int, minute: Int, message: String) {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun setSystemTimer(seconds: Int, message: String) {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun addCalendarEvent(title: String, description: String, startMillis: Long) {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 3_600_000L)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
