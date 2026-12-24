package com.pixchord.widget

import android.content.Context

/**
 * No-op stand-in for the home-screen widget publisher (BitChord
 * widget/MediaWidget.kt, GPL-3.0). The widget layouts/providers return in
 * a later pass; [MediaWidgetSnapshot] persistence stays real, so the
 * service's publish path is unchanged — only the RemoteViews draw is off.
 */
object MediaWidget {
    fun refresh(context: Context) = Unit
}
