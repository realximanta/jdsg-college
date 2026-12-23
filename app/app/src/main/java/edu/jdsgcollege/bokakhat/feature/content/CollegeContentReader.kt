package edu.jdsgcollege.bokakhat.feature.content

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.IOException

private sealed interface ReadState<out T> {
    data object Loading : ReadState<Nothing>
    data object Failed : ReadState<Nothing>
    data class Ready<T>(val value: T) : ReadState<T>
}

// Serialise native decoding so quickly changing pages cannot allocate several page bitmaps in parallel.
private val previewDecodeLock = Mutex()
private val readCollegeArticle: (String, String?) -> CollegeArticle = { url, id -> CollegeContentSource().fetch(url, id) }

/** Standalone native screen content. The caller supplies a bounded viewport and its back navigation. */
@Composable
internal fun CollegeContentReader(
    sourceUrl: String,
    postId: String? = null,
    fallbackTitle: String? = null,
    fallbackText: String? = null,
    fetch: (String, String?) -> CollegeArticle = readCollegeArticle
) {
    key(sourceUrl, postId) {
        var attempt by remember { mutableIntStateOf(0) }
        var result by remember { mutableStateOf<ReadState<CollegeArticle>>(ReadState.Loading) }
        LaunchedEffect(sourceUrl, postId, attempt, fetch) {
            result = ReadState.Loading
            result = try { ReadState.Ready(withContext(Dispatchers.IO) { fetch(sourceUrl, postId) }) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { ReadState.Failed }
        }
        val article = (result as? ReadState.Ready<CollegeArticle>)?.value
        val title = article?.title?.takeIf(String::isNotBlank) ?: fallbackTitle?.takeIf(String::isNotBlank) ?: "College information"
        val paragraphs = remember(article) {
            article?.text.orEmpty().lineSequence().map(String::trim).filter(String::isNotEmpty)
                .flatMap { line -> line.chunked(4000).asSequence() }.toList()
        }
        // Direct attachment-only notices display their first page without a second trip to a browser.
        var selected by rememberSaveable(article?.sourceUrl, article?.attachments?.size) {
            mutableIntStateOf(if (article != null && shouldAutoPreviewReader(
                article.text, article.attachments.map { it.label }, postId != null, article.title
            )) 0 else -1)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("college-reader"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("COLLEGE PUBLICATION", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                SelectionContainer {
                    Text(title, Modifier.testTag("reader-title").semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                }
                article?.publishedAt?.takeIf(String::isNotBlank)?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it.substringBefore('T'), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                }
            }
            when {
                result === ReadState.Loading -> item {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Loading from the college…", style = MaterialTheme.typography.bodySmall)
                }
                result === ReadState.Failed -> item {
                    Text("The full college publication couldn’t be loaded. Check your connection and try again.")
                    fallbackText?.trim()?.takeIf(String::isNotEmpty)?.let { Text("Preview only: $it", style = MaterialTheme.typography.bodySmall) }
                    OutlinedButton(onClick = { attempt++ }, modifier = Modifier.testTag("reader-retry")) { Text("Try again") }
                }
                article != null && paragraphs.isEmpty() && article.attachments.isEmpty() -> item {
                    Text("The college hasn’t provided readable text or a supported attachment on this page.")
                }
            }
            itemsIndexed(paragraphs) { i, paragraph ->
                SelectionContainer { Text(paragraph, if (i == 0) Modifier.testTag("reader-body") else Modifier, style = MaterialTheme.typography.bodyLarge) }
            }
            val attachments = article?.attachments.orEmpty()
            if (attachments.isNotEmpty()) item {
                Text("Attachments", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            }
            itemsIndexed(attachments) { i, attachment ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val kind = if (attachment.mime == "application/pdf") "PDF" else "Image"
                    OutlinedButton(
                        onClick = { selected = if (selected == i) -1 else i },
                        modifier = Modifier.fillMaxWidth().testTag("reader-attachment-$i")
                    ) {
                        Text((if (selected == i) "Close " else "View ") + kind + ": " + attachment.label)
                    }
                    if (selected == i) key(attachment.url) { AttachmentPreview(attachment) }
                }
            }
            item {
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text("Source: JDSG College · jdsgcollege.edu.in", Modifier.testTag("reader-source"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private data class LocalAttachment(val file: File, val mime: String)

private fun createReaderFile(context: Context): File {
    val folder = File(context.cacheDir, "college-reader")
    if (!folder.mkdirs() && !folder.isDirectory) throw IOException("Preview storage unavailable")
    // App process death skips composable cleanup; expire abandoned temp files on the next preview.
    val cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000
    folder.listFiles()?.filter { it.name.startsWith("view-") && it.lastModified() < cutoff }?.forEach { it.delete() }
    return File.createTempFile("view-", ".tmp", folder)
}

@Composable
private fun AttachmentPreview(attachment: CollegeAttachment) {
    val context = LocalContext.current.applicationContext
    var attempt by remember { mutableIntStateOf(0) }
    var downloaded by remember { mutableStateOf<ReadState<LocalAttachment>>(ReadState.Loading) }
    LaunchedEffect(attachment, attempt) {
        var ownedFile: File? = null
        downloaded = ReadState.Loading
        try {
            val valid = withContext(Dispatchers.IO) {
                val file = createReaderFile(context)
                ownedFile = file
                LocalAttachment(file, downloadReaderAttachment(file, attachment))
            }
            downloaded = ReadState.Ready(valid)
            // The file belongs to this view and is discarded as soon as the view closes.
            awaitCancellation()
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { downloaded = ReadState.Failed }
        finally { withContext(NonCancellable + Dispatchers.IO) { ownedFile?.delete() } }
    }
    when (val state = downloaded) {
        ReadState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
        ReadState.Failed -> {
            Text("Couldn’t preview this file. It may be offline, unsupported, or larger than 12 MB.")
            TextButton(onClick = { attempt++ }) { Text("Retry attachment") }
        }
        is ReadState.Ready -> key(state.value.file) { NativePageViewer(state.value, attachment.label) }
    }
}

@Composable
private fun NativePageViewer(document: LocalAttachment, label: String) {
    var page by rememberSaveable(document.file.name) { mutableIntStateOf(0) }
    var retry by remember { mutableIntStateOf(0) }
    var enlarged by rememberSaveable { mutableStateOf(false) }
    key(page, retry) {
        var rendered by remember { mutableStateOf<ReadState<RenderedSheet>>(ReadState.Loading) }
        LaunchedEffect(document, page, retry) {
            var notDisplayed: RenderedSheet? = null
            try {
                val output = withContext(Dispatchers.IO) {
                    previewDecodeLock.withLock { renderReaderSheet(document.file, document.mime, page).also { notDisplayed = it } }
                }
                // Compose/display lists now own the bitmap. Premature recycle here would break an in-flight draw.
                rendered = ReadState.Ready(output)
                notDisplayed = null
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { rendered = ReadState.Failed }
            finally { notDisplayed?.bitmap?.recycle() }
        }
        when (val frame = rendered) {
            ReadState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            ReadState.Failed -> {
                Text("This page can’t be displayed. It may be damaged or password-protected.")
                Row {
                    if (page > 0) TextButton(onClick = { page-- }) { Text("Previous page") }
                    TextButton(onClick = { retry++ }) { Text("Retry page") }
                }
            }
            is ReadState.Ready -> {
                val sheet = frame.value
                val bitmap = sheet.bitmap
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (document.mime == "application/pdf") {
                        Text("Page ${page + 1} of ${sheet.pageCount}", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { page-- }, enabled = page > 0) { Text("Previous") }
                            OutlinedButton(onClick = { page++ }, enabled = page + 1 < sheet.pageCount) { Text("Next") }
                        }
                    }
                    TextButton(onClick = { enlarged = !enlarged }) { Text(if (enlarged) "Fit to width" else "Enlarge") }
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val targetWidth = maxWidth * if (enlarged) 2f else 1f
                        Row(Modifier.horizontalScroll(rememberScrollState())) {
                            Image(bitmap.asImageBitmap(), "$label, page ${page + 1}", Modifier.width(targetWidth)
                                .aspectRatio(bitmap.width.toFloat() / bitmap.height), contentScale = ContentScale.Fit)
                        }
                    }
                }
            }
        }
    }
}
