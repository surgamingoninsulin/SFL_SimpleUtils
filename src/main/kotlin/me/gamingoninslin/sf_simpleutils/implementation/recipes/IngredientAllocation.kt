package me.gamingoninslin.sf_simpleutils.implementation.recipes

/** Allocate each inventory item once, allowing alternative ingredients to share supplies. */
internal fun allocateIngredients(required: IntArray, available: IntArray, accepts: Array<BooleanArray>): IntArray {
    val source = required.size + available.size
    val sink = source + 1
    val capacity = Array(sink + 1) { IntArray(sink + 1) }
    for (i in available.indices) {
        capacity[source][i] = available[i]
        for (j in required.indices) {
            if (accepts[j][i]) capacity[i][available.size + j] = available[i]
        }
    }
    for (j in required.indices) capacity[available.size + j][sink] = required[j]
    while (true) {
        val parent = IntArray(sink + 1) { -1 }
        val queue = ArrayDeque<Int>()
        queue.add(source)
        parent[source] = source
        while (queue.isNotEmpty() && parent[sink] == -1) {
            val node = queue.removeFirst()
            for (next in capacity.indices) {
                if (parent[next] == -1 && capacity[node][next] > 0) {
                    parent[next] = node
                    queue.add(next)
                }
            }
        }
        if (parent[sink] == -1) break
        var amount = Int.MAX_VALUE
        var node = sink
        while (node != source) {
            amount = minOf(amount, capacity[parent[node]][node])
            node = parent[node]
        }
        node = sink
        while (node != source) {
            val previous = parent[node]
            capacity[previous][node] -= amount
            capacity[node][previous] += amount
            node = previous
        }
    }
    return IntArray(required.size) { required[it] - capacity[available.size + it][sink] }
}
