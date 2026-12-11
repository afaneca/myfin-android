package com.afaneca.myfin.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.ui.theme.AppTheme
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFTextInput
import com.afaneca.myfin.ui.theme.LocalSpacing

@Composable
fun SettingsContent(
    uiState: SettingsContract.MainState,
    language: AppLanguage,
    onBaseApiUrlChange: (String) -> Unit,
    onDynamicThemeChange: (Boolean) -> Unit,
    onAnnualPlanningChange: (Boolean) -> Unit = {},
    onLanguageSelected: (AppLanguage) -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onOpenSourceLicensesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(LocalSpacing.current.medium),
    ) {
        // API URL Setting
        var isEditing by remember { mutableStateOf(false) }
        var tempApiUrl by remember { mutableStateOf(uiState.baseApiUrl) }

        LaunchedEffect(uiState.baseApiUrl) {
            tempApiUrl = uiState.baseApiUrl
        }


        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LocalSpacing.current.medium),
            ) {
                Text(
                    text = stringResource(R.string.settings_base_api_url_label),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(LocalSpacing.current.small))
                if (isEditing) {
                    MFTextInput(
                        modifier = Modifier.fillMaxWidth(),
                        value = tempApiUrl,
                        enabled = !uiState.isLoading,
                        onValueChange = { tempApiUrl = it },
                        label = stringResource(R.string.settings_base_api_url_label),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { isEditing = false }) {
                            Text(stringResource(R.string.cancel))
                        }
                        TextButton(
                            enabled = !uiState.isLoading,
                            onClick = {
                                onBaseApiUrlChange(tempApiUrl)
                                isEditing = false
                            },
                        ) {
                            Text(stringResource(R.string.save))
                        }
                    }
                } else {
                    Text(text = uiState.baseApiUrl)
                    TextButton(
                        modifier = Modifier.align(Alignment.End),
                        enabled = !uiState.isLoading,
                        onClick = { isEditing = true },
                    ) {
                        Text(stringResource(R.string.edit))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(LocalSpacing.current.medium))

        // Dynamic Color Setting
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LocalSpacing.current.medium),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.settings_use_dynamic_theme_label),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.settings_use_dynamic_theme_description),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(
                    checked = uiState.useDynamicTheme,
                    onCheckedChange = onDynamicThemeChange,
                )
            }
        }

        Spacer(modifier = Modifier.height(LocalSpacing.current.medium))

        uiState.annualPlanningEnabled?.let { isEnabled ->
            AnnualPlanningSetting(
                isEnabled = isEnabled,
                isSaving = uiState.isSavingAnnualPlanning,
                onChange = onAnnualPlanningChange,
            )
            Spacer(modifier = Modifier.height(LocalSpacing.current.medium))
        }

        LanguageSetting(language, onLanguageSelected)

        Spacer(modifier = Modifier.height(LocalSpacing.current.medium))

        val legalItemColors = ListItemDefaults.colors(containerColor = Color.Transparent)
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                modifier = Modifier.clickable(role = Role.Button, onClick = onPrivacyPolicyClick),
                headlineContent = { Text(stringResource(R.string.settings_privacy_policy)) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                colors = legalItemColors,
            )
            HorizontalDivider()
            ListItem(
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenSourceLicensesClick),
                headlineContent = { Text(stringResource(R.string.settings_open_source_licenses)) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                colors = legalItemColors,
            )
        }
    }
}

/** Yearly margins per category; only shown when signed in to a server that supports it. */
@Composable
private fun AnnualPlanningSetting(isEnabled: Boolean, isSaving: Boolean, onChange: (Boolean) -> Unit) {
    var isDescriptionVisible by remember { mutableStateOf(false) }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(LocalSpacing.current.medium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_annual_planning_label),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.settings_annual_planning_strapline),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(
                    checked = isEnabled,
                    enabled = !isSaving,
                    onCheckedChange = onChange,
                )
            }
            TextButton(
                onClick = { isDescriptionVisible = !isDescriptionVisible },
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(
                    stringResource(
                        if (isDescriptionVisible) R.string.annual_hide_details else R.string.annual_show_details,
                    ),
                )
            }
            if (isDescriptionVisible) {
                Text(
                    text = stringResource(R.string.settings_annual_planning_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LanguageSetting(language: AppLanguage, onLanguageSelected: (AppLanguage) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    val title = stringResource(R.string.settings_language_label)

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            modifier = Modifier.clickable(role = Role.Button) { showPicker = true },
            headlineContent = { Text(title) },
            supportingContent = { Text(stringResource(language.label)) },
            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(title) },
            text = {
                Column(Modifier.selectableGroup()) {
                    AppLanguage.entries.forEach { option ->
                        val selected = option == language
                        ListItem(
                            modifier = Modifier.selectable(selected = selected, role = Role.RadioButton) {
                                showPicker = false
                                if (!selected) onLanguageSelected(option)
                            },
                            headlineContent = { Text(stringResource(option.label)) },
                            leadingContent = { RadioButton(selected = selected, onClick = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsContentPreview() {
    AppTheme {
        SettingsContent(
            uiState = SettingsContract.MainState(
                baseApiUrl = "https://api.example.com",
                useDynamicTheme = true,
            ),
            language = AppLanguage.SystemDefault,
            onBaseApiUrlChange = {},
            onDynamicThemeChange = {},
            onLanguageSelected = {},
            onPrivacyPolicyClick = {},
            onOpenSourceLicensesClick = {},
        )
    }
}
