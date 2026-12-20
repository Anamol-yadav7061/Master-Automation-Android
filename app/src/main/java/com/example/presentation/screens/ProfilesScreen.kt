package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.ProfileType
import com.example.core.util.Formatters
import com.example.domain.model.AutomationProfile
import com.example.presentation.components.ConfirmActionDialog
import com.example.presentation.components.EmptyStateBlock

@Composable
fun ProfilesScreen(
    profiles: List<AutomationProfile>,
    onCreateProfile: (name: String, description: String, type: ProfileType) -> Unit,
    onEditProfile: (AutomationProfile, newName: String, newDesc: String) -> Unit,
    onToggleFavorite: (AutomationProfile) -> Unit,
    onDuplicate: (AutomationProfile) -> Unit,
    onDelete: (AutomationProfile) -> Unit,
    onLoadProfile: (AutomationProfile) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf<ProfileType?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<AutomationProfile?>(null) }
    var deletingProfile by remember { mutableStateOf<AutomationProfile?>(null) }

    val filtered = remember(profiles, searchQuery, favoritesOnly, typeFilter) {
        profiles.filter { p ->
            val matchesQuery = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.description.contains(searchQuery, ignoreCase = true)
            val matchesFav = !favoritesOnly || p.isFavorite
            val matchesType = typeFilter == null || p.type == typeFilter
            matchesQuery && matchesFav && matchesType
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("profiles_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Profiles", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${profiles.size} stored offline in Room",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("create_profile_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New")
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search profiles…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profiles_search_input")
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text("Favorites") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = typeFilter == ProfileType.CLICK,
                    onClick = {
                        typeFilter = if (typeFilter == ProfileType.CLICK) null else ProfileType.CLICK
                    },
                    label = { Text("Click") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = typeFilter == ProfileType.SWIPE,
                    onClick = {
                        typeFilter = if (typeFilter == ProfileType.SWIPE) null else ProfileType.SWIPE
                    },
                    label = { Text("Swipe") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.Bookmarks,
                    title = if (profiles.isEmpty()) "No profiles yet" else "No matching profiles",
                    message = if (profiles.isEmpty())
                        "Create reusable click and swipe configurations stored securely on this device."
                    else "Try adjusting your search or filter.",
                    actionLabel = if (profiles.isEmpty()) "Create Profile" else null,
                    onAction = if (profiles.isEmpty()) ({ showCreateDialog = true }) else null
                )
            }
        } else {
            items(filtered, key = { it.id }) { profile ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (profile.type == ProfileType.CLICK) Icons.Filled.AdsClick else Icons.Filled.Swipe,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(profile.type.label)
                                        append(" • ")
                                        append(
                                            if (profile.type == ProfileType.CLICK) profile.clickMode.label
                                            else profile.swipeDirection.label
                                        )
                                        append(" • ")
                                        append(if (profile.infiniteLoop) "Infinite" else "${profile.repetitionCount} reps")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(profile) }) {
                                Icon(
                                    imageVector = if (profile.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Toggle favorite",
                                    tint = if (profile.isFavorite) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (profile.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = profile.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Updated ${Formatters.formatShortDate(profile.updatedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onLoadProfile(profile) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Load")
                            }
                            Row {
                                IconButton(onClick = { editingProfile = profile }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Rename or edit", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDuplicate(profile) }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { deletingProfile = profile }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showCreateDialog) {
        CreateProfileDialog(
            onCreate = { name, desc, type ->
                onCreateProfile(name, desc, type)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingProfile?.let { profile ->
        SaveProfileDialog(
            title = "Edit Profile",
            initialName = profile.name,
            initialDescription = profile.description,
            onSave = { newName, newDesc ->
                onEditProfile(profile, newName, newDesc)
                editingProfile = null
            },
            onDismiss = { editingProfile = null }
        )
    }

    deletingProfile?.let { profile ->
        ConfirmActionDialog(
            title = "Delete Profile?",
            message = "Remove \"${profile.name}\" permanently from local storage?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDelete(profile)
                deletingProfile = null
            },
            onDismiss = { deletingProfile = null }
        )
    }
}

@Composable
private fun CreateProfileDialog(
    onCreate: (name: String, description: String, type: ProfileType) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ProfileType.CLICK) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text("Create Automation Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProfileType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.testTag("new_profile_name_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim(), desc.trim(), type) },
                enabled = name.isNotBlank()
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
