package edu.jdsgcollege.bokakhat.feature.notices

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import edu.jdsgcollege.bokakhat.BuildConfig
import edu.jdsgcollege.bokakhat.data.local.NoticeAlerts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class NoticeViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = NoticeRepository(NoticePreferences(app), PublicNoticeSource(BuildConfig.API_BASE_URL))
    private var feed by mutableStateOf(repository.cached)
    private var saved by mutableStateOf(repository.saved)
    var query by mutableStateOf("")
    var category by mutableStateOf("All")
    var onlySaved by mutableStateOf(false)
    var refreshing by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(if (feed?.stale == true) STALE else null)
        private set
    val sourceLabel = "College website · Notifications"
    val lastUpdatedAt get() = feed?.updatedAt
    val savedIds get() = saved.map { it.id }.toSet()
    val latest get() = feed?.notices.orEmpty()
    val filtered get() = filterNotices(if (onlySaved) saved else latest, query, category, savedIds, onlySaved)

    init { if (feed?.isFresh(System.currentTimeMillis()) != true) refresh() }

    fun refresh() {
        if (refreshing) return
        refreshing = true
        error = null
        viewModelScope.launch {
            try {
                val previous = feed
                val result = withContext(Dispatchers.IO) { repository.refresh() }
                feed = result
                if (result.stale) error = STALE
                val count = newNoticeCount(previous, result)
                if (count > 0) NoticeAlerts.post(getApplication(), count)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = if (feed != null) "Couldn’t refresh. Showing the last saved update."
                    else "Couldn’t reach the notice source. Retry or open the college website."
            } finally {
                refreshing = false
            }
        }
    }

    fun toggleSaved(id: String) {
        if (repository.toggleSaved(id)) saved = repository.saved
        else if (saved.size >= 500) error = "Saved notices are full. Remove a bookmark to save another."
    }
    private companion object { const val STALE = "The notice service is showing its last saved update." }
}
