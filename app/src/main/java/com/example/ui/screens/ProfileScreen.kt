package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UserProfile
import com.example.data.VideoBookmark
import com.example.data.VideoPost
import com.example.data.thumbnailResForKey
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.CyanWave
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    fallbackName: String,
    fallbackHandle: String,
    fallbackAvatarUrl: String?,
    myVideos: List<VideoPost>,
    likedVideos: List<VideoBookmark>,
    savedVideos: List<VideoBookmark>,
    followingCount: Int,
    isSavingProfile: Boolean,
    onOpenVideoId: (String) -> Unit,
    onDeleteMyVideo: (String) -> Unit,
    onSaveProfile: (name: String, handle: String, bio: String, onDone: () -> Unit) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayName = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName
    val handle = profile?.handle?.ifBlank { fallbackHandle } ?: fallbackHandle
    val bio = profile?.bio?.ifBlank { "Sharing short moments on ClipPulse." } ?: "Sharing short moments on ClipPulse."
    val avatarUrl = profile?.avatarUrl ?: fallbackAvatarUrl

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "@$handle",
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = stringResource(R.string.cd_sign_out),
                    tint = MutedSlate
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(CoralPulse, CyanWave)))
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = displayName.take(1).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = bio,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatColumn(count = followingCount.toString(), label = stringResource(R.string.profile_stat_following))
                StatColumn(count = likedVideos.size.toString(), label = stringResource(R.string.profile_stat_liked))
                StatColumn(count = savedVideos.size.toString(), label = stringResource(R.string.profile_stat_saved))
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = { showEditDialog = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.testTag("edit_profile_button")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = SoftWhite)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.profile_edit), color = SoftWhite)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianVoid,
            contentColor = PureWhite,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = CyanWave
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { Icon(Icons.Rounded.GridView, contentDescription = stringResource(R.string.profile_tab_clips)) },
                modifier = Modifier.testTag("profile_tab_clips")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { Icon(Icons.Rounded.Favorite, contentDescription = stringResource(R.string.profile_tab_liked), tint = if (selectedTab == 1) CoralPulse else MutedSlate) },
                modifier = Modifier.testTag("profile_tab_liked")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                icon = { Icon(Icons.Rounded.Bookmark, contentDescription = stringResource(R.string.profile_tab_saved), tint = if (selectedTab == 2) AmberGold else MutedSlate) },
                modifier = Modifier.testTag("profile_tab_saved")
            )
        }

        when (selectedTab) {
            0 -> if (myVideos.isEmpty()) {
                ProfileEmptyGrid(stringResource(R.string.profile_empty_clips))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(myVideos, key = { it.id }) { post ->
                        ProfileThumbCell(
                            thumbnailKey = post.thumbnailKey,
                            caption = post.caption,
                            showDelete = true,
                            onClick = { onOpenVideoId(post.id) },
                            onDelete = { onDeleteMyVideo(post.id) }
                        )
                    }
                }
            }
            1 -> if (likedVideos.isEmpty()) {
                ProfileEmptyGrid(stringResource(R.string.profile_empty_liked))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(likedVideos, key = { it.videoId }) { bm ->
                        ProfileThumbCell(
                            thumbnailKey = bm.thumbnailKey,
                            caption = bm.caption,
                            showDelete = false,
                            onClick = { onOpenVideoId(bm.videoId) },
                            onDelete = {}
                        )
                    }
                }
            }
            else -> if (savedVideos.isEmpty()) {
                ProfileEmptyGrid(stringResource(R.string.profile_empty_saved))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(savedVideos, key = { it.videoId }) { bm ->
                        ProfileThumbCell(
                            thumbnailKey = bm.thumbnailKey,
                            caption = bm.caption,
                            showDelete = false,
                            onClick = { onOpenVideoId(bm.videoId) },
                            onDelete = {}
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = displayName,
            initialHandle = handle,
            initialBio = bio,
            isSaving = isSavingProfile,
            onDismiss = { showEditDialog = false },
            onSave = { n, h, b ->
                onSaveProfile(n, h, b) { showEditDialog = false }
            }
        )
    }
}

@Composable
private fun StatColumn(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PureWhite
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlate
        )
    }
}

@Composable
private fun ProfileEmptyGrid(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate
        )
    }
}

@Composable
private fun ProfileThumbCell(
    thumbnailKey: String,
    caption: String,
    showDelete: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val posterRes = thumbnailResForKey(thumbnailKey)
    val preview = if (LocalInspectionMode.current) painterResource(posterRes) else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 14f)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = posterRes,
            contentDescription = caption,
            placeholder = preview,
            error = preview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.5f to Color.Transparent,
                        1f to ObsidianVoid.copy(alpha = 0.85f)
                    )
                )
        )
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = PureWhite,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .size(18.dp)
        )
        if (showDelete) {
            Surface(
                shape = CircleShape,
                color = GlassSurface,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_video),
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialHandle: String,
    initialBio: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var handle by remember { mutableStateOf(initialHandle) }
    var bio by remember { mutableStateOf(initialBio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = PureWhite,
        textContentColor = SoftWhite,
        title = { Text(stringResource(R.string.profile_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text(stringResource(R.string.profile_name_label)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianCard,
                        unfocusedContainerColor = ObsidianCard,
                        focusedBorderColor = CyanWave,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.testTag("edit_name_input")
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.take(40) },
                    label = { Text(stringResource(R.string.profile_handle_label)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianCard,
                        unfocusedContainerColor = ObsidianCard,
                        focusedBorderColor = CyanWave,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.testTag("edit_handle_input")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(200) },
                    label = { Text(stringResource(R.string.profile_bio_label)) },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianCard,
                        unfocusedContainerColor = ObsidianCard,
                        focusedBorderColor = CyanWave,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.testTag("edit_bio_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, handle, bio) },
                enabled = !isSaving && name.isNotBlank() && handle.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = CoralPulse),
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MutedSlate)
            }
        }
    )
}
