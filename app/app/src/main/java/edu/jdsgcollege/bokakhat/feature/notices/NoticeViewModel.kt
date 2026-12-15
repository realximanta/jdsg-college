package edu.jdsgcollege.bokakhat.feature.notices

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel

internal class NoticeViewModel : ViewModel() {
    private val repository: NoticeRepository = PreviewNoticeRepository()
    var preview by mutableStateOf(false)
    var query by mutableStateOf("")
    var category by mutableStateOf("All")
    var onlySaved by mutableStateOf(false)
    var savedIds by mutableStateOf(emptySet<String>())
        private set
    val filtered: List<Notice>
        get() = filterNotices(repository.notices(preview), query, category, savedIds, onlySaved)
    fun toggleSaved(id: String) {
        if (repository.notices(true).none { it.id == id }) return
        savedIds = if (id in savedIds) savedIds - id else savedIds + id
    }
}
