package edu.jdsgcollege.bokakhat.feature.content

import org.junit.Assert.*
import org.junit.Test

/** Runs with Android's real org.json implementation, not the SDK's JVM mock. */
class CollegeRestArticleTest {
    private val link = "https://jdsgcollege.edu.in/exam-notice/"

    @Test fun usesExactPublishedPostAndItsMedia() {
        val source = CollegeContentSource { _, type ->
            assertEquals("application/json",type)
            """{"id":15,"link":"$link","title":{"rendered":"Exam &amp; hall"},"date_gmt":"2026-04-03T12:30:00","content":{"rendered":"<p>Read the timetable.</p><img src='/wp-content/uploads/2026/timetable.jpg'>","protected":false}}"""
        }
        val result = source.fetch(link,"15")
        assertEquals("Exam & hall",result.title)
        assertEquals("2026-04-03T12:30:00Z",result.publishedAt)
        assertEquals("Read the timetable.",result.text)
        assertEquals("image/jpeg",result.attachments.single().mime)
    }

    @Test fun mismatchedIdentityOrProtectedRestNeverSubstitutesAnotherNotice() {
        for ((id, postLink, protected) in listOf(Triple(14,link,false), Triple(15,link+"wrong/",false),Triple(15,link,true))) {
            val source = CollegeContentSource { _, type ->
                if (type == "application/json")
                    """{"id":$id,"link":"$postLink","title":{"rendered":"Wrong"},"content":{"rendered":"Do not display","protected":$protected}}"""
                else "<title>Exam notice</title><main><article class='entry-content'><p>Official public text.</p></article></main>"
            }
            assertEquals("Official public text.",source.fetch(link,"15").text)
        }
    }
}
