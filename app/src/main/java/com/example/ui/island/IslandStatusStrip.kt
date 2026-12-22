package com.example.ui.island

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.launcher.BatteryTelemetry
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.SolarAmber
import java.util.Date
import kotlinx.coroutines.delay

/** Barra essenziale ai lati della Island, allineata al foro. Un risveglio al minuto. */
@Composable
fun IslandStatusStrip(
    geometry: IslandGeometry,
    battery: BatteryTelemetry,
    networkLabel: String,
    notificationCount: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(60_000L - now % 60_000L + 20L)
            }
        }
    }
    // Con un notch largo resta poco posto ai lati: si tengono solo ora e batteria.
    val tight = geometry.screenWidth - geometry.compactWidth < 200.dp
    val style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .offset(y = geometry.stripY - 12.dp)
            .height(24.dp)
            .padding(start = geometry.stripStart, end = geometry.stripEnd),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(remember(now) { DateFormat.getTimeFormat(context).format(Date(now)) }, style = style)
            if (notificationCount > 0 && !tight) {
                Icon(
                    Icons.Rounded.Notifications, "$notificationCount notifiche",
                    tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(14.dp),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!tight) Icon(
                when (networkLabel) {
                    "Wi-Fi" -> Icons.Rounded.Wifi
                    "Offline", "" -> Icons.Rounded.CloudOff
                    else -> Icons.Rounded.SignalCellularAlt
                },
                networkLabel, tint = Color.White, modifier = Modifier.size(16.dp),
            )
            Text(
                battery.label,
                style = style.copy(
                    color = when {
                        battery.isCharging -> EmeraldMint
                        battery.isLow -> SolarAmber
                        else -> Color.White
                    },
                ),
            )
            if (battery.isCharging) {
                Icon(Icons.Rounded.Bolt, "In carica", tint = EmeraldMint, modifier = Modifier.size(14.dp))
            }
        }
    }
}
