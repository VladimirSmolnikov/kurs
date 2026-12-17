package ru.home.tools.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.home.tools.R
import java.io.File
import java.util.UUID

/**
 * Photos and videos are kept inside the app's private storage: picker URIs expire after a reboot,
 * which would break an offline app, so everything picked from the gallery is copied.
 */
class MediaStorage(private val context: Context) {

    private val dir: File get() = File(context.filesDir, "media").apply { mkdirs() }

    /** Target for the system camera (TakePicture / CaptureVideo); returns content uri and the stored string. */
    fun newCapture(extension: String): Pair<Uri, String> {
        val file = File(dir, "${UUID.randomUUID()}.$extension")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.media", file)
        return uri to uri.toString()
    }

    suspend fun importCopy(source: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val type = context.contentResolver.getType(source).orEmpty()
            val file = File(dir, "${UUID.randomUUID()}.${if (type.startsWith("video")) "mp4" else "jpg"}")
            context.contentResolver.openInputStream(source)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
            FileProvider.getUriForFile(context, "${context.packageName}.media", file).toString()
        }.getOrNull()
    }

    companion object {
        private val demo = mapOf(
            "perforator_bosch" to R.drawable.demo_perforator_bosch,
            "perforator_dewalt" to R.drawable.demo_perforator_dewalt,
            "hammer_drill_makita" to R.drawable.demo_hammer_drill_makita,
            "drill_makita" to R.drawable.demo_drill_makita,
            "drill_dewalt" to R.drawable.demo_drill_dewalt,
            "screwdriver_dewalt" to R.drawable.demo_screwdriver_dewalt,
            "jigsaw_bosch" to R.drawable.demo_jigsaw_bosch,
            "circular_saw_dewalt" to R.drawable.demo_circular_saw_dewalt,
            "recip_saw_makita" to R.drawable.demo_recip_saw_makita,
            "sander_makita" to R.drawable.demo_sander_makita,
            "heat_gun" to R.drawable.demo_heat_gun,
            "ladder" to R.drawable.demo_ladder,
            "vacuum" to R.drawable.demo_vacuum,
        )

        /** Demo photos ship as drawables ("demo:name") and go through the same AsyncImage path as user photos. */
        fun model(uri: String): Any = if (uri.startsWith("demo:")) demo[uri.removePrefix("demo:")] ?: uri else uri
    }
}
