package com.afaneca.myfin.ui.goals

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.ui.common.goalIconForKey
import com.afaneca.myfin.ui.utils.appLocale
import com.afaneca.myfin.ui.utils.colorGradientColors
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** A goal's colours, built from its colour over the theme surfaces so they work in dark mode and with dynamic colours. */
@Immutable
data class GoalColors(
    val accent: Color,
    val container: Color,
    val fill: Color,
    val content: Color,
    val iconBackground: Color,
)

/** [colorGradient] null means no colour chosen yet, shown with the theme's primary colour. */
@Composable
fun goalColors(colorGradient: String?): GoalColors {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val gradient = colorGradient?.let { colorGradientColors(it) }?.takeUnless { it.isTransparent }
    val accent = gradient?.let { lerp(it.start, it.end, 0.35f) } ?: scheme.primary
    val base = scheme.surfaceContainerLow
    return GoalColors(
        accent = accent,
        container = lerp(base, accent, if (isDark) 0.22f else 0.18f),
        fill = lerp(base, accent, if (isDark) 0.36f else 0.32f),
        content = lerp(accent, scheme.onSurface, if (isDark) 0.35f else 0.6f),
        iconBackground = scheme.surface.copy(alpha = 0.75f),
    )
}

/** Fills the bottom part of the element up to [progress] (0 to 1), like a glass filling up. */
fun Modifier.goalFill(progress: Float, color: Color): Modifier = drawBehind {
    val height = size.height * progress.coerceIn(0f, 1f)
    if (height > 0f) {
        drawRect(color = color, topLeft = Offset(0f, size.height - height), size = Size(size.width, height))
    }
}

@Composable
fun GoalIconCircle(
    iconKey: String?,
    colors: GoalColors,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(colors.iconBackground, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = goalIconForKey(iconKey),
            contentDescription = null,
            tint = colors.content,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun GoalFundedBadge(colors: GoalColors, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(28.dp)
            .background(colors.content, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = stringResource(R.string.goals_funded),
            tint = colors.container,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** The due month, with the year when it isn't this year, or always when [alwaysWithYear]. */
@Composable
fun goalDueMonth(dueDateSeconds: Long, alwaysWithYear: Boolean = false, short: Boolean = false): String {
    val locale = appLocale()
    val date = Date(dueDateSeconds * 1000)
    val dueYear = Calendar.getInstance().apply { time = date }.get(Calendar.YEAR)
    val thisYear = Calendar.getInstance().get(Calendar.YEAR)
    val skeleton = when {
        alwaysWithYear || dueYear != thisYear -> if (short) "MMMyyyy" else "MMMMyyyy"
        else -> "LLLL"
    }
    val pattern = if (skeleton == "LLLL") skeleton else DateFormat.getBestDateTimePattern(locale, skeleton)
    return SimpleDateFormat(pattern, locale).format(date)
}

/** The day of a goal's due date, in the phone's time zone, as the web app shows it. */
@Composable
fun goalDueDay(dueDateSeconds: Long): String {
    val locale = appLocale()
    val pattern = DateFormat.getBestDateTimePattern(locale, "ddMMMyyyy")
    return SimpleDateFormat(pattern, locale).format(Date(dueDateSeconds * 1000))
}

@Composable
fun goalOrdinal(position: Int): String {
    val suffix = when {
        position % 100 in 11..13 -> R.string.goals_ordinal_suffix_other
        position % 10 == 1 -> R.string.goals_ordinal_suffix_one
        position % 10 == 2 -> R.string.goals_ordinal_suffix_two
        position % 10 == 3 -> R.string.goals_ordinal_suffix_few
        else -> R.string.goals_ordinal_suffix_other
    }
    return stringResource(R.string.goals_ordinal, position, stringResource(suffix))
}

fun BigDecimal.toPercentLabel(): String = stripTrailingZeros().toPlainString() + "%"

@Composable
fun accountName(accountId: Int, accounts: Map<Int, UserAccount>): String =
    accounts[accountId]?.name ?: stringResource(R.string.goals_account_fallback, accountId)

/** "A", "A and B", "A, B and C". */
@Composable
fun joinWithAnd(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names.first()
    else -> stringResource(R.string.goals_join_last, names.dropLast(1).joinToString(", "), names.last())
}

/** The currency's symbol in the app's language, such as € for EUR. */
@Composable
fun currencySymbol(currency: String): String {
    val locale = appLocale()
    return runCatching { java.util.Currency.getInstance(currency.uppercase(Locale.US)).getSymbol(locale) }
        .getOrDefault(currency)
}
