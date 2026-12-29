// SPDX-FileCopyrightText: The LineageOS Project
// SPDX-License-Identifier: Apache-2.0

package org.lineageos.pcscreensaver

import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.text.format.DateFormat
import android.view.View
import android.widget.ImageView
import android.widget.TextClock
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.random.Random

/**
 * The screensaver: a clock with the date and, when the person chose a folder, its photos one after
 * the other with a cross fade. Not interactive, so DreamService ends it on any key, click or mouse
 * movement. The clock moves to another place every minute so it does not mark the screen.
 */
class ScreensaverService : DreamService() {
    private val handler = Handler(Looper.getMainLooper())
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    private lateinit var photoViews: Array<ImageView>
    private lateinit var clockBlock: View
    private var front = 0
    private var photos: List<Uri> = emptyList()
    private var nextPhoto = 0
    private var intervalMs = Prefs.DEFAULT_INTERVAL_MS
    @Volatile private var running = false

    private val showNextPhoto = Runnable { showNextPhoto() }

    private val moveClock =
        object : Runnable {
            override fun run() {
                if (!running) return
                val parent = clockBlock.parent as View
                val freeX = (parent.width - clockBlock.width).coerceAtLeast(0)
                val freeY = (parent.height - clockBlock.height).coerceAtLeast(0)
                clockBlock
                    .animate()
                    .translationX(Random.nextInt(freeX + 1).toFloat())
                    .translationY(Random.nextInt(freeY + 1).toFloat())
                    .setDuration(MOVE_MS)
                    .start()
                handler.postDelayed(this, CLOCK_MOVE_INTERVAL_MS)
            }
        }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = true
        setContentView(R.layout.screensaver)
        photoViews =
            arrayOf(findViewById<ImageView>(R.id.photo_a), findViewById<ImageView>(R.id.photo_b))
        clockBlock = findViewById<View>(R.id.clock_block)
        val date = findViewById<TextClock>(R.id.date)
        val datePattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEMMMMd")
        date.format12Hour = datePattern
        date.format24Hour = datePattern
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        running = true
        intervalMs = Prefs.intervalMs(this)
        clockBlock.post(moveClock)
        val folder = Prefs.folder(this) ?: return
        executor.execute {
            val found = PhotoSource(contentResolver, folder).list().shuffled()
            handler.post {
                if (running && found.isNotEmpty()) {
                    photos = found
                    showNextPhoto()
                }
            }
        }
    }

    override fun onDreamingStopped() {
        stop()
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        stop()
        executor.shutdownNow()
        super.onDetachedFromWindow()
    }

    private fun stop() {
        running = false
        handler.removeCallbacksAndMessages(null)
        if (::clockBlock.isInitialized) clockBlock.removeCallbacks(moveClock)
    }

    private fun showNextPhoto() {
        if (!running || photos.isEmpty()) return
        val photo = photos[nextPhoto % photos.size]
        nextPhoto++
        val width = window?.decorView?.width?.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        val height =
            window?.decorView?.height?.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        executor.execute {
            val bitmap = PhotoSource.decode(contentResolver, photo, width, height)
            handler.post {
                if (!running) return@post
                if (bitmap == null) {
                    // An unreadable file: go on to the next one soon, without spinning.
                    handler.postDelayed(showNextPhoto, SKIP_MS)
                    return@post
                }
                crossFade(bitmap)
                handler.postDelayed(showNextPhoto, intervalMs)
            }
        }
    }

    private fun crossFade(bitmap: Bitmap) {
        val incoming = photoViews[1 - front]
        val outgoing = photoViews[front]
        incoming.setImageBitmap(bitmap)
        incoming.animate().alpha(1f).setDuration(FADE_MS).start()
        outgoing.animate().alpha(0f).setDuration(FADE_MS).withEndAction {
            outgoing.setImageDrawable(null)
        }.start()
        front = 1 - front
    }

    private companion object {
        const val FADE_MS = 1200L
        const val MOVE_MS = 2000L
        const val SKIP_MS = 1000L
        const val CLOCK_MOVE_INTERVAL_MS = 60_000L
    }
}
