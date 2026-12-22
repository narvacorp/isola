package com.example

import com.example.launcher.SystemWidget
import com.example.launcher.decodeSystemWidgets
import com.example.launcher.encodeSystemWidgets
import com.example.launcher.moveSystemWidget
import org.junit.Assert.assertEquals
import org.junit.Test

class SystemWidgetPagesTest {
    private val list = listOf(SystemWidget(1, 100), SystemWidget(2, 200, "MEDIA"), SystemWidget(3, 300))

    @Test fun formatoVecchioENuovo() {
        assertEquals(list, decodeSystemWidgets(encodeSystemWidgets(list)))
        assertEquals(listOf(SystemWidget(7, 380), SystemWidget(8, 180)), decodeSystemWidgets("7:380|8|rotto|7:90"))
        assertEquals(emptyList<SystemWidget>(), decodeSystemWidgets(null))
    }

    @Test fun riordinoSoloNellaPagina() {
        assertEquals(listOf(3, 2, 1), moveSystemWidget(list, 1, 1).map { it.id })
        assertEquals(list, moveSystemWidget(list, 2, 1))
        assertEquals(list, moveSystemWidget(list, 1, -1))
        assertEquals(list, moveSystemWidget(list, 9, 1))
    }
}
