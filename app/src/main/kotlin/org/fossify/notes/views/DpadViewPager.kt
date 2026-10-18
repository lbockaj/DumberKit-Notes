package org.fossify.notes.views

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import com.duolingo.open.rtlviewpager.RtlViewPager

/**
 * The notes are opened from the start screen's list one at a time: no swiping between them, and the left/right arrows
 * only move the cursor, they never switch to the next note.
 */
class DpadViewPager(context: Context, attrs: AttributeSet?) : RtlViewPager(context, attrs) {
    init {
        defaultFocusHighlightEnabled = false
    }

    override fun executeKeyEvent(event: KeyEvent) = false

    override fun onInterceptTouchEvent(event: MotionEvent) = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent) = false
}
