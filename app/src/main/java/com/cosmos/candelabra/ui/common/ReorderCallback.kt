package com.cosmos.candelabra.ui.common

import android.view.HapticFeedbackConstants
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView

/**
 * Lets the user long press an item and drag it to another position.
 *
 * @param onReordered called with the symbols in their new order once the item is dropped
 */
class ReorderCallback(
    private val recyclerView: RecyclerView,
    private val adapter: ReorderableAdapter<*, *>,
    private val onReordered: (List<String>) -> Unit
) : ItemTouchHelper.SimpleCallback(
    ItemTouchHelper.UP or ItemTouchHelper.DOWN or ItemTouchHelper.START or ItemTouchHelper.END,
    0
) {

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
    ): Boolean {
        val from = viewHolder.adapterPosition
        val to = target.adapterPosition
        if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false

        adapter.moveItem(from, to)
        return true
    }

    /**
     * By default, an item has to be dragged past the edge of another one to take its place. Like in
     * a launcher, only require its center to be over the other item.
     */
    override fun chooseDropTarget(
        selected: RecyclerView.ViewHolder,
        dropTargets: MutableList<RecyclerView.ViewHolder>,
        curX: Int,
        curY: Int
    ): RecyclerView.ViewHolder? {
        val centerX = curX + selected.itemView.width / 2
        val centerY = curY + selected.itemView.height / 2
        return dropTargets.find {
            centerX in it.itemView.left..it.itemView.right &&
                    centerY in it.itemView.top..it.itemView.bottom
        }
    }

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit

    override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
        super.onSelectedChanged(viewHolder, actionState)

        if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
            adapter.startDrag()
            viewHolder.itemView.apply {
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                animate().scaleX(DRAG_SCALE).scaleY(DRAG_SCALE).setDuration(SCALE_DURATION).start()
            }
        } else if (actionState == ItemTouchHelper.ACTION_STATE_IDLE) {
            // The list cannot be updated right away if it is being laid out
            recyclerView.post { adapter.stopDrag()?.let(onReordered) }
        }
    }

    override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        super.clearView(recyclerView, viewHolder)
        viewHolder.itemView.animate().scaleX(1F).scaleY(1F).setDuration(SCALE_DURATION).start()
    }

    companion object {
        private const val DRAG_SCALE = 1.05F
        private const val SCALE_DURATION = 150L
    }
}
