package edu.jdsgcollege.bokakhat.feature.notices

internal data class Notice(val id: String, val title: String, val category: String, val description: String)
private val examples = listOf(
    Notice("sample-1", "Examination announcement", "Exams", "Example layout for an examination notice. This is not a real announcement."),
    Notice("sample-2", "Admission information", "Admissions", "Example layout for admission information. No actual dates or requirements are implied."),
    Notice("sample-3", "Campus update", "General", "Example layout for a general college update.")
)
internal fun filterNotices(notices: List<Notice>, query: String, category: String, saved: Set<String>, onlySaved: Boolean): List<Notice> =
    notices.filter { n -> (category == "All" || n.category == category) &&
        (!onlySaved || n.id in saved) && (n.title.contains(query.trim(), true) || n.description.contains(query.trim(), true)) }

internal interface NoticeRepository { fun notices(preview: Boolean): List<Notice> }
internal class PreviewNoticeRepository : NoticeRepository {
    override fun notices(preview: Boolean): List<Notice> = if (preview) examples else emptyList()
}
