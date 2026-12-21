package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed

/**
 * Tieni premuto e trascina, sopra figli che hanno gia il loro tocco lungo.
 * Ascolta prima dei figli: altrimenti l'icona consuma il gesto e il trascinamento non parte mai.
 * [onHold] dice se in quel punto c'e qualcosa da prendere; [onEnd] arriva al rilascio, anche senza movimento.
 */
suspend fun PointerInputScope.detectHoldAndDrag(
    onTouch: (Boolean) -> Unit,
    onHold: (Offset) -> Boolean,
    onDrag: (Offset) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    onTouch(true)
    var held = false
    var done = false
    try {
        val gaveUp = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val finger = event.changes.firstOrNull { it.id == down.id }
                if (finger == null || !finger.pressed || event.changes.size > 1 ||
                    (finger.position - down.position).getDistance() > viewConfiguration.touchSlop) break
            }
            true
        }
        if (gaveUp == null && onHold(down.position)) {
            held = true
            while (true) {
                val finger = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                val released = finger.changedToUpIgnoreConsumed()
                finger.consume()
                if (released) {
                    done = true
                    onEnd()
                    break
                }
                onDrag(finger.position - down.position)
            }
        }
    } finally {
        if (held && !done) onCancel()
        onTouch(false)
    }
}
