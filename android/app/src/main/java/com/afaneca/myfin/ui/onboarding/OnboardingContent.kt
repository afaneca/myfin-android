package com.afaneca.myfin.ui.onboarding

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.MFTextInput
import com.afaneca.myfin.ui.theme.AppTheme
import com.afaneca.myfin.ui.theme.LocalSpacing
import kotlinx.coroutines.delay

private const val WELCOME_STAGE_LOGO = 1
private const val WELCOME_STAGE_TEXT = 2
private const val WELCOME_STAGE_ACTION = 3

@Composable
fun OnboardingContent(
    state: OnboardingContract.MainState,
    onEvent: (OnboardingContract.Event) -> Unit,
    onOpenDocs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    val scrollState = rememberScrollState()
    val isWelcome = state.step == OnboardingContract.Step.Welcome
    LaunchedEffect(state.step) { scrollState.scrollTo(0) }

    val inPreview = LocalInspectionMode.current
    var welcomeStage by rememberSaveable {
        mutableStateOf(if (inPreview) WELCOME_STAGE_ACTION else 0)
    }
    LaunchedEffect(Unit) {
        if (inPreview) return@LaunchedEffect
        if (welcomeStage < WELCOME_STAGE_LOGO) welcomeStage = WELCOME_STAGE_LOGO
        delay(420)
        if (welcomeStage < WELCOME_STAGE_TEXT) welcomeStage = WELCOME_STAGE_TEXT
        delay(560)
        if (welcomeStage < WELCOME_STAGE_ACTION) welcomeStage = WELCOME_STAGE_ACTION
    }

    val logoVisible = welcomeStage >= WELCOME_STAGE_LOGO
    val textVisible = welcomeStage >= WELCOME_STAGE_TEXT
    val actionVisible = !isWelcome || welcomeStage >= WELCOME_STAGE_ACTION

    val logoAlpha by animateFloatAsState(
        targetValue = if (logoVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "welcomeLogoAlpha",
    )
    val logoScale by animateFloatAsState(
        targetValue = if (logoVisible) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "welcomeLogoScale",
    )
    val logoOffset by animateDpAsState(
        targetValue = if (logoVisible) 0.dp else 18.dp,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "welcomeLogoOffset",
    )
    val titleAlpha by animateFloatAsState(
        targetValue = if (textVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
        label = "welcomeTitleAlpha",
    )
    val titleOffset by animateDpAsState(
        targetValue = if (textVisible) 0.dp else 20.dp,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "welcomeTitleOffset",
    )
    val subtitleAlpha by animateFloatAsState(
        targetValue = if (textVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 460, delayMillis = 70, easing = FastOutSlowInEasing),
        label = "welcomeSubtitleAlpha",
    )
    val subtitleOffset by animateDpAsState(
        targetValue = if (textVisible) 0.dp else 20.dp,
        animationSpec = tween(durationMillis = 560, delayMillis = 70, easing = FastOutSlowInEasing),
        label = "welcomeSubtitleOffset",
    )
    val actionAlpha by animateFloatAsState(
        targetValue = if (actionVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "welcomeActionAlpha",
    )
    val actionScale by animateFloatAsState(
        targetValue = if (actionVisible) 1f else 0.94f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "welcomeActionScale",
    )
    val actionOffset by animateDpAsState(
        targetValue = if (actionVisible) 0.dp else 14.dp,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "welcomeActionOffset",
    )

    Box(modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxHeight()
                .padding(horizontal = spacing.large)
                .padding(bottom = spacing.large),
        ) {
            Row(
                Modifier.fillMaxWidth().height(spacing.largest),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isWelcome) {
                    IconButton(
                        enabled = !state.isLoading,
                        onClick = { onEvent(OnboardingContract.Event.Back) },
                    ) {
                        Icon(painterResource(R.drawable.arrow_back_24), stringResource(R.string.go_back))
                    }
                    Spacer(Modifier.weight(1f))
                    Brand(Modifier.width(72.dp).height(32.dp))
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(scrollState).heightIn(min = maxHeight)
                        .padding(top = if (isWelcome) 0.dp else spacing.large, bottom = spacing.large),
                    verticalArrangement = if (isWelcome) Arrangement.Center else Arrangement.spacedBy(spacing.larger1),
                ) {
                    when (state.step) {
                        OnboardingContract.Step.Welcome -> {
                            Brand(
                                Modifier.align(Alignment.CenterHorizontally).width(180.dp).height(88.dp)
                                    .graphicsLayer {
                                        alpha = logoAlpha
                                        scaleX = logoScale
                                        scaleY = logoScale
                                        translationY = logoOffset.toPx()
                                    },
                            )
                            Spacer(Modifier.height(spacing.larger2))
                            Text(
                                stringResource(R.string.onboarding_welcome_title),
                                Modifier.fillMaxWidth().graphicsLayer {
                                    alpha = titleAlpha
                                    translationY = titleOffset.toPx()
                                },
                                style = MaterialTheme.typography.headlineLarge,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(spacing.medium))
                            Text(
                                stringResource(R.string.onboarding_welcome_body),
                                Modifier.align(Alignment.CenterHorizontally).widthIn(max = 320.dp)
                                    .graphicsLayer {
                                        alpha = subtitleAlpha
                                        translationY = subtitleOffset.toPx()
                                    },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(spacing.larger2))
                        }
                        OnboardingContract.Step.Theme -> {
                            Heading(R.string.onboarding_theme_title, R.string.onboarding_theme_body)
                            Column(
                                Modifier.selectableGroup(),
                                verticalArrangement = Arrangement.spacedBy(spacing.medium),
                            ) {
                                ThemeChoice(
                                    dynamic = true, selected = state.useDynamicTheme, enabled = !state.isLoading,
                                    onClick = { onEvent(OnboardingContract.Event.ThemeChanged(true)) },
                                )
                                ThemeChoice(
                                    dynamic = false, selected = !state.useDynamicTheme, enabled = !state.isLoading,
                                    onClick = { onEvent(OnboardingContract.Event.ThemeChanged(false)) },
                                )
                            }
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                                Text(
                                    stringResource(R.string.onboarding_dynamic_unavailable),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        OnboardingContract.Step.Instance -> {
                            Heading(R.string.onboarding_instance_title, R.string.onboarding_instance_body)
                            val demoInstanceUrl = stringResource(R.string.demo_instance_url)
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                                MFTextInput(
                                    value = state.apiUrl,
                                    onValueChange = { onEvent(OnboardingContract.Event.UrlChanged(it)) },
                                    label = stringResource(R.string.onboarding_url_label),
                                    modifier = Modifier.fillMaxWidth(), enabled = !state.isLoading,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                                    placeholder = { Text("https://api.example.com") },
                                    supportingText = { Text(stringResource(R.string.onboarding_url_hint)) },
                                )
                                TextButton(
                                    onClick = { onEvent(OnboardingContract.Event.UrlChanged(demoInstanceUrl)) },
                                    enabled = !state.isLoading,
                                    contentPadding = PaddingValues(0.dp),
                                ) {
                                    Text(stringResource(R.string.onboarding_use_demo_instance))
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                                Text(
                                    stringResource(R.string.onboarding_instance_help),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(onClick = onOpenDocs, contentPadding = PaddingValues(0.dp)) {
                                    Text(stringResource(R.string.onboarding_setup_guide))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(spacing.medium))
            Box(
                Modifier.fillMaxWidth().graphicsLayer {
                    alpha = actionAlpha
                    scaleX = actionScale
                    scaleY = actionScale
                    translationY = actionOffset.toPx()
                },
            ) {
                key(state.step) {
                    MFPrimaryButton(
                        text = stringResource(when {
                            state.isLoading -> R.string.onboarding_connecting
                            isWelcome -> R.string.onboarding_get_started
                            state.step == OnboardingContract.Step.Instance -> R.string.onboarding_connect
                            else -> R.string.onboarding_continue
                        }),
                        isEnabled = state.canContinue && actionVisible,
                        onClick = { onEvent(OnboardingContract.Event.Continue) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Brand(modifier: Modifier) {
    Image(
        painterResource(R.drawable.myfin_logo_transparent), null, modifier,
        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary),
    )
}

@Composable
private fun Heading(title: Int, body: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.medium)) {
        Text(stringResource(title), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(body), style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ThemeChoice(dynamic: Boolean, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val spacing = LocalSpacing.current
    OutlinedCard(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().semantics { this.selected = selected; role = Role.RadioButton },
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                Text(
                    stringResource(if (dynamic) R.string.onboarding_theme_phone else R.string.onboarding_theme_myfin),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(if (dynamic) R.string.onboarding_theme_phone_body else R.string.onboarding_theme_myfin_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AppTheme(dynamicColor = dynamic) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary).forEach { color ->
                            Box(Modifier.size(16.dp).background(color, CircleShape))
                        }
                    }
                }
            }
            RadioButton(selected = selected, onClick = null)
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun WelcomePreview() {
    AppTheme(dynamicColor = false) { OnboardingContent(OnboardingContract.MainState(), {}, {}) }
}
