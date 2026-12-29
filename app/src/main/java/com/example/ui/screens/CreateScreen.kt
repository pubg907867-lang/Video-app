package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.VideoCategory
import com.example.data.thumbnailResForKey
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.CyanWave
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite

@Composable
fun CreateScreen(
    isPublishing: Boolean,
    onPublish: (
        caption: String,
        hashtags: String,
        soundName: String,
        videoUrl: String,
        thumbnailKey: String,
        category: VideoCategory,
        localOnly: Boolean,
        durationSec: Int,
        onDone: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var caption by remember { mutableStateOf("") }
    var hashtags by remember { mutableStateOf("#fyp #clippulse") }
    var soundName by remember { mutableStateOf("Original Sound") }
    var videoUrl by remember { mutableStateOf("") }
    var pickedLocalUri by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf(VideoCategory.Lifestyle) }
    var selectedCover by remember { mutableStateOf("neon") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Non-persistable URI fallback is still playable in current session.
            }
            pickedLocalUri = uri.toString()
            videoUrl = ""
            validationError = null
        }
    }

    val effectiveUrl = pickedLocalUri ?: videoUrl.trim()
    val isLocalOnly = pickedLocalUri != null
    val coverOptions = listOf("neon" to "Neon", "nature" to "Nature", "cooking" to "Culinary")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.create_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.create_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
            }

            // Source picker card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedButton(
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyanWave),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("pick_video_button")
                    ) {
                        Icon(
                            imageVector = if (isLocalOnly) Icons.Rounded.CheckCircle else Icons.Rounded.VideoCall,
                            contentDescription = null,
                            tint = CyanWave,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(if (isLocalOnly) R.string.create_video_selected else R.string.create_pick_video),
                            color = CyanWave,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isLocalOnly) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.create_local_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.create_or_paste_url),
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = {
                            videoUrl = it
                            if (it.isNotBlank()) pickedLocalUri = null
                            validationError = null
                        },
                        placeholder = { Text("https://.../video.mp4", color = MutedSlate) },
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = MutedSlate) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ObsidianCard,
                            unfocusedContainerColor = ObsidianCard,
                            focusedBorderColor = CyanWave,
                            unfocusedBorderColor = ObsidianOutline,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_video_url_input")
                    )
                }
            }

            // Cover poster selection
            Column {
                Text(
                    text = stringResource(R.string.create_cover_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    coverOptions.forEach { (key, label) ->
                        val res = thumbnailResForKey(key)
                        val preview = if (LocalInspectionMode.current) painterResource(res) else null
                        val selected = selectedCover == key
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) CoralPulse else ObsidianOutline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(3f / 4f)
                                .clickable { selectedCover = key }
                                .testTag("cover_option_$key")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = res,
                                    contentDescription = label,
                                    placeholder = preview,
                                    error = preview,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(ObsidianVoid.copy(alpha = 0.72f))
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) CyanWave else PureWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = {
                    caption = it.take(300)
                    validationError = null
                },
                label = { Text(stringResource(R.string.create_caption_label)) },
                placeholder = { Text(stringResource(R.string.create_caption_placeholder), color = MutedSlate) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianElevated,
                    unfocusedContainerColor = ObsidianElevated,
                    focusedBorderColor = CyanWave,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_caption_input")
            )

            OutlinedTextField(
                value = hashtags,
                onValueChange = { hashtags = it.take(160) },
                label = { Text(stringResource(R.string.create_hashtags_label)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianElevated,
                    unfocusedContainerColor = ObsidianElevated,
                    focusedBorderColor = CyanWave,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedTextColor = CyanWave,
                    unfocusedTextColor = CyanWave
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_hashtags_input")
            )

            OutlinedTextField(
                value = soundName,
                onValueChange = { soundName = it.take(100) },
                label = { Text(stringResource(R.string.create_sound_label)) },
                leadingIcon = { Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = CoralPulse) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianElevated,
                    unfocusedContainerColor = ObsidianElevated,
                    focusedBorderColor = CyanWave,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_sound_input")
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoralPulse,
                            selectedLabelColor = PureWhite,
                            containerColor = ObsidianElevated,
                            labelColor = SoftWhite
                        ),
                        modifier = Modifier.testTag("create_cat_${category.name.lowercase()}")
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val trimmedUrl = effectiveUrl
                    val trimmedCaption = caption.trim()
                    when {
                        trimmedUrl.isEmpty() -> {
                            validationError = "Please pick a video from your device or paste an HTTPS MP4 link."
                        }
                        !isLocalOnly && !trimmedUrl.startsWith("https://") && !trimmedUrl.startsWith("http://") -> {
                            validationError = "Video URL must start with https:// or http://"
                        }
                        trimmedCaption.isEmpty() -> {
                            validationError = "Add a short caption before posting."
                        }
                        else -> {
                            validationError = null
                            onPublish(
                                trimmedCaption,
                                hashtags,
                                soundName.ifBlank { "Original Sound" },
                                trimmedUrl,
                                selectedCover,
                                selectedCategory,
                                isLocalOnly,
                                15
                            ) {
                                caption = ""
                                videoUrl = ""
                                pickedLocalUri = null
                            }
                        }
                    }
                },
                enabled = !isPublishing,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralPulse,
                    contentColor = PureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_video_button")
            ) {
                if (isPublishing) {
                    CircularProgressIndicator(
                        color = PureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(stringResource(R.string.create_publishing))
                } else {
                    Text(
                        text = stringResource(R.string.create_publish_button),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
