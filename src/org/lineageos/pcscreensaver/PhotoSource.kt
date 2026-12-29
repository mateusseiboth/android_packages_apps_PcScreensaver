// SPDX-FileCopyrightText: The LineageOS Project
// SPDX-License-Identifier: Apache-2.0

package org.lineageos.pcscreensaver

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.util.Log

/** The photos of a document tree (the chosen folder and its subfolders, a few levels deep). */
class PhotoSource(private val resolver: ContentResolver, private val tree: Uri) {

    /** Every image under the tree, up to [MAX_PHOTOS]. Empty when the folder cannot be read. */
    fun list(): List<Uri> {
        val photos = ArrayList<Uri>()
        val rootId =
            try {
                DocumentsContract.getTreeDocumentId(tree)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "not a document tree: $tree", e)
                return photos
            }
        collect(rootId, 0, photos)
        return photos
    }

    private fun collect(parentId: String, depth: Int, photos: MutableList<Uri>) {
        if (depth > MAX_DEPTH || photos.size >= MAX_PHOTOS) return
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val projection = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_MIME_TYPE)
        val folders = ArrayList<String>()
        try {
            resolver.query(children, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext() && photos.size < MAX_PHOTOS) {
                    val id = cursor.getString(0)
                    val mime = cursor.getString(1)
                    if (id != null && mime == Document.MIME_TYPE_DIR) {
                        folders.add(id)
                    } else if (id != null && mime != null && mime.startsWith("image/")) {
                        photos.add(DocumentsContract.buildDocumentUriUsingTree(tree, id))
                    }
                }
            }
        } catch (e: Exception) {
            // The permission was taken back, the drive is gone or the provider failed: no photos
            // from this folder, the clock still shows.
            Log.w(TAG, "cannot list $children", e)
            return
        }
        for (folder in folders) collect(folder, depth + 1, photos)
    }

    companion object {
        private const val TAG = "PcScreensaver"
        private const val MAX_DEPTH = 3
        private const val MAX_PHOTOS = 2000

        /** Decodes [photo] no smaller than [width] x [height] where it can, or null if it fails. */
        fun decode(resolver: ContentResolver, photo: Uri, width: Int, height: Int): Bitmap? =
            try {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, photo)) {
                    decoder, info, _ ->
                    val sample =
                        minOf(
                            info.size.width / width.coerceAtLeast(1),
                            info.size.height / height.coerceAtLeast(1),
                        )
                    decoder.setTargetSampleSize(sample.coerceAtLeast(1))
                }
            } catch (e: Exception) {
                Log.w(TAG, "cannot decode $photo", e)
                null
            }
    }
}
