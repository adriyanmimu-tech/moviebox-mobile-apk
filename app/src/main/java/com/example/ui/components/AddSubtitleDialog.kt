package com.example.ui.components

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CinedorIcons
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassSoftRim
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnPureWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Obsidian Luxe modal dialog to attach a custom subtitle file (.srt / .vtt / .ass),
 * paste a direct subtitle URL, or translate pasted dialogue/subtitle text into বাংলা.
 */
@Composable
fun AddSubtitleDialog(
    onAddSubtitleFile: (uri: Uri, displayName: String, translateToBangla: Boolean) -> Unit,
    onAddSubtitleUrl: (url: String, label: String, translateToBangla: Boolean) -> Unit,
    onAddSubtitleText: (rawText: String, label: String, translateToBangla: Boolean) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = File, 1 = Link, 2 = Dialogue/Text
    var subtitleUrl by remember { mutableStateOf("") }
    var subtitleText by remember { mutableStateOf("") }
    var subtitleLabel by remember { mutableStateOf("") }
    var translateToBangla by remember { mutableStateOf(true) }
    var inputError by remember { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { pickedUri ->
        if (pickedUri != null) {
            var resolvedName = "Custom Subtitle.srt"
            runCatching {
                context.contentResolver.query(
                    pickedUri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            resolvedName = cursor.getString(idx)?.takeIf { it.isNotBlank() } ?: resolvedName
                        }
                    }
                }
            }
            onAddSubtitleFile(pickedUri, resolvedName, translateToBangla)
            onDismiss()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, GlassHairline, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = CinedorIcons.ClosedCaption,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Add / Translate Subtitle",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("add_subtitle_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Auto Bangla conversion toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianCard)
                        .border(0.8.dp, GlassSoftRim, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "বাংলায় অটো অনুবাদ (Auto বাংলা)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                        Text(
                            text = "যেকোনো ভাষা (English, Turkish, Hindi, Korean…) বাংলায় করে",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = translateToBangla,
                        onCheckedChange = { translateToBangla = it },
                        modifier = Modifier.testTag("add_subtitle_auto_bangla_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhite,
                            checkedTrackColor = CinemaRed,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = ObsidianSurface
                        )
                    )
                }

                // 3-Mode selector: File / URL / Dialogue Text
                val tabs = listOf("ফাইল (.SRT)", "লিঙ্ক (URL)", "কথা / টেক্সট")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianCard)
                        .border(0.8.dp, GlassSoftRim, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { idx, title ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) PureWhite else ObsidianCard)
                                .clickable {
                                    selectedTab = idx
                                    inputError = null
                                }
                                .padding(vertical = 8.dp)
                                .testTag("add_subtitle_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) OnPureWhite else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        Text(
                            text = "ফোন থেকে .SRT, .VTT অথবা .ASS ফাইল সিলেক্ট করুন — Auto বাংলা চালু থাকলে সাথে সাথে বাংলা হয়ে যাবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PureWhite)
                                .clickable {
                                    filePickerLauncher.launch(arrayOf("*/*"))
                                }
                                .testTag("add_subtitle_pick_file_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = CinedorIcons.FolderCopy,
                                    contentDescription = null,
                                    tint = OnPureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Select File (.SRT / .VTT / .ASS)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = OnPureWhite
                                )
                            }
                        }
                    }

                    1 -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianCard)
                                .border(0.85.dp, GlassSoftRim, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            if (subtitleUrl.isEmpty()) {
                                Text(
                                    text = "https://example.com/movie.srt or .vtt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            BasicTextField(
                                value = subtitleUrl,
                                onValueChange = {
                                    subtitleUrl = it
                                    inputError = null
                                },
                                singleLine = true,
                                textStyle = TextStyle(color = TextPrimary, fontSize = 13.5.sp),
                                cursorBrush = SolidColor(PureWhite),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_subtitle_url_input")
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianCard)
                                .border(0.85.dp, GlassSoftRim, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (subtitleLabel.isEmpty()) {
                                Text(
                                    text = "Label (optional, e.g. বাংলা Custom)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            BasicTextField(
                                value = subtitleLabel,
                                onValueChange = { subtitleLabel = it },
                                singleLine = true,
                                textStyle = TextStyle(color = TextPrimary, fontSize = 13.5.sp),
                                cursorBrush = SolidColor(PureWhite),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        inputError?.let { errText ->
                            Text(
                                text = errText,
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PureWhite)
                                .clickable {
                                    val clean = subtitleUrl.trim()
                                    if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) {
                                        inputError = "সঠিক http:// বা https:// সাবটাইটেল লিঙ্ক দিন"
                                    } else {
                                        onAddSubtitleUrl(
                                            clean,
                                            subtitleLabel.trim().ifBlank { if (translateToBangla) "বাংলা (Link)" else "Custom Link" },
                                            translateToBangla
                                        )
                                        onDismiss()
                                    }
                                }
                                .testTag("add_subtitle_load_url_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Load & Translate URL",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = OnPureWhite
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = "যেকোনো ভাষার সংলাপ, স্ক্রিপ্ট বা SRT টেক্সট পেস্ট করুন — বাংলা সাবটাইটেল তৈরি হয়ে ভিডিওতে চলবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianCard)
                                .border(0.85.dp, GlassSoftRim, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (subtitleText.isEmpty()) {
                                Text(
                                    text = "উদাহরণ: Where are you going? / Merhaba nasılsın? অথবা পুরো .srt টেক্সট পেস্ট করুন…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            BasicTextField(
                                value = subtitleText,
                                onValueChange = {
                                    subtitleText = it
                                    inputError = null
                                },
                                minLines = 4,
                                maxLines = 6,
                                textStyle = TextStyle(color = TextPrimary, fontSize = 13.5.sp),
                                cursorBrush = SolidColor(PureWhite),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_subtitle_text_input")
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianCard)
                                .border(0.85.dp, GlassSoftRim, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (subtitleLabel.isEmpty()) {
                                Text(
                                    text = "Label (optional, e.g. বাংলা Dialogue)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            BasicTextField(
                                value = subtitleLabel,
                                onValueChange = { subtitleLabel = it },
                                singleLine = true,
                                textStyle = TextStyle(color = TextPrimary, fontSize = 13.5.sp),
                                cursorBrush = SolidColor(PureWhite),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        inputError?.let { errText ->
                            Text(
                                text = errText,
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PureWhite)
                                .clickable {
                                    val cleanText = subtitleText.trim()
                                    if (cleanText.isBlank()) {
                                        inputError = "অনুবাদ করার জন্য কিছু কথা বা সাবটাইটেল লিখুন"
                                    } else {
                                        onAddSubtitleText(
                                            cleanText,
                                            subtitleLabel.trim().ifBlank {
                                                if (translateToBangla) "বাংলা (Text)" else "Custom Text"
                                            },
                                            translateToBangla
                                        )
                                        onDismiss()
                                    }
                                }
                                .testTag("add_subtitle_load_text_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = CinedorIcons.Translate,
                                    contentDescription = null,
                                    tint = OnPureWhite,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = if (translateToBangla) "বাংলা সাবটাইটেল তৈরি করুন" else "Load Dialogue Subtitle",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = OnPureWhite
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

