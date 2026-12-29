// SPDX-FileCopyrightText: The LineageOS Project
// SPDX-License-Identifier: Apache-2.0

package org.lineageos.pcscreensaver

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri

/**
 * The screensaver's choices: the photo folder (a document tree the person picked, read through its
 * persisted permission) and how long each photo stays. Kept in device protected storage, so a read
 * never fails while the user's storage is still locked.
 */
object Prefs {
    private const val FILE = "screensaver"
    private const val KEY_FOLDER = "folder"
    private const val KEY_INTERVAL = "interval_ms"

    val INTERVALS_MS = longArrayOf(10_000L, 30_000L, 60_000L)
    const val DEFAULT_INTERVAL_MS = 30_000L

    private fun prefs(context: Context): SharedPreferences =
        context.createDeviceProtectedStorageContext()
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun folder(context: Context): Uri? =
        prefs(context).getString(KEY_FOLDER, null)?.let(Uri::parse)

    fun setFolder(context: Context, folder: Uri?) {
        prefs(context).edit().putString(KEY_FOLDER, folder?.toString()).apply()
    }

    fun intervalMs(context: Context): Long {
        val value = prefs(context).getLong(KEY_INTERVAL, DEFAULT_INTERVAL_MS)
        return if (value in INTERVALS_MS) value else DEFAULT_INTERVAL_MS
    }

    fun setIntervalMs(context: Context, value: Long) {
        prefs(context).edit().putLong(KEY_INTERVAL, value).apply()
    }
}
