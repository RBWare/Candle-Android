package com.cosmos.candelabra.util.extension

/**
 * Sort a list according to the given symbols. Items that are not part of the order are kept in
 * their original order, at the end of the list.
 */
fun <T> List<T>.sortedByOrder(order: List<String>, symbol: (T) -> String): List<T> {
    val positions = order.withIndex().associate { it.value to it.index }
    return sortedBy { positions[symbol(it)] ?: Int.MAX_VALUE }
}

/**
 * Apply a new order to a list of symbols. Symbols that are missing from the new order keep their
 * current position.
 */
fun List<String>.reorderedWith(newOrder: List<String>): List<String> {
    val moved = newOrder.filter { it in this }
    val iterator = moved.iterator()
    return map { if (it in moved) iterator.next() else it }
}
