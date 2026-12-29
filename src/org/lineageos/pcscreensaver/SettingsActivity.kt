// SPDX-FileCopyrightText: The LineageOS Project
// SPDX-License-Identifier: Apache-2.0

package org.lineageos.pcscreensaver

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.util.Log
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView

/** The screensaver's settings: the photo folder and how long each photo stays. */
class SettingsActivity : Activity() {
    private lateinit var folderSummary: TextView
    private lateinit var clearButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.settings)
        folderSummary = findViewById<TextView>(R.id.folder_summary)
        clearButton = findViewById<Button>(R.id.clear_folder)
        findViewById<Button>(R.id.choose_folder).setOnClickListener { chooseFolder() }
        clearButton.setOnClickListener { setFolder(null) }
        bindInterval(findViewById<RadioGroup>(R.id.interval))
        showFolder()
    }

    private fun bindInterval(group: RadioGroup) {
        val ids = intArrayOf(R.id.interval_10s, R.id.interval_30s, R.id.interval_1m)
        val current = Prefs.INTERVALS_MS.indexOf(Prefs.intervalMs(this))
        group.check(ids[current.coerceAtLeast(0)])
        group.setOnCheckedChangeListener { _, checkedId ->
            val index = ids.indexOf(checkedId)
            if (index >= 0) Prefs.setIntervalMs(this, Prefs.INTERVALS_MS[index])
        }
    }

    private fun chooseFolder() {
        val intent =
            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                .addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                )
        try {
            startActivityForResult(intent, REQUEST_FOLDER)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "no folder picker", e)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val folder = data?.data
        if (requestCode != REQUEST_FOLDER || resultCode != RESULT_OK || folder == null) return
        try {
            contentResolver.takePersistableUriPermission(
                folder,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "cannot keep access to $folder", e)
            return
        }
        setFolder(folder)
    }

    /** Keeps [folder] (null: clock only) and gives back the access to the folder chosen before. */
    private fun setFolder(folder: Uri?) {
        val previous = Prefs.folder(this)
        if (previous != null && previous != folder) {
            try {
                contentResolver.releasePersistableUriPermission(
                    previous,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (e: SecurityException) {
                Log.w(TAG, "no access to release for $previous", e)
            }
        }
        Prefs.setFolder(this, folder)
        showFolder()
    }

    private fun showFolder() {
        val folder = Prefs.folder(this)
        val name = folder?.let(::folderName)
        folderSummary.text =
            if (name != null) getString(R.string.folder_chosen, name)
            else getString(R.string.folder_none)
        clearButton.isEnabled = folder != null
    }

    private fun folderName(tree: Uri): String? =
        try {
            val document =
                DocumentsContract.buildDocumentUriUsingTree(
                    tree,
                    DocumentsContract.getTreeDocumentId(tree),
                )
            contentResolver
                .query(document, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        } catch (e: Exception) {
            Log.w(TAG, "cannot read the name of $tree", e)
            null
        }

    private companion object {
        const val TAG = "PcScreensaver"
        const val REQUEST_FOLDER = 1
    }
}
