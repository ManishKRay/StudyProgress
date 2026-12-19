package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GroceryChecklistItem
import com.example.data.model.SavedPlace
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular

@Composable
fun GroceryMarketFilterBar(
    items: List<GroceryChecklistItem>,
    selectedPlace: String?,
    onSelectPlace: (String?) -> Unit,
    onTagMasalaSarai: () -> Unit,
    savedPlaces: List<SavedPlace>,
    onAttachPlaceAlert: ((SavedPlace) -> Unit)? = null,
    onOpenSavedPlaces: (() -> Unit)? = null
) {
    val grouped = remember(items) { GroceryCatalogHelper.groupItemsByPlace(items) }
    val untaggedMasalaCount = remember(items) {
        items.count { item ->
            item.preferredPlace.isBlank() &&
                (item.category == GroceryCatalogHelper.CAT_MASALA ||
                    GroceryCatalogHelper.findCatalogMatch(item.name)?.category == GroceryCatalogHelper.CAT_MASALA)
        }
    }
    val matchedSavedPlace = remember(selectedPlace, savedPlaces) {
        if (selectedPlace.isNullOrBlank() || selectedPlace.equals(GroceryCatalogHelper.ANY_STORE_LABEL, ignoreCase = true)) {
            null
        } else {
            savedPlaces.firstOrNull { it.name.equals(selectedPlace, ignoreCase = true) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (untaggedMasalaCount > 0) {
                FilterChip(
                    selected = false,
                    onClick = onTagMasalaSarai,
                    leadingIcon = {
                        Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    label = { Text("Masala → Sarai ($untaggedMasalaCount)", maxLines = 1) },
                    modifier = Modifier.testTag("grocery_tag_masala_sarai_btn")
                )
            }
            FilterChip(
                selected = selectedPlace == null,
                onClick = { onSelectPlace(null) },
                label = { Text("All Markets (${items.size})", maxLines = 1) },
                modifier = Modifier.testTag("grocery_market_filter_all")
            )
            grouped.forEach { (placeLabel, list) ->
                val isSelected = selectedPlace?.equals(placeLabel, ignoreCase = true) == true
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectPlace(if (isSelected) null else placeLabel) },
                    leadingIcon = if (placeLabel != GroceryCatalogHelper.ANY_STORE_LABEL) {
                        { Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null,
                    label = { Text("$placeLabel (${list.size})", maxLines = 1) },
                    modifier = Modifier.testTag("grocery_market_filter_${placeLabel.lowercase().replace(" ", "_")}")
                )
            }
        }

        if (selectedPlace != null && selectedPlace != GroceryCatalogHelper.ANY_STORE_LABEL) {
            if (matchedSavedPlace != null && onAttachPlaceAlert != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Alert near ${matchedSavedPlace.name} (${TodoTaskHelper.formatRadius(matchedSavedPlace.defaultRadiusMeters)})",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { onAttachPlaceAlert(matchedSavedPlace) },
                            modifier = Modifier.testTag("grocery_attach_place_alert_btn")
                        ) {
                            Text("Link Alert", maxLines = 1)
                        }
                    }
                }
            } else if (onOpenSavedPlaces != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Save GPS pin for $selectedPlace to get arrival alerts.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onOpenSavedPlaces,
                            modifier = Modifier.testTag("grocery_open_saved_places_btn")
                        ) {
                            Text("Save GPS", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GroceryItemRow(
    item: GroceryChecklistItem,
    onToggleCheck: () -> Unit,
    onStepMinus: () -> Unit,
    onStepPlus: () -> Unit,
    onCycleUnit: () -> Unit,
    onPickPlace: () -> Unit,
    onDelete: () -> Unit,
    cheapestPriceNote: String = ""
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (item.isChecked) 0.2f else 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleCheck,
                    modifier = Modifier.testTag("grocery_item_check_${item.id}")
                ) {
                    Icon(
                        imageVector = if (item.isChecked) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = if (item.isChecked) "Uncheck item" else "Mark item done",
                        tint = if (item.isChecked) StatusMastered else MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (cheapestPriceNote.isNotBlank()) "${item.category} · $cheapestPriceNote" else item.category,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = if (cheapestPriceNote.isNotBlank()) StatusMastered else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove item", tint = StatusWeak)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp)
            ) {
                val hasPlace = item.preferredPlace.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (hasPlace) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (hasPlace) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onPickPlace() }
                        .testTag("grocery_item_place_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Default.Place,
                            contentDescription = "Choose cheapest market",
                            modifier = Modifier.size(13.dp),
                            tint = if (hasPlace) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (hasPlace) item.preferredPlace else "Where?",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (hasPlace) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (hasPlace) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onStepMinus,
                        modifier = Modifier.testTag("grocery_item_minus_${item.id}")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                    }
                    Text(
                        text = item.qtyLabel.ifBlank { "Set qty" },
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        fontWeight = if (item.hasQuantity) FontWeight.Bold else FontWeight.Normal,
                        color = if (item.hasQuantity) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    IconButton(
                        onClick = onStepPlus,
                        modifier = Modifier.testTag("grocery_item_plus_${item.id}")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add more quantity", tint = MaterialTheme.colorScheme.primary)
                    }
                    TextButton(
                        onClick = onCycleUnit,
                        modifier = Modifier.testTag("grocery_item_unit_${item.id}")
                    ) {
                        Text(item.unit.ifBlank { "unit" }, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroceryPlacePickerDialog(
    item: GroceryChecklistItem,
    savedPlaces: List<SavedPlace>,
    allItems: List<GroceryChecklistItem>,
    onSelectPlace: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val isMasala = item.category == GroceryCatalogHelper.CAT_MASALA ||
        GroceryCatalogHelper.findCatalogMatch(item.name)?.category == GroceryCatalogHelper.CAT_MASALA
    val suggestions = remember(savedPlaces, allItems, item.category) {
        GroceryCatalogHelper.placeSuggestions(
            savedPlaceNames = savedPlaces.map { it.name },
            items = allItems,
            category = item.category
        )
    }
    val savedNamesLower = remember(savedPlaces) { savedPlaces.map { it.name.lowercase() }.toSet() }
    var customPlace by remember(item.id) { mutableStateOf(item.preferredPlace) }

    ReviseUnifiedDialog(
        title = "Best Market for Item",
        subtitle = "${item.name}${if (isMasala) " · Sarai is suggested for masala" else ""}",
        confirmLabel = "Save",
        onDismiss = onDismiss,
        onConfirm = {
            onSelectPlace(customPlace.trim(), false)
            onDismiss()
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Tap where this item is cheaper. The app remembers your last choice automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestions.forEach { place ->
                    val hasGps = place.lowercase() in savedNamesLower
                    FilterChip(
                        selected = customPlace.equals(place, ignoreCase = true),
                        onClick = { customPlace = place },
                        leadingIcon = if (hasGps) {
                            { Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else {
                            { Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        },
                        label = {
                            Text(
                                if (isMasala && place.equals(GroceryCatalogHelper.DEFAULT_MASALA_PLACE, ignoreCase = true)) {
                                    "$place (cheap)"
                                } else place,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("grocery_place_choice_${place.lowercase().replace(" ", "_")}")
                    )
                }
                FilterChip(
                    selected = customPlace.isBlank(),
                    onClick = { customPlace = "" },
                    label = { Text("Any Store", maxLines = 1) },
                    modifier = Modifier.testTag("grocery_place_choice_any")
                )
            }
            OutlinedTextField(
                value = customPlace,
                onValueChange = { customPlace = it.take(32) },
                label = { Text("Custom shop / market name") },
                placeholder = { Text("e.g., Sarai, Sabzi Mandi, Local Kirana") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("grocery_place_custom_input")
            )
            if (customPlace.isNotBlank()) {
                TextButton(
                    onClick = {
                        onSelectPlace(customPlace.trim(), true)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("grocery_place_apply_category_btn")
                ) {
                    Text("Apply \"${customPlace.trim()}\" to all ${item.category} items")
                }
            }
        }
    }
}
