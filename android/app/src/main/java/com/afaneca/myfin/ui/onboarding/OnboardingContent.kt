package com.afaneca.myfin.ui.onboarding

import android.os.Build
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
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
                            Brand(Modifier.align(Alignment.CenterHorizontally).width(180.dp).height(88.dp))
                            Spacer(Modifier.height(spacing.larger2))
                            Text(
                                stringResource(R.string.onboarding_welcome_title),
                                Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.headlineLarge,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(spacing.medium))
                            Text(
                                stringResource(R.string.onboarding_welcome_body),
                                Modifier.align(Alignment.CenterHorizontally).widthIn(max = 260.dp),
                                style = MaterialTheme.typography.bodyLarge,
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
                            MFTextInput(
                                value = state.apiUrl,
                                onValueChange = { onEvent(OnboardingContract.Event.UrlChanged(it)) },
                                label = stringResource(R.string.onboarding_url_label),
                                modifier = Modifier.fillMaxWidth(), enabled = !state.isLoading,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                                placeholder = { Text("https://api.example.com") },
                                supportingText = { Text(stringResource(R.string.onboarding_url_hint)) },
                            )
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
            key(state.step) {
                MFPrimaryButton(
                    text = stringResource(when {
                        state.isLoading -> R.string.onboarding_connecting
                        isWelcome -> R.string.onboarding_get_started
                        state.step == OnboardingContract.Step.Instance -> R.string.onboarding_connect
                        else -> R.string.onboarding_continue
                    }),
                    isEnabled = state.canContinue,
                    onClick = { onEvent(OnboardingContract.Event.Continue) },
                )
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
