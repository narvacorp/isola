package com.example.ui.screens

import com.example.R
import com.example.localizedContext

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.example.launcher.CitySearchState
import com.example.launcher.live.City
import com.example.ui.theme.IsolaLauncherTheme
import com.example.ui.theme.IsolaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySearchSheet(
    state: CitySearchState,
    onQuery: (String) -> Unit,
    onPick: (City) -> Unit,
    onDismiss: () -> Unit,
) {
    val textContext = localizedContext()
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    var previousState by remember { mutableStateOf<CitySearchState?>(null) }
    IsolaLauncherTheme(darkTheme = true) {
        val glass = IsolaTheme.glass
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(textContext.getString(R.string.choose_your_city), style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        previousState = state
                        query = it
                        onQuery(it)
                    },
                    label = { Text(textContext.getString(R.string.city)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                LaunchedEffect(Unit) { focus.requestFocus() }
                when {
                    query.trim().length < 2 -> Text(textContext.getString(R.string.enter_at_least_two_characters), color = glass.subContent)
                    state.loading || state === previousState -> Text(textContext.getString(R.string.searching), color = glass.subContent)
                    state.message != null -> Text(state.message, color = glass.subContent)
                    else -> LazyColumn(
                        Modifier.fillMaxWidth().heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(state.results) { city ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp))
                                    .clickable { onPick(city) }.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Icon(Icons.Rounded.LocationOn, null, tint = glass.accentCyan)
                                Column(Modifier.weight(1f)) {
                                    Text(city.name, style = MaterialTheme.typography.titleMedium)
                                    if (city.region.isNotBlank()) Text(city.region, style = MaterialTheme.typography.bodySmall, color = glass.subContent)
                                }
                            }
                        }
                    }
                }
                Text(textContext.getString(R.string.open_meteo_receives_only_the_location_you),
                    style = MaterialTheme.typography.bodySmall, color = glass.subContent)
            }
        }
    }
}
