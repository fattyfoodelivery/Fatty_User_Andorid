package com.orikino.fatty.utils

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView

/** Adds [spacingPx] between vertical list items (none after the last one, none on the sides). */
class VerticalSpaceItemDecoration(private val spacingPx: Int) : RecyclerView.ItemDecoration() {
    override fun getItemOffsets(
        outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State
    ) {
        val isLast = parent.getChildAdapterPosition(view) == state.itemCount - 1
        outRect.bottom = if (isLast) 0 else spacingPx
    }
}
