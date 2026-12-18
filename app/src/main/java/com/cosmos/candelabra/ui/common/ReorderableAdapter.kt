package com.cosmos.candelabra.ui.common

import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.cosmos.candelabra.util.extension.sortedByOrder

/**
 * List adapter whose items can be moved by the user.
 *
 * Updates are applied synchronously (unlike ListAdapter), so that positions are always accurate
 * while an item is being dragged. Data received during a drag is held back until the item is
 * dropped.
 */
abstract class ReorderableAdapter<T : Any, VH : RecyclerView.ViewHolder>(
    private val comparator: DiffUtil.ItemCallback<T>
) : RecyclerView.Adapter<VH>() {

    private var displayedItems: List<T> = emptyList()
    private var latestItems: List<T>? = null
    private var order: List<String>? = null

    private var symbolsBeforeDrag: List<String>? = null

    protected abstract fun getSymbol(item: T): String

    protected fun getItem(position: Int): T = displayedItems[position]

    override fun getItemCount(): Int = displayedItems.size

    fun submitList(items: List<T>) {
        latestItems = items
        render()
    }

    fun submitOrder(symbols: List<String>) {
        order = symbols
        render()
    }

    fun startDrag() {
        symbolsBeforeDrag = displayedItems.map(::getSymbol)
    }

    fun moveItem(from: Int, to: Int) {
        displayedItems = displayedItems.toMutableList().apply { add(to, removeAt(from)) }
        notifyItemMoved(from, to)
    }

    /**
     * @return the symbols in their new order, or null if the order did not change
     */
    fun stopDrag(): List<String>? {
        val oldSymbols = symbolsBeforeDrag ?: return null
        val newSymbols = displayedItems.map(::getSymbol)
        val hasChanged = newSymbols != oldSymbols

        symbolsBeforeDrag = null
        if (hasChanged) order = newSymbols
        render()

        return newSymbols.takeIf { hasChanged }
    }

    private fun render() {
        if (symbolsBeforeDrag != null) return

        // Wait for the order to be known to avoid moving the items right after displaying them
        val newItems = latestItems?.sortedByOrder(order ?: return, ::getSymbol) ?: return
        val oldItems = displayedItems

        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldItems.size

            override fun getNewListSize(): Int = newItems.size

            override fun areItemsTheSame(oldPosition: Int, newPosition: Int): Boolean {
                return comparator.areItemsTheSame(oldItems[oldPosition], newItems[newPosition])
            }

            override fun areContentsTheSame(oldPosition: Int, newPosition: Int): Boolean {
                return comparator.areContentsTheSame(oldItems[oldPosition], newItems[newPosition])
            }

            override fun getChangePayload(oldPosition: Int, newPosition: Int): Any? {
                return comparator.getChangePayload(oldItems[oldPosition], newItems[newPosition])
            }
        })

        displayedItems = newItems
        diff.dispatchUpdatesTo(this)
    }
}
