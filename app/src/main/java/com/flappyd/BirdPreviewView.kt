package com.flappyd

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View

/** Lightweight View that draws the bird sprite on the Main Menu screen. */
class BirdPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var previewBird: Bird? = null

    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) {
        super.onSizeChanged(w, h, oldW, oldH)
        if (w > 0 && h > 0) {
            previewBird = Bird(w, h).also { it.x = w / 2f; it.y = h / 2f }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        previewBird?.draw(canvas)
    }
}
