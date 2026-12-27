package com.tomasz.brickscanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.tomasz.brickscanner.ui.theme.Accent
import compose.icons.TablerIcons
import compose.icons.tablericons.Check
import compose.icons.tablericons.ChevronRight
import compose.icons.tablericons.Link
import compose.icons.tablericons.Menu2
import compose.icons.tablericons.Plus
import compose.icons.tablericons.X
import kotlin.math.roundToInt

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 28.dp, bottom = 8.dp)
    )
}

// Every settings row is its own rounded tile, no shared card and no
// dividers between rows — DESIGN.md ch. 4/5.
@Composable
fun SettingsToggleTile(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(role = Role.Checkbox) { onCheckedChange(!checked) },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppCheckbox(checked = checked)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (description != null) {
                    Text(
                        description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// A custom app-specific appearance living under the theme chips — DESIGN.md
// ch. 6 "Własne wyglądy": icon, name, one line of description, a checkmark
// when enabled. Tapping it again (selected == true) is expected to return
// the caller to "system" — the caller decides that, this just reports taps.
@Composable
fun SettingsAppearanceTile(icon: ImageVector, title: String, description: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(TablerIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// "Więcej możliwości albo długie nazwy": name, current value below, chevron
// — opens a sheet. DESIGN.md ch. 6.
@Composable
fun SettingsNavTile(title: String, value: String? = null, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (value != null) {
                    Text(
                        value,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                TablerIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// A tile that opens its own page (or a share sheet) instead of a settings
// sheet — DESIGN.md's "Źródła i linki" (icon = `link`) and "Udostępnij
// aplikację" (icon = `share`): name, below it what it's for, the icon on
// the right instead of SettingsNavTile's chevron.
@Composable
fun SettingsLinkTile(title: String, description: String, icon: ImageVector = TablerIcons.Link, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// Icon-only or short-text chip row, single-select — DESIGN.md ch. 5/6
// ("2–4 krótkie możliwości → rząd chipów"). A FlowRow, not a Row: if a
// label is ever too long for one line anyway, whole chips wrap to the
// next line instead of a chip's own text wrapping and throwing the row
// out of alignment (see ch. 5's chip rule).
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> SettingsChipRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (@Composable (T) -> Unit)? = null,
    icon: ((T) -> ImageVector)? = null,
    contentDescriptionFor: ((T) -> String)? = null
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            var chipModifier: Modifier = Modifier.defaultMinSize(minHeight = 38.dp)
            if (contentDescriptionFor != null) {
                val description = contentDescriptionFor(option)
                chipModifier = chipModifier.semantics(mergeDescendants = true) { this.contentDescription = description }
            }
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(option) },
                label = { label?.invoke(option) ?: Text("") },
                leadingIcon = icon?.let { getIcon ->
                    { Icon(getIcon(option), contentDescription = null, modifier = Modifier.size(20.dp)) }
                },
                modifier = chipModifier
            )
        }
    }
}

@Composable
fun SettingsActionChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            labelColor = MaterialTheme.colorScheme.primary,
            leadingIconContentColor = MaterialTheme.colorScheme.primary
        ),
        border = null,
        modifier = Modifier.defaultMinSize(minHeight = 38.dp).padding(vertical = 4.dp)
    )
}

// 18 circles, 6 per row, filled with that accent's tone for the current
// theme — DESIGN.md ch. 6 "Wybór akcentu".
@Composable
fun AccentPicker(selected: String, dark: Boolean, onSelect: (String) -> Unit, nameFor: (Accent) -> String) {
    // Only 18 fixed swatches — a plain chunked grid, not LazyVerticalGrid,
    // since this sits inside the settings screen's own verticalScroll and a
    // lazy layout there measures with an infinite height and crashes.
    Column(modifier = Modifier.fillMaxWidth()) {
        Accent.entries.chunked(6).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { accent ->
                    val isSelected = accent.key == selected
                    val tone = accent.tone(dark)
                    val name = nameFor(accent)
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(role = Role.RadioButton) { onSelect(accent.key) }
                            .semantics { contentDescription = name },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .then(if (isSelected) Modifier.border(2.dp, tone.accent, CircleShape) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).background(tone.accent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(TablerIcons.Check, contentDescription = null, tint = tone.onAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            content()
        }
    }
}

// "Potwierdzenie: arkusz od dołu z pytaniem i jednym przyciskiem głównym" —
// DESIGN.md ch. 5, replaces AlertDialog confirmations.
@Composable
fun SettingsConfirmSheet(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit
) {
    SettingsBottomSheet(onDismissRequest = onDismissRequest) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Text(confirmLabel)
        }
        Spacer(Modifier.height(16.dp))
    }
}

// "Lista do włączania lub układania (serwisy, źródła)": drag handle (three
// lines) to reorder, name, a cross that hides it; hidden names wait below
// under a "Ukryte" label with a plus that brings them back — DESIGN.md
// ch. 6 (2.2 — replaces the previous checkbox + up/down-arrow rows).
@Composable
fun SettingsReorderableList(
    visible: List<String>,
    hidden: List<String>,
    onReorder: (List<String>) -> Unit,
    onHide: (String) -> Unit,
    onShow: (String) -> Unit,
    hiddenLabel: String,
    dragDescription: String,
    hideDescription: String,
    showDescription: String
) {
    // Mirrors `visible` locally so a drag can shuffle rows every frame
    // without waiting on the ViewModel/DataStore round-trip; re-synced
    // whenever the real list changes for any other reason (hide/show).
    var order by remember(visible) { mutableStateOf(visible) }
    var draggingName by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowHeightPx by remember { mutableFloatStateOf(1f) }

    Column(modifier = Modifier.fillMaxWidth()) {
        order.forEach { name ->
            val isDragging = name == draggingName
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer { translationY = if (isDragging) dragOffset else 0f }
                    .alpha(if (isDragging) 0.85f else 1f)
                    .onSizeChanged { rowHeightPx = it.height.toFloat() }
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    TablerIcons.Menu2,
                    contentDescription = dragDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                        .padding(8.dp)
                        .pointerInput(name) {
                            detectDragGestures(
                                onDragStart = { draggingName = name; dragOffset = 0f },
                                onDragEnd = { draggingName = null; dragOffset = 0f; onReorder(order) },
                                onDragCancel = { draggingName = null; dragOffset = 0f },
                                onDrag = { change, delta ->
                                    change.consume()
                                    dragOffset += delta.y
                                    val from = order.indexOf(name)
                                    val step = (dragOffset / rowHeightPx).roundToInt()
                                    val to = (from + step).coerceIn(0, order.lastIndex)
                                    if (to != from) {
                                        order = order.toMutableList().also { it.removeAt(from); it.add(to, name) }
                                        dragOffset -= (to - from) * rowHeightPx
                                    }
                                }
                            )
                        }
                )
                Spacer(Modifier.width(4.dp))
                Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                SettingsRoundIconButton(icon = TablerIcons.X, contentDescription = hideDescription, enabled = true, onClick = { onHide(name) })
            }
        }
        if (hidden.isNotEmpty()) {
            Text(
                hiddenLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
            )
            hidden.forEach { name ->
                Row(
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(start = 44.dp)
                    )
                    SettingsRoundIconButton(icon = TablerIcons.Plus, contentDescription = showDescription, enabled = true, onClick = { onShow(name) })
                }
            }
        }
    }
}

@Composable
private fun SettingsRoundIconButton(icon: ImageVector, contentDescription: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
        )
    }
}

// A single pickable row inside a list-picker sheet — the current choice
// sits on the soft/container background, DESIGN.md ch. 6 ("pozycje to
// kafelki, bieżąca na tle delikatnym").
@Composable
fun SettingsPickRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                MaterialTheme.shapes.small
            )
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(TablerIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
