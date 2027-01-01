package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.LanguageCatalog
import com.example.data.model.DialectInfo
import com.example.data.model.LanguageInfo
import com.example.data.model.TranslationMode
import com.example.ui.components.AlternativeTranslationRow
import com.example.ui.components.IdiomExpressionCard
import com.example.ui.components.LanguageDialectPickerSheet
import com.example.ui.components.SamplePreviewNoticeBanner
import com.example.ui.state.MainControlsState
import com.example.ui.state.TranslateUiState

private val starterSentences = listOf(
    "I am very tired today",
    "This is really difficult",
    "Don't worry, everything will be fine",
    "It is raining heavily outside",
)

@Composable
fun TranslateScreen(
    controls: MainControlsState,
    uiState: TranslateUiState,
    onSourceTextChange: (String) -> Unit,
    onModeChange: (TranslationMode) -> Unit,
    onSelectSource: (LanguageInfo, DialectInfo) -> Unit,
    onSelectTarget: (LanguageInfo, DialectInfo) -> Unit,
    onSwap: () -> Unit,
    onTranslate: (String?) -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onOpenIdiomStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickingSource by remember { mutableStateOf(false) }
    var pickingTarget by remember { mutableStateOf(false) }

    val isIdiomMode = controls.mode == TranslationMode.IDIOM
    val accentColor by animateColorAsState(
        targetValue = if (isIdiomMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        label = "mode_accent",
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Editorial top brand row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${LanguageCatalog.totalLanguages} languages · ${LanguageCatalog.totalDialects}+ dialects",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "10 ALTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            if (!controls.isLiveAiEnabled) {
                item { SamplePreviewNoticeBanner() }
            }

            // Dual language & dialect switcher
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LanguagePillButton(
                            language = controls.sourceLanguage,
                            dialect = controls.sourceDialect,
                            onClick = { pickingSource = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("source_language_button"),
                        )

                        IconButton(
                            onClick = onSwap,
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = CircleShape,
                                )
                                .testTag("swap_languages_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = stringResource(R.string.action_swap_languages),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        LanguagePillButton(
                            language = controls.targetLanguage,
                            dialect = controls.targetDialect,
                            onClick = { pickingTarget = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("target_language_button"),
                        )
                    }
                }
            }

            // Input Studio Card with Standard <-> Idiom toggle
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isIdiomMode) 1.5.dp else 1.dp,
                        color = if (isIdiomMode) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                    ),
                    tonalElevation = 1.dp,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Mode segmented switch
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                ModeTogglePill(
                                    label = "Standard",
                                    selected = !isIdiomMode,
                                    isIdiom = false,
                                    onClick = { onModeChange(TranslationMode.STANDARD) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_standard_button"),
                                )
                                ModeTogglePill(
                                    label = "Idiom Mode",
                                    selected = isIdiomMode,
                                    isIdiom = true,
                                    onClick = { onModeChange(TranslationMode.IDIOM) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_idiom_button"),
                                )
                            }
                        }

                        TextField(
                            value = controls.sourceText,
                            onValueChange = onSourceTextChange,
                            placeholder = {
                                Text(
                                    text = if (isIdiomMode) {
                                        stringResource(R.string.idiom_input_hint)
                                    } else {
                                        stringResource(R.string.input_hint)
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                            trailingIcon = {
                                if (controls.sourceText.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSourceTextChange("") },
                                        modifier = Modifier.testTag("clear_input_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.action_clear),
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 112.dp)
                                .testTag("source_text_input"),
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${controls.sourceText.length} chars",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Button(
                                onClick = { onTranslate(null) },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("translate_button"),
                            ) {
                                Icon(
                                    imageVector = if (isIdiomMode) Icons.Rounded.AutoAwesome else Icons.Rounded.Translate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = if (isIdiomMode) {
                                        stringResource(R.string.action_convert_idiom)
                                    } else {
                                        stringResource(R.string.action_translate)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            // Quick starter prompt chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(starterSentences) { sentence ->
                        SuggestionChip(
                            onClick = { onTranslate(sentence) },
                            label = {
                                Text(
                                    text = sentence,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                }
            }

            // Result state area
            item {
                AnimatedContent(targetState = uiState, label = "translate_result") { state ->
                    when (state) {
                        TranslateUiState.Idle -> {
                            EmptyTranslatePromptCard(onOpenIdiomStudio = onOpenIdiomStudio)
                        }

                        TranslateUiState.Loading -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Row(
                                    modifier = Modifier.padding(24.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.5.dp,
                                        color = accentColor,
                                    )
                                    Text(
                                        text = "Generating translation & 10 ${controls.targetDialect.name} alternatives…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        is TranslateUiState.Error -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }

                        is TranslateUiState.Success -> {
                            val result = state.result
                            val resultTint = if (result.mode == TranslationMode.IDIOM) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                            }
                            val resultBorder = if (result.mode == TranslationMode.IDIOM) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = resultTint,
                                border = BorderStroke(1.dp, resultBorder),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                        ) {
                                            Text(
                                                text = "${result.targetLanguage.name.uppercase()} · ${result.targetDialect.name.uppercase()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accentColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                        if (result.isSamplePreview) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                            ) {
                                                Text(
                                                    text = "SAMPLE",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = result.primaryTranslation,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = result.phoneticHint,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(
                                            onClick = { onSpeak(result.primaryTranslation, result.targetLanguage.code) },
                                            modifier = Modifier.testTag("speak_primary_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = stringResource(R.string.action_speak),
                                                tint = accentColor,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onCopy(result.primaryTranslation) },
                                            modifier = Modifier.testTag("copy_primary_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = stringResource(R.string.action_copy),
                                                tint = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        IconButton(
                                            onClick = onToggleFavorite,
                                            modifier = Modifier.testTag("save_primary_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (state.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                contentDescription = stringResource(
                                                    if (state.isFavorite) R.string.action_saved else R.string.action_save
                                                ),
                                                tint = if (state.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 10 Natural Alternatives list
            if (uiState is TranslateUiState.Success) {
                val result = uiState.result
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.alternatives_section_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${result.alternatives.size} options",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                items(result.alternatives, key = { it.rank }) { alt ->
                    AlternativeTranslationRow(
                        alternative = alt,
                        onCopy = onCopy,
                        onSpeak = { text -> onSpeak(text, result.targetLanguage.code) },
                    )
                }

                if (result.idiomSuggestions.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.idiom_result_heading),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    items(result.idiomSuggestions) { idiom ->
                        IdiomExpressionCard(
                            expression = idiom,
                            onCopy = onCopy,
                            onSpeak = { text -> onSpeak(text, result.targetLanguage.code) },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (pickingSource) {
        LanguageDialectPickerSheet(
            title = "Source Language & Dialect",
            selectedLanguage = controls.sourceLanguage,
            selectedDialect = controls.sourceDialect,
            onSelect = onSelectSource,
            onDismiss = { pickingSource = false },
        )
    }
    if (pickingTarget) {
        LanguageDialectPickerSheet(
            title = "Target Language & Dialect",
            selectedLanguage = controls.targetLanguage,
            selectedDialect = controls.targetDialect,
            onSelect = onSelectTarget,
            onDismiss = { pickingTarget = false },
        )
    }
}

@Composable
private fun LanguagePillButton(
    language: LanguageInfo,
    dialect: DialectInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = language.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = dialect.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    selected: Boolean,
    isIdiom: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        selected && isIdiom -> MaterialTheme.colorScheme.secondary
        selected -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }
    val fgColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isIdiom) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = fgColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EmptyTranslatePromptCard(onOpenIdiomStudio: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Tap any starter sentence above",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Every translation generates 10 tone-tagged alternatives tailored to your chosen dialect—plus a dedicated Idiom Mode for natural cultural phrasing.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenIdiomStudio)
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Explore Idiom Mode Studio",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
