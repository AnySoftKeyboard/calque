package com.anysoftkeyboard.calque.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anysoftkeyboard.calque.R
import com.anysoftkeyboard.calque.data.models.CuratedLesson
import com.anysoftkeyboard.calque.reader.CurriculumCatalog
import com.anysoftkeyboard.calque.ui.theme.CalqueTheme

internal enum class ReadPage {
    HOME,
    GUIDED,
    PRACTICE,
    PACKS,
    SAVED,
}

@Composable
internal fun ReadHome(
    state: ReaderUiState,
    onStart: () -> Unit,
    onConversation: () -> Unit,
    onPaste: () -> Unit,
    onBrowse: (ReadPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CalqueTheme.colors
    val lastSource = state.lastReadingSource
    val guidedCount = CurriculumCatalog.guidedLessons(state.curriculumLessons).size
    val practiceLevels = CurriculumCatalog.practiceLevels(state.curriculumLessons)
    val packCount = practiceLevels.values.sumOf { it.size }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.read_home_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.read_home_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        item {
            val eyebrow =
                if (lastSource == null) stringResource(R.string.read_start_here_eyebrow)
                else stringResource(R.string.read_continue_eyebrow)
            val title =
                if (lastSource == null) stringResource(R.string.read_sentence_zero_title)
                else CurriculumCatalog.displayTitle(lastSource)
            val detail =
                if (lastSource == null) stringResource(R.string.read_sentence_zero_detail)
                else stringResource(R.string.read_continue_detail)
            ReadEntry(
                title = title,
                detail = detail,
                eyebrow = eyebrow,
                highlighted = true,
                onClick = onStart,
            )
        }
        item {
            ReadEntry(
                title = stringResource(R.string.read_conversations_title),
                detail = stringResource(R.string.read_conversations_detail),
                eyebrow = stringResource(R.string.read_conversations_eyebrow),
                onClick = onConversation,
            )
        }
        item {
            val detail =
                if (guidedCount > 0) {
                    stringResource(R.string.read_guided_count_detail, guidedCount)
                } else {
                    stringResource(R.string.read_guided_detail)
                }
            ReadEntry(
                title = stringResource(R.string.read_guided_title),
                detail = detail,
                onClick = { onBrowse(ReadPage.GUIDED) },
            )
        }
        item {
            val detail =
                if (packCount > 0) {
                    stringResource(
                        R.string.read_practice_count_detail,
                        packCount,
                        practiceLevels.size
                    )
                } else {
                    stringResource(R.string.read_practice_detail)
                }
            ReadEntry(
                title = stringResource(R.string.read_practice_title),
                detail = detail,
                onClick = { onBrowse(ReadPage.PRACTICE) },
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onPaste, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.paste_text))
                }
                val savedLabel =
                    if (state.savedPassages.isEmpty()) {
                        stringResource(R.string.passages_heading)
                    } else {
                        stringResource(
                            R.string.read_saved_count,
                            stringResource(R.string.passages_heading),
                            state.savedPassages.size,
                        )
                    }
                OutlinedButton(
                    onClick = { onBrowse(ReadPage.SAVED) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(savedLabel)
                }
            }
        }
    }
}

@Composable
internal fun ReadCatalog(
    state: ReaderUiState,
    page: ReadPage,
    level: Int?,
    onLevel: (Int) -> Unit,
    onLesson: (CuratedLesson) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CalqueTheme.colors
    val practiceLevels = CurriculumCatalog.practiceLevels(state.curriculumLessons)
    val guidedLevels = CurriculumCatalog.guidedLevels(state.curriculumLessons)
    val selectedPacks = CurriculumCatalog.packsForLevel(state.curriculumLessons, level ?: 0)

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.read_back), color = colors.slateBlueAccent)
            }
        }
        item {
            val title =
                when (page) {
                    ReadPage.GUIDED -> stringResource(R.string.read_guided_title)
                    ReadPage.PRACTICE -> stringResource(R.string.read_practice_title)
                    else -> stringResource(R.string.read_practice_packs_title, level ?: 0)
                }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = FontFamily.Serif,
                color = colors.textPrimary,
            )
        }
        if (state.isLoading && state.curriculumLessons.isEmpty()) {
            item {
                Text(stringResource(R.string.read_loading_lessons), color = colors.textSecondary)
            }
        } else if (page == ReadPage.PRACTICE) {
            items(practiceLevels.entries.toList(), key = { it.key }) { (tier, packs) ->
                ReadEntry(
                    title = practiceLevelTitle(tier),
                    detail = stringResource(R.string.read_practice_pack_count, packs.size),
                    onClick = { onLevel(tier) },
                )
            }
            if (practiceLevels.isEmpty()) {
                item { Text(stringResource(R.string.read_no_packs), color = colors.textSecondary) }
            }
        } else if (page == ReadPage.GUIDED) {
            for ((tier, group) in guidedLevels) {
                item {
                    val header =
                        if (tier == 0) stringResource(R.string.read_guided_first_sentences)
                        else stringResource(R.string.read_guided_short_stories, tier)
                    Text(
                        text = header,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.cognateEmerald,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                items(group, key = { it.lessonId }) { lesson ->
                    ReadEntry(lesson.title, lesson.targetConcept) { onLesson(lesson) }
                }
            }
            if (guidedLevels.isEmpty()) {
                item {
                    Text(stringResource(R.string.read_no_lessons), color = colors.textSecondary)
                }
            }
        } else {
            items(selectedPacks, key = { it.lessonId }) { lesson ->
                ReadEntry(lesson.title, lesson.targetConcept) { onLesson(lesson) }
            }
            if (selectedPacks.isEmpty()) {
                item { Text(stringResource(R.string.read_no_packs), color = colors.textSecondary) }
            }
        }
    }
}

@Composable
private fun practiceLevelTitle(tier: Int): String {
    val label =
        when (tier) {
            0 -> stringResource(R.string.read_level_0_name)
            1 -> stringResource(R.string.read_level_1_name)
            2 -> stringResource(R.string.read_level_2_name)
            else -> null
        }
    return if (label != null) {
        stringResource(R.string.read_practice_level_named, tier, label)
    } else {
        stringResource(R.string.read_practice_level_title, tier)
    }
}

@Composable
private fun ReadEntry(
    title: String,
    detail: String,
    eyebrow: String? = null,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = CalqueTheme.colors
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = if (highlighted) colors.surfaceElevated else colors.surface
            ),
        border = BorderStroke(1.dp, if (highlighted) colors.slateBlueAccent else colors.border),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (eyebrow != null) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (highlighted) colors.slateBlueAccent else colors.cognateEmerald,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Serif,
                color = colors.textPrimary,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}
