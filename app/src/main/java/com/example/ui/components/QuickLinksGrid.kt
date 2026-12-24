package com.example.ui.components

import com.example.R
import android.content.res.Configuration
import java.util.Locale
import com.example.localizedContext

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.EditLinks
import com.example.launcher.QuickLink
import com.example.launcher.edited
import com.example.launcher.hostOf
import com.example.launcher.moveLink
import com.example.launcher.webAddress
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.DuskCoral
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.IsolaTheme
import com.example.ui.theme.SolarAmber
import java.util.UUID

/** Scorciatoia di partenza, con la sua icona. */
data class ShortcutPreset(
    val id: String,
    @androidx.annotation.StringRes val titleRes: Int,
    @androidx.annotation.StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val accent: Color,
    val packageName: String?,
    val fallbackUrl: String,
)

private val Accents = listOf(AuroraCyan, IrisViolet, EmeraldMint, DuskCoral, SolarAmber)

/** Scorciatoie della pagina: la matita (o un tocco lungo) permette di rinominarle, spostarle, toglierle e aggiungerne. */
@Composable
fun QuickLinksGrid(
    title: String,
    page: String,
    presets: List<ShortcutPreset>,
    saved: List<QuickLink>?,
    onEdit: EditLinks,
    onOpen: (packageName: String?, url: String, label: String) -> Unit,
) {
    val textContext = localizedContext()
    val legacy = remember(textContext) {
        val configuration = Configuration(textContext.resources.configuration).apply { setLocale(Locale.ITALIAN) }
        textContext.createConfigurationContext(configuration)
    }
    val initial = remember(presets, legacy) {
        presets.map { QuickLink(it.id, legacy.getString(it.titleRes), legacy.getString(it.subtitleRes), it.fallbackUrl, it.packageName) }
    }
    val icons = remember(presets) { presets.associateBy { it.id } }
    val defaults = remember(initial) { initial.associateBy { it.id } }
    fun display(link: QuickLink): QuickLink {
        val preset = icons[link.id] ?: return link
        val original = defaults.getValue(link.id)
        return link.copy(
            title = if (link.title == original.title) textContext.getString(preset.titleRes) else link.title,
            subtitle = if (link.subtitle == original.subtitle) textContext.getString(preset.subtitleRes) else link.subtitle,
        )
    }
    val links = saved ?: initial
    var editing by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<QuickLink?>(null) }
    fun change(block: (List<QuickLink>) -> List<QuickLink>) = onEdit(page) { block(it ?: initial) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (editing && saved != null) TextButton({ onEdit(page) { null } }) { Text(textContext.getString(R.string.reset), color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp) }
            IconButton({ editing = !editing }, Modifier.testTag("links_edit_$page")) {
                Icon(if (editing) Icons.Rounded.Check else Icons.Rounded.Edit, if (editing) textContext.getString(R.string.finish_editing) else textContext.getString(R.string.edit, title),
                    Modifier.size(18.dp), if (editing) IsolaTheme.glass.accentCyan else Color.White.copy(alpha = 0.65f))
            }
        }
        val cells: List<QuickLink?> = if (editing || links.isEmpty()) links + null else links
        for (pair in cells.chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            for (link in pair) {
                val preset = link?.let { icons[it.id] }
                val shown = link?.let(::display)
                val accent = preset?.accent ?: link?.let { Accents[Math.floorMod(it.id.hashCode(), Accents.size)] } ?: Color.White
                LinkTile(
                    title = shown?.title ?: textContext.getString(R.string.add), subtitle = shown?.subtitle ?: textContext.getString(R.string.site_or_service),
                    icon = if (link == null) Icons.Rounded.Add else preset?.icon, accent = accent,
                    onRemove = if (editing && link != null) ({ change { list -> list.filterNot { it.id == link.id } } }) else null,
                    onLongClick = { if (link != null) open = link },
                    onClick = {
                        when {
                            link == null -> open = QuickLink("u_" + UUID.randomUUID().toString().take(8), "", "", "")
                            editing -> open = link
                            else -> onOpen(link.packageName, link.url, display(link).title)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    open?.let { link ->
        val index = links.indexOfFirst { it.id == link.id }
        LinkEditor(
            display(link), isNew = index < 0, canMoveBack = index > 0, canMoveOn = index in 0 until links.lastIndex,
            onMove = { by -> change { moveLink(it, link.id, by) } },
            onDelete = { change { list -> list.filterNot { it.id == link.id } }; open = null },
            onSave = { name, url ->
                val persistedName = if (name == display(link).title) link.title else name
                val result = link.edited(persistedName, url)
                change { list -> if (list.any { it.id == link.id }) list.map { if (it.id == link.id) result else it } else list + result }
                open = null
            },
            onDismiss = { open = null },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LinkTile(
    title: String, subtitle: String, icon: ImageVector?, accent: Color,
    onRemove: (() -> Unit)?, onLongClick: () -> Unit, onClick: () -> Unit, modifier: Modifier,
) {
    val textContext = localizedContext()
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier.clip(shape).background(IsolaTheme.glass.fillStrong).border(0.5.dp, Color.White.copy(alpha = 0.1f), shape)
            .combinedClickable(onLongClickLabel = textContext.getString(R.string.edit_2), onLongClick = onLongClick, onClick = onClick)
            .heightIn(min = 66.dp).padding(start = 14.dp, end = if (onRemove == null) 14.dp else 0.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)), Alignment.Center) {
            if (icon != null) Icon(icon, null, Modifier.size(20.dp), accent)
            else Text(title.take(1).uppercase(), color = accent, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (onRemove == null && subtitle.isNotBlank()) {
                Text(subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onRemove != null) IconButton(onRemove) { Icon(Icons.Rounded.Close, textContext.getString(R.string.remove, title), Modifier.size(18.dp), Color(0xFFFF7A85)) }
    }
}

@Composable
private fun LinkEditor(
    link: QuickLink, isNew: Boolean, canMoveBack: Boolean, canMoveOn: Boolean,
    onMove: (Int) -> Unit, onDelete: () -> Unit, onSave: (String, String) -> Unit, onDismiss: () -> Unit,
) {
    val textContext = localizedContext()
    var name by remember(link.id) { mutableStateOf(link.title) }
    var address by remember(link.id) { mutableStateOf(link.url) }
    val url = webAddress(address)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) textContext.getString(R.string.new_shortcut) else textContext.getString(R.string.edit_shortcut), fontSize = 19.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it.take(40) }, label = { Text(textContext.getString(R.string.name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    address, { address = it }, label = { Text(textContext.getString(R.string.address)) }, placeholder = { Text(textContext.getString(R.string.example_com)) }, singleLine = true,
                    isError = address.isNotBlank() && url == null, modifier = Modifier.fillMaxWidth(),
                    supportingText = { if (address.isNotBlank() && url == null) Text(textContext.getString(R.string.enter_a_valid_web_address)) },
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
                )
                if (!isNew) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ onMove(-1) }, enabled = canMoveBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, textContext.getString(R.string.move_earlier)) }
                    IconButton({ onMove(1) }, enabled = canMoveOn) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, textContext.getString(R.string.move_later)) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onDelete) { Text(textContext.getString(R.string.delete), color = Color(0xFFFF7A85)) }
                }
            }
        },
        confirmButton = {
            TextButton({ url?.let { onSave(name.trim().ifEmpty { hostOf(it) }, it) } }, enabled = url != null) { Text(textContext.getString(R.string.save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(textContext.getString(R.string.cancel)) } },
    )
}
