package com.prince.ghanaianteacherslessonaid.data.repository

import android.content.Context
import java.io.File
import java.io.InputStream

/**
 * Where a library PDF's bytes come from. Most PDFs are bundled in the app (assets/pdfs), but
 * teachers can also import packs received from colleagues; those live in files/imported and
 * show up in the library under the "Imported" collection.
 */
object PdfSource {
    const val IMPORTED_PREFIX = "Imported/"

    fun importedRoot(context: Context): File = File(context.filesDir, "imported").apply { mkdirs() }

    fun isImported(pdfPath: String) = pdfPath.startsWith(IMPORTED_PREFIX)

    fun importedFile(context: Context, pdfPath: String): File =
        File(importedRoot(context), pdfPath.removePrefix(IMPORTED_PREFIX))

    fun open(context: Context, pdfPath: String): InputStream =
        if (isImported(pdfPath)) importedFile(context, pdfPath).inputStream()
        else context.assets.open("${CatalogRepository.BASE_PATH}/$pdfPath")
}
