package com.drivedash.launcher.feature.phone

import com.drivedash.launcher.core.contracts.QuickContact
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure Kotlin helpers for phone number sanitization, call timer formatting,
 * and quick-dial favorites persistence.
 */
object PhoneLogic {
  private val ALLOWED_CHARS = Regex("""[^0-9+*#]""")

  fun normalizeDialNumber(raw: String): String =
    raw.replace(ALLOWED_CHARS, "").take(24)

  fun formatCallDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return if (mins >= 60) {
      val hrs = mins / 60
      val remMins = mins % 60
      String.format(Locale.US, "%d:%02d:%02d", hrs, remMins, secs)
    } else {
      String.format(Locale.US, "%02d:%02d", mins, secs)
    }
  }

  fun encodeFavorites(favorites: List<QuickContact>): String {
    val array = JSONArray()
    favorites.forEach { contact ->
      array.put(
        JSONObject().apply {
          put("id", contact.id)
          put("name", contact.name)
          put("number", contact.number)
        },
      )
    }
    return array.toString()
  }

  fun decodeFavorites(raw: String): List<QuickContact> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString("id").trim()
          val name = obj.optString("name").trim()
          val number = normalizeDialNumber(obj.optString("number"))
          if (id.isNotEmpty() && name.isNotEmpty() && number.isNotEmpty()) {
            add(QuickContact(id = id, name = name, number = number))
          }
        }
      }
    }.getOrDefault(emptyList())
  }
}
