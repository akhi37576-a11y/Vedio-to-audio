package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AudioDownload
import com.example.ui.theme.*
import com.example.utils.DownloadState
import com.example.utils.PlayerState
import java.io.File
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    MainScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val urlInput by viewModel.urlInput.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val downloads by viewModel.downloadsList.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()

    var showHelpDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Bento Style Top App Bar Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Circular icon container with Bento style color
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BentoHeaderPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "AudioPull Logo icon",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column {
                    Text(
                        text = "AudioPull",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = BentoTextPrimary
                    )
                    Text(
                        text = "ভিডিও থেকে অডিও",
                        fontSize = 11.sp,
                        color = BentoTextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Rounded settings/help button matching the bento design
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(BentoContainerLight)
                    .clickable { showHelpDialog = true }
                    .testTag("help_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Help Instructions Info",
                    tint = Color(0xFF21005D),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Nested Scrollable Content Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp) // Generous bottom space for persistent bottom player
            ) {
                // Interactive URL Extraction Panel Card (Bento Style 1)
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = BentoContainerTonal),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, BentoBorder)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "লিঙ্ক পেস্ট করুন",
                                    fontWeight = FontWeight.Bold,
                                    color = BentoHeaderPurple,
                                    fontSize = 14.sp
                                )
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = "Link icon decoration",
                                    tint = BentoHeaderPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Text Input Field Custom Style matching Bento grid input
                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = { viewModel.onUrlInputChanged(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("url_input_field"),
                                placeholder = {
                                    Text(
                                        text = "https://example.com/video.mp4 ...",
                                        color = BentoTextSecondary.copy(alpha = 0.6f),
                                        fontSize = 14.sp
                                    )
                                },
                                singleLine = true,
                                trailingIcon = {
                                    if (urlInput.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onUrlInputChanged("") }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear search text input",
                                                tint = BentoTextSecondary
                                            )
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BentoHeaderPurple,
                                    unfocusedBorderColor = BentoContainerLight,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedTextColor = BentoTextPrimary,
                                    unfocusedTextColor = BentoTextPrimary
                                ),
                                shape = RoundedCornerShape(16.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Paste Clipboard Assist Button (M3 style)
                                OutlinedButton(
                                    onClick = {
                                        clipboardManager.getText()?.text?.let { clipboardText ->
                                            viewModel.onUrlInputChanged(clipboardText)
                                            Toast.makeText(context, "লিংক পেস্ট করা হয়েছে!", Toast.LENGTH_SHORT).show()
                                        } ?: run {
                                            Toast.makeText(context, "ক্লিপবোর্ডে কোনো লেখা পাওয়া যায়নি!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("paste_button"),
                                    shape = RoundedCornerShape(22.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = BentoHeaderPurple
                                    ),
                                    border = BorderStroke(1.dp, BentoHeaderPurple)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentPaste,
                                        contentDescription = "Paste from clipboard system layout",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("পেস্ট", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }

                                // Primary Action Download Extraction Trigger Button
                                Button(
                                    onClick = { viewModel.startExtraction() },
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(44.dp)
                                        .testTag("extract_audio_button"),
                                    shape = RoundedCornerShape(22.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BentoHeaderPurple,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicVideo,
                                        contentDescription = "Find audio",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("অডিও খুঁজুন", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Dual Stats Bento Grid Box Section (Bento Style 2 & 3)
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        // Quality card
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(125.dp),
                            colors = CardDefaults.cardColors(containerColor = BentoContainerMedium),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HighQuality,
                                        contentDescription = "High quality badge",
                                        tint = Color(0xFF21005D),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "QUALITY",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF21005D).copy(alpha = 0.6f),
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = "320kbps",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF21005D)
                                    )
                                    Text(
                                        text = "Ultra HD Clear",
                                        fontSize = 9.sp,
                                        color = Color(0xFF21005D),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Format card
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(125.dp),
                            colors = CardDefaults.cardColors(containerColor = BentoContainerLight),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AudioFile,
                                        contentDescription = "Audio file format",
                                        tint = Color(0xFF21005D),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "FORMAT",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF21005D).copy(alpha = 0.6f),
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = "MP3 / M4A",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF21005D)
                                    )
                                    Text(
                                        text = "Universal Play",
                                        fontSize = 9.sp,
                                        color = Color(0xFF21005D),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Downloader Tracker Progress State Layout Card (Bento Style 4)
                item {
                    Column {
                        AnimatedVisibility(
                            visible = downloadState !is DownloadState.Idle,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            downloadState.let { state ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 18.dp)
                                        .testTag("progress_card"),
                                    colors = CardDefaults.cardColors(
                                        containerColor = when (state) {
                                            is DownloadState.Error -> Color(0xFFFDF0F0)
                                            else -> Color.White
                                        }
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = when (state) {
                                            is DownloadState.Error -> ErrorRed.copy(alpha = 0.5f)
                                            is DownloadState.Success -> SuccessGreen.copy(alpha = 0.5f)
                                            else -> BentoBorder
                                        }
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        // Header Row with Title State
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                // Icon Box
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(BentoContainerTonal),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = when (state) {
                                                            is DownloadState.Success -> Icons.Default.CheckCircle
                                                            is DownloadState.Error -> Icons.Default.Error
                                                            else -> Icons.Default.MusicNote
                                                        },
                                                        contentDescription = "Status illustration icon",
                                                        tint = when (state) {
                                                            is DownloadState.Error -> ErrorRed
                                                            is DownloadState.Success -> SuccessGreen
                                                            else -> BentoHeaderPurple
                                                        },
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }

                                                // State details
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = when (state) {
                                                            is DownloadState.Success -> state.fileName
                                                            is DownloadState.Downloading -> "ডাউনলোড হচ্ছে..."
                                                            is DownloadState.Extracting -> "অডিও নিষ্কাশন হচ্ছে..."
                                                            is DownloadState.Validating -> "লিংক যাচাই হচ্ছে..."
                                                            else -> "অডিও মেটাডাটা"
                                                        },
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = BentoTextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )

                                                    Text(
                                                        text = when (state) {
                                                            is DownloadState.Success -> "সাইজ: ${formatSize(state.fileSize)} • দৈর্ঘ্য: ${formatDuration(state.durationMs)}"
                                                            is DownloadState.Downloading -> "সাইজ: ${formatSize(state.downloadedBytes)} / ${formatSize(state.totalBytes)}"
                                                            is DownloadState.Validating -> "মিডিয়া সোর্স কানেক্ট করা হচ্ছে..."
                                                            is DownloadState.Extracting -> "অডিও ট্র্যাক প্রসেস করা হচ্ছে..."
                                                            else -> ""
                                                        },
                                                        fontSize = 11.sp,
                                                        color = BentoTextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = { viewModel.resetDownloadState() },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Reset progress notification state",
                                                    tint = BentoTextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))

                                        // Progress Indicator
                                        val progressFraction = when (state) {
                                            is DownloadState.Downloading -> if (state.progress >= 0f) state.progress else 0.5f
                                            is DownloadState.Extracting -> 0.75f
                                            is DownloadState.Validating -> 0.25f
                                            is DownloadState.Success -> 1f
                                            else -> 0f
                                        }

                                        if (state is DownloadState.Downloading && state.progress < 0f) {
                                            // Indeterminate linear progress Indicator
                                            LinearProgressIndicator(
                                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                                color = BentoHeaderPurple,
                                                trackColor = Color(0xFFE6E1E5)
                                            )
                                        } else {
                                            LinearProgressIndicator(
                                                progress = { progressFraction },
                                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                                color = when (state) {
                                                    is DownloadState.Error -> ErrorRed
                                                    is DownloadState.Success -> SuccessGreen
                                                    else -> BentoHeaderPurple
                                                },
                                                trackColor = Color(0xFFE6E1E5)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Status text & actions bottom bar
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = when (state) {
                                                    is DownloadState.Validating -> "STATUS: CONNECTING"
                                                    is DownloadState.Downloading -> "STATUS: DOWNLOADING (${(progressFraction * 100).toInt()}%)"
                                                    is DownloadState.Extracting -> "STATUS: EXTRACTING AUDIO"
                                                    is DownloadState.Success -> "STATUS: READY TO PLAY"
                                                    is DownloadState.Error -> "STATUS: ERROR OCCURRED"
                                                    else -> ""
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when (state) {
                                                    is DownloadState.Error -> ErrorRed
                                                    is DownloadState.Success -> SuccessGreen
                                                    else -> BentoHeaderPurple
                                                },
                                                letterSpacing = 0.5.sp
                                            )

                                            if (state is DownloadState.Success) {
                                                Button(
                                                    onClick = {
                                                        viewModel.playAudio(state.filePath, state.fileName)
                                                        viewModel.resetDownloadState()
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                                    modifier = Modifier.height(30.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = BentoContainerLight,
                                                        contentColor = Color(0xFF21005D)
                                                    ),
                                                    shape = RoundedCornerShape(15.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = "Play audio",
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("শুনুন", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            } else if (state is DownloadState.Error) {
                                                Text(
                                                    text = state.error,
                                                    color = ErrorRed,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f).padding(start = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Download Library Header Section Text label
                item {
                    Text(
                        text = "আপনার ডাউনলোড লাইব্রেরি (${downloads.size}):",
                        fontWeight = FontWeight.Bold,
                        color = BentoTextPrimary,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(top = 12.dp, bottom = 12.dp, start = 4.dp)
                    )
                }

                // Empty State Illustration Vector Drawing layout fallback
                if (downloads.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            colors = CardDefaults.cardColors(containerColor = BentoContainerTonal),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, BentoBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp, horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = "Empty Library indicator musical notes illustration decoration",
                                    tint = BentoHeaderPurple.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .padding(bottom = 14.dp)
                                )

                                Text(
                                    text = "কোনো ডাউনলোড করা অডিও নেই!",
                                    fontWeight = FontWeight.Bold,
                                    color = BentoTextPrimary,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )

                                Text(
                                    text = "যেকোনো ডাউনলোডের জন্য উপরে সরাসরি ভিডিও ফাইলের লিংক দিন। অনলাইন যেকোনো সরাসরি .mp4, .mkv বা লাইভ স্ট্রিমিং সোর্স লিংক কপি করে এনে পেস্ট করতে পারেন।",
                                    color = BentoTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                            }
                        }
                    }
                } else {
                    // Feed downloaded items
                    items(items = downloads, key = { it.id }) { item ->
                        AudioLibraryRow(
                            item = item,
                            isPlaying = playerState.isPlaying && playerState.filePath == item.filePath,
                            onPlay = { viewModel.playAudio(item.filePath, item.fileName) },
                            onShare = { shareAudioFile(context, item.filePath, item.fileName) },
                            onDelete = { viewModel.deleteDownload(item.id, item.filePath) }
                        )
                    }
                }
            }
        }

        // persistent dynamic bottom Player Widget layout overlay
        BottomPlayerController(
            state = playerState,
            onPlayPauseToggle = { viewModel.togglePlayPause() },
            onSeekChanged = { viewModel.seekAudio(it) }
        )
    }

    // Help Dialog Alert layout container
    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = {
                Text(
                    text = "অ্যাপ ব্যবহার নির্দেশিকা",
                    fontWeight = FontWeight.Bold,
                    color = BentoTextPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "১. এই অ্যাপটি যেকোনো অনলাইন সরাসরি ভিডিও (যেমন MP4, MKV) লিংক থেকে অন-ডিভাইস প্রযুক্তিতে সরাসরি অডিও নিষ্কাশন করতে পারে।",
                        fontSize = 13.sp,
                        color = BentoTextSecondary,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = "২. যেকোনো ডাউনলোডেবল ভিডিও লিংক কপি করে এনে পেস্ট করুন এবং 'অডিও ডাউনলোড' বাটনে চাপ দিন।",
                        fontSize = 13.sp,
                        color = BentoTextSecondary,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = "৩. নিষ্কাশন সম্পূর্ণ হওয়া ফাইলটি আপনার মোবাইলের লোকাল স্টোরেজে সংরক্ষিত হয়। শেয়ার বাটনে দিয়ে বন্ধুদের সরাসরি হোয়াটসঅ্যাপ বা মেসেঞ্জারে পাঠিয়ে দিতে পারেন!",
                        fontSize = 13.sp,
                        color = BentoTextSecondary,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = "৪. আপনি যেকোনো সময় ইন-অ্যাপ প্লেয়ার দিয়ে সরাসরি অডিও শুনতে ও নিয়ন্ত্রণ করতে পারবেন।",
                        fontSize = 13.sp,
                        color = BentoTextSecondary,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showHelpDialog = false },
                    modifier = Modifier.testTag("dialog_ok_button")
                ) {
                    Text("বুঝেছি", color = BentoHeaderPurple, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = Color.White,
            tonalElevation = 6.dp
        )
    }
}

@Composable
fun AudioLibraryRow(
    item: AudioDownload,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("audio_library_item_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (isPlaying) 1.5.dp else 1.dp,
            color = if (isPlaying) BentoHeaderPurple else BentoBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Play toggle layout button in Bento styling
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isPlaying) BentoHeaderPurple else BentoContainerLight)
                    .clickable { onPlay() }
                    .testTag("row_play_button_${item.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Trigger play option icon",
                    tint = if (isPlaying) Color.White else Color(0xFF21005D),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Body Detail
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onPlay() }
            ) {
                Text(
                    text = item.fileName,
                    fontWeight = FontWeight.Bold,
                    color = BentoTextPrimary,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatSize(item.fileSize),
                        fontSize = 11.sp,
                        color = BentoTextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "•",
                        fontSize = 11.sp,
                        color = BentoTextSecondary.copy(alpha = 0.5f)
                    )
                    Text(
                        text = formatDuration(item.durationMs),
                        fontSize = 11.sp,
                        color = BentoTextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = formatDate(item.timestamp),
                    fontSize = 10.sp,
                    color = BentoTextSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Share Actions layout
            IconButton(
                onClick = onShare,
                modifier = Modifier
                    .size(38.dp)
                    .testTag("row_share_button_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share generated audio file to native intents",
                    tint = BentoTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Delete layouts
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(38.dp)
                    .testTag("row_delete_button_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete item",
                    tint = ErrorRed.copy(alpha = 0.8f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun BottomPlayerController(
    state: PlayerState,
    onPlayPauseToggle: () -> Unit,
    onSeekChanged: (Int) -> Unit
) {
    AnimatedVisibility(
        visible = state.filePath != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            color = BentoContainerTonal,
            border = BorderStroke(1.dp, BentoBorder.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BentoHeaderPurple)
                            .clickable { onPlayPauseToggle() }
                            .testTag("bottom_player_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Toggle play pause",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.fileName ?: "অজানা ট্র্যাক",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = BentoTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatDuration(state.currentPositionMs.toLong()),
                                fontSize = 11.sp,
                                color = BentoHeaderPurple,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "/",
                                fontSize = 11.sp,
                                color = BentoTextSecondary.copy(alpha = 0.5f)
                            )
                            Text(
                                text = formatDuration(state.durationMs.toLong()),
                                fontSize = 11.sp,
                                color = BentoTextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Seek bar scrubber
                Slider(
                    value = state.currentPositionMs.toFloat(),
                    onValueChange = { onSeekChanged(it.toInt()) },
                    valueRange = 0f..state.durationMs.toFloat().coerceAtLeast(1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .testTag("bottom_player_seekbar"),
                    colors = SliderDefaults.colors(
                        thumbColor = BentoHeaderPurple,
                        activeTrackColor = BentoHeaderPurple,
                        inactiveTrackColor = Color(0xFFE6E1E5)
                    )
                )
            }
        }
    }
}

// ----------------------------------------------------
// Formatting utility helper details
// ----------------------------------------------------

private fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    val cappedGroup = digitGroups.coerceIn(0, units.lastIndex)
    val divider = Math.pow(1024.0, cappedGroup.toDouble())
    val value = if (divider > 0) bytes / divider else 0.0
    return DecimalFormat("#,##0.##").format(value) + " " + units[cappedGroup]
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private fun shareAudioFile(context: Context, filePath: String, fileName: String) {
    val file = File(filePath)
    if (!file.exists()) {
        Toast.makeText(context, "ফাইলটি খুঁজে পাওয়া যায়নি!", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "অডিও ট্র্যাক শেয়ার: $fileName")
            putExtra(Intent.EXTRA_TEXT, "এই চমৎকার অডিও ফাইলটি আমি 'অডিফাই' ভিডিও ডাউনলোডার দিয়ে এক্সট্র্যাক্ট করেছি!")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "অডিও শেয়ার করুন"))
    } catch (e: Exception) {
        Toast.makeText(context, "শেয়ার করতে ব্যর্থ হয়েছে: ${e.message}", Toast.LENGTH_LONG).show()
    }
}
