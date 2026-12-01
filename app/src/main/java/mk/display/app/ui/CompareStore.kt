package mk.display.app.ui

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList

/**
 * The compare tray, held in memory for the session. The server takes at most
 * three ids per request, so the tray caps at three too and says so rather than
 * silently dropping one.
 */
class CompareStore {
    val ids: SnapshotStateList<String> = mutableStateListOf()

    val isFull: Boolean get() = ids.size >= MAX

    fun contains(id: String) = ids.contains(id)

    /** Returns false when the tray is full, so the caller can explain why. */
    fun toggle(id: String): Boolean {
        if (ids.contains(id)) {
            ids.remove(id)
            return true
        }
        if (isFull) return false
        ids.add(id)
        return true
    }

    fun remove(id: String) = ids.remove(id)

    fun clear() = ids.clear()

    companion object {
        const val MAX = 3
    }
}

val LocalCompareStore = compositionLocalOf { CompareStore() }
