package com.prince.ghanaianteacherslessonaid.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.prince.ghanaianteacherslessonaid.data.repository.PdfSource
import java.io.File
import java.io.FileOutputStream

/** Sharing helpers: any app, or straight to WhatsApp. Everything shared is copied into cache/shared. */
object ShareUtil {

    /** Copies a bundled PDF into cache/shared/<unique folder>/ and returns a shareable content uri. */
    fun pdfAssetUri(context: Context, assetPdfPath: String): Uri {
        // A folder per document: many PDFs share the same file name (e.g. "English Language.pdf").
        val dir = File(File(context.cacheDir, "shared"), Integer.toHexString(assetPdfPath.hashCode())).apply { mkdirs() }
        val file = File(dir, assetPdfPath.substringAfterLast('/'))
        PdfSource.open(context, assetPdfPath).use { input ->
            FileOutputStream(file).use { output -> input.copyTo(output) }
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /** Writes [content] to cache/shared/<name> and returns a uri for it. */
    fun textFileUri(context: Context, name: String, content: ByteArray): Uri {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, name)
        file.writeBytes(content)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun shareFile(context: Context, uri: Uri, mime: String, chooserTitle: String = "Share", whatsApp: Boolean = false, caption: String? = null) {
        val base = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            if (caption != null) putExtra(Intent.EXTRA_TEXT, caption)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (whatsApp) {
            for (pkg in WHATSAPP_PACKAGES) {
                try {
                    context.startActivity(Intent(base).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    return
                } catch (_: ActivityNotFoundException) {
                    // try the next WhatsApp flavour
                }
            }
            Toast.makeText(context, "WhatsApp is not installed. Choose another app.", Toast.LENGTH_SHORT).show()
        }
        context.startActivity(Intent.createChooser(base, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Shares several files at once (e.g. a folder of lesson plans) with any app, WhatsApp included. */
    fun shareFiles(context: Context, uris: List<Uri>, mime: String = "application/pdf", chooserTitle: String = "Share", whatsApp: Boolean = false) {
        if (uris.isEmpty()) return
        val base = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mime
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            val cd = ClipData.newRawUri("", uris.first())
            uris.drop(1).forEach { cd.addItem(ClipData.Item(it)) }
            clipData = cd
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (whatsApp) {
            for (pkg in WHATSAPP_PACKAGES) {
                try {
                    context.startActivity(Intent(base).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    return
                } catch (_: ActivityNotFoundException) {
                }
            }
            Toast.makeText(context, "WhatsApp is not installed. Choose another app.", Toast.LENGTH_SHORT).show()
        }
        context.startActivity(Intent.createChooser(base, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Copies an imported PDF into cache/shared so it can be shared through the FileProvider. */
    fun importedPdfUri(context: Context, pdfPath: String): Uri {
        val src = com.prince.ghanaianteacherslessonaid.data.repository.PdfSource.importedFile(context, pdfPath)
        val dir = File(context.cacheDir, "shared/" + Integer.toHexString(pdfPath.hashCode())).apply { mkdirs() }
        val out = File(dir, src.name)
        if (!out.exists()) src.copyTo(out, overwrite = true)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", out)
    }

    fun shareText(context: Context, text: String, whatsApp: Boolean = false) {
        val base = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        if (whatsApp) {
            for (pkg in WHATSAPP_PACKAGES) {
                try {
                    context.startActivity(Intent(base).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    return
                } catch (_: ActivityNotFoundException) {
                }
            }
            Toast.makeText(context, "WhatsApp is not installed. Choose another app.", Toast.LENGTH_SHORT).show()
        }
        context.startActivity(Intent.createChooser(base, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")
}
