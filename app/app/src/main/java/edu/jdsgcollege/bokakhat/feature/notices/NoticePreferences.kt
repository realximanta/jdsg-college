package edu.jdsgcollege.bokakhat.feature.notices

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal class NoticePreferences(context: Context) : NoticeStorage {
    private val prefs = context.applicationContext.getSharedPreferences("campus_notice_board_v1", Context.MODE_PRIVATE)

    override var feed: NoticeFeed?
        get() = runCatching {
            val obj = JSONObject(prefs.getString("feed", null) ?: return null)
            val time = obj.getLong("updatedAt")
            require(time > 0)
            NoticeFeed(decode(obj.getJSONArray("notices")), time, obj.optBoolean("stale", false))
        }.getOrNull()
        set(value) {
            if (value == null) prefs.edit().remove("feed").apply()
            else prefs.edit().putString("feed", JSONObject().put("updatedAt", value.updatedAt)
                .put("stale", value.stale).put("notices", encode(value.notices)).toString()).apply()
        }

    override var bookmarks: List<Notice>
        get() = runCatching { decode(JSONArray(prefs.getString("bookmarks", "[]"))) }.getOrDefault(emptyList())
        set(value) { prefs.edit().putString("bookmarks", encode(value).toString()).apply() }

    private fun encode(rows: List<Notice>) = JSONArray().apply {
        rows.forEach { n -> put(JSONObject().put("id",n.id).put("title",n.title).put("category",n.category)
            .put("description",n.description).put("sourceUrl",n.sourceUrl).put("publishedAt", n.publishedAt)) }
    }

    private fun decode(rows: JSONArray) = buildList {
        for (i in 0 until minOf(rows.length(), 500)) {
            val n = rows.optJSONObject(i) ?: continue
            val url = officialNoticeUrl(n.optString("sourceUrl")) ?: continue
            val id = n.optString("id").takeIf { it.toLongOrNull()?.let { value -> value > 0 } == true } ?: continue
            val title = n.optString("title").trim().take(256)
            if (title.isNotBlank()) add(Notice(id, title, n.optString("category"), n.optString("description").take(512), url, n.optString("publishedAt").take(40)))
        }
    }.distinctBy { it.id }
}
