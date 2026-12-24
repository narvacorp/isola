package com.example.ui.island

import com.example.R
import com.example.localizedContext

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.launcher.IslandTune
import kotlin.math.roundToInt

/** Regolazione dal vivo: la pillola vera si muove in alto mentre si trascina. Si salva solo con «Va bene così». */
@Composable
fun IslandTuner(
    saved: IslandTune,
    geometry: IslandGeometry,
    onPreview: (IslandTune) -> Unit,
    onSave: (IslandTune) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textContext = localizedContext()
    var tune by remember { mutableStateOf(saved) }
    fun change(next: IslandTune) { tune = next; onPreview(next) }
    BackHandler(onBack = onCancel)
    Box(
        modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable(remember { MutableInteractionSource() }, null) {},
        Alignment.BottomCenter,
    ) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp),
            Arrangement.spacedBy(4.dp),
        ) {
            Text(textContext.getString(R.string.island_position), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(textContext.getString(R.string.watch_the_pill_at_the_top_as), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val reach = ((geometry.screenWidth.value - 124f) / 2 - 8f).coerceAtLeast(1f)
            Control(textContext.getString(R.string.left_and_right), tune.dx.toFloat().coerceIn(-reach, reach), -reach..reach) { change(tune.copy(dx = it)) }
            Control(textContext.getString(R.string.up_and_down), tune.dy.toFloat(), IslandTune.MIN_DY.toFloat()..IslandTune.MAX_DY.toFloat()) { change(tune.copy(dy = it)) }
            Control(textContext.getString(R.string.height), geometry.height.value, IslandTune.MIN_HEIGHT.toFloat()..IslandTune.MAX_HEIGHT.toFloat()) { change(tune.copy(height = it)) }
            Control(textContext.getString(R.string.width), tune.width.toFloat(), 0f..IslandTune.MAX_WIDTH.toFloat()) { change(tune.copy(width = it)) }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(10.dp)) {
                OutlinedButton({ change(IslandTune()) }, Modifier.weight(1f).heightIn(min = 52.dp)) { Text(textContext.getString(R.string.automatic)) }
                Button({ onSave(tune) }, Modifier.weight(1f).heightIn(min = 52.dp)) { Text(textContext.getString(R.string.looks_good)) }
            }
        }
    }
}

@Composable
private fun Control(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Int) -> Unit) = Column {
    Text(label, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    Slider(value, { onChange(it.roundToInt()) }, Modifier.semantics { contentDescription = label }, valueRange = range)
}
