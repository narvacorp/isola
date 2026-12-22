package com.example.launcher

import androidx.compose.runtime.Immutable

/** Regolazioni della Island fatte a mano, in dp. Tutto a zero: posizione automatica. Valgono solo su questo telefono. */
@Immutable
data class IslandTune(val dx: Int = 0, val dy: Int = 0, val height: Int = 0, val width: Int = 0) {
    fun encode() = "$dx,$dy,$height,$width"

    companion object {
        const val MIN_HEIGHT = 28
        const val MAX_HEIGHT = 56
        const val MAX_WIDTH = 80
        const val MIN_DY = -30
        const val MAX_DY = 60

        fun decode(raw: String?): IslandTune {
            val n = raw.orEmpty().split(',').map { it.toIntOrNull() ?: return IslandTune() }
            if (n.size != 4) return IslandTune()
            return IslandTune(n[0].coerceIn(-600, 600), n[1].coerceIn(MIN_DY, MAX_DY),
                if (n[2] == 0) 0 else n[2].coerceIn(MIN_HEIGHT, MAX_HEIGHT), n[3].coerceIn(0, MAX_WIDTH))
        }
    }
}
