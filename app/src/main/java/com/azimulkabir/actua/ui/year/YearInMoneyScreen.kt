package com.azimulkabir.actua.ui.year

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.insights.YearCard
import com.azimulkabir.actua.data.insights.YearStory
import com.azimulkabir.actua.data.preferences.ScreenPrivacyPreferences
import com.azimulkabir.actua.data.share.ShareImage
import com.azimulkabir.actua.ui.components.ActuaCardDivider
import com.azimulkabir.actua.ui.components.ActuaFormCard
import com.azimulkabir.actua.ui.components.ActuaFormRow
import com.azimulkabir.actua.ui.components.ActuaLoading
import com.azimulkabir.actua.ui.components.ActuaPrimaryActionBar
import com.azimulkabir.actua.ui.components.ActuaTextButton
import com.azimulkabir.actua.ui.components.BalanceVisibility
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.systemAnimationsEnabled
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The story, full screen. [loaded] is false while it is worked out; [story] is null when the year has too little data. */
@Composable
internal fun YearInMoneyDialog(story: YearStory?, loaded: Boolean, hideDecimals: Boolean, onDismiss: () -> Unit) {
    // The card being shared, by its place in the story.
    var sharing by rememberSaveable { mutableStateOf<Int?>(null) }
    FullScreen(stringResource(R.string.year_title), onDismiss) {
        when {
            !loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ActuaLoading() }
            story == null -> Box(Modifier.fillMaxSize().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.year_unavailable), textAlign = TextAlign.Center)
            }
            else -> YearStoryPages(story, hideDecimals, onShare = { sharing = it })
        }
    }
    val card = sharing?.let { story?.cards?.getOrNull(it) }
    if (story != null && card != null) {
        FullScreen(stringResource(R.string.year_share_title), onDismiss = { sharing = null }) {
            ShareYearCard(card, story, hideDecimals)
        }
    }
}

@Composable
private fun FullScreen(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    // The window keeps the screenshot protection of the one below it.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.year_close))
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                }
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            }
        }
    }
}

/** The cards, one to a page. They move only by a swipe or the buttons, never by themselves. */
@Composable
internal fun YearStoryPages(story: YearStory, hideDecimals: Boolean, onShare: (Int) -> Unit) {
    val pages = rememberPagerState { story.cards.size }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    fun go(page: Int) {
        scope.launch {
            if (systemAnimationsEnabled(context)) pages.animateScrollToPage(page) else pages.scrollToPage(page)
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(pages, Modifier.weight(1f).fillMaxWidth().testTag("yearPages")) { page ->
            // Centered when it fits, and scrolling when large text makes it taller than the page.
            Box(Modifier.fillMaxSize().padding(Spacing.lg), contentAlignment = Alignment.Center) {
                YearCardSurface(Modifier.widthIn(max = 480.dp)) {
                    YearCardContent(
                        story.cards[page], story, hideDecimals, YearReveal(),
                        Modifier.verticalScroll(rememberScrollState()).padding(Spacing.xl),
                    )
                }
            }
        }
        Row(Modifier.padding(horizontal = Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { go(pages.currentPage - 1) }, enabled = pages.currentPage > 0) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = stringResource(R.string.year_previous))
            }
            Text(
                stringResource(R.string.year_position, pages.currentPage + 1, story.cards.size),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = Spacing.md).semantics { liveRegion = LiveRegionMode.Polite },
            )
            IconButton(onClick = { go(pages.currentPage + 1) }, enabled = pages.currentPage < story.cards.lastIndex) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = stringResource(R.string.year_next))
            }
        }
        ActuaTextButton(onClick = { onShare(pages.currentPage) }, modifier = Modifier.padding(bottom = Spacing.sm)) {
            Icon(Icons.Outlined.Share, contentDescription = null)
            Text(stringResource(R.string.year_share), Modifier.padding(start = Spacing.sm))
        }
    }
}

@Composable
private fun YearCardSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        content = content,
    )
}

/** Picks what the image shows, with the image itself as the preview: what is drawn there is what gets shared. */
@Composable
internal fun ShareYearCard(card: YearCard, story: YearStory, hideDecimals: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var amounts by rememberSaveable { mutableStateOf(false) }
    var payees by rememberSaveable { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    val protectedScreen = remember { ScreenPrivacyPreferences(context).hideInRecents }
    val image = rememberGraphicsLayer()
    val chooserTitle = stringResource(R.string.year_share_title)
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            // The image is the same whatever text size the phone uses.
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1f)) {
                Column(
                    Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 420.dp)
                        .drawWithContent {
                            image.record { this@drawWithContent.drawContent() }
                            drawLayer(image)
                        }
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(Spacing.xl)
                        .testTag("yearShareCard"),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer) {
                        YearCardContent(card, story, hideDecimals, YearReveal(amounts, payees), Modifier.padding(bottom = Spacing.xl))
                        Text("Actua · ${story.year}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Note(stringResource(R.string.year_share_preview))
            val offersPayee = card is YearCard.FavoritePayee
            if (card.hasAmounts || offersPayee) ActuaFormCard {
                if (card.hasAmounts) {
                    val hidden = BalanceVisibility.hidden
                    ActuaFormRow(
                        icon = Icons.Outlined.Payments,
                        label = stringResource(R.string.year_share_amounts),
                        value = null,
                        caption = if (hidden) stringResource(R.string.year_share_amounts_hidden) else null,
                        enabled = !hidden,
                        checked = amounts && !hidden,
                        onClick = { amounts = !amounts },
                    )
                }
                if (offersPayee) {
                    ActuaCardDivider()
                    ActuaFormRow(
                        icon = Icons.Outlined.Storefront,
                        label = stringResource(R.string.year_share_payee),
                        value = null,
                        checked = payees,
                        onClick = { payees = !payees },
                    )
                }
            }
            if (protectedScreen) Note(stringResource(R.string.year_share_protected))
            if (failed) Text(stringResource(R.string.year_share_failed), color = MaterialTheme.colorScheme.error)
        }
        ActuaPrimaryActionBar(
            text = stringResource(R.string.year_share),
            icon = Icons.Outlined.Share,
            enabled = !preparing,
            onClick = {
                preparing = true
                failed = false
                scope.launch {
                    try {
                        val bitmap = image.toImageBitmap().asAndroidBitmap()
                        val intent = withContext(Dispatchers.IO) {
                            ShareImage.intent(context, bitmap, "Actua-${story.year}", chooserTitle)
                        }
                        context.startActivity(intent)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        failed = true
                    } finally {
                        preparing = false
                    }
                }
            },
        )
    }
}

@Composable
private fun Note(text: String) = Text(
    text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
)
