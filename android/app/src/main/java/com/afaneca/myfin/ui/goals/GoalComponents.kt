package com.afaneca.myfin.ui.goals

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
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

/**
 * A goal's colours, built from its colour over the theme surfaces so they work in dark mode and with dynamic colours.
 * [content] is used for text, icons and badges on [container], [fill] and [iconBackground], and always reads on all three.
 */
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
fun goalColors(colorGradient: String?): GoalColors = goalColors(colorGradient, MaterialTheme.colorScheme)

/** Contrast that captions get even at [GOAL_SECONDARY_ALPHA]: the WCAG level for normal text. */
internal const val GOAL_MIN_CONTRAST = 4.5f
internal const val GOAL_SECONDARY_ALPHA = 0.85f

internal fun goalColors(colorGradient: String?, scheme: ColorScheme): GoalColors {
    val isDark = scheme.surface.luminance() < 0.5f
    val gradient = colorGradient?.let { colorGradientColors(it) }?.takeUnless { it.isTransparent }
    val accent = gradient?.let { lerp(it.start, it.end, 0.35f) } ?: scheme.primary
    val base = scheme.surfaceContainerLow
    val container = readableTint(base, accent, if (isDark) 0.22f else 0.18f, scheme.onSurface)
    val fill = readableTint(base, accent, if (isDark) 0.36f else 0.32f, scheme.onSurface)
    // A neutral, nearly opaque surface, so badges and pills don't depend on how light the goal colour is.
    val iconBackground = lerp(container, scheme.surface, 0.85f)
    val content = readableColor(
        preferred = lerp(accent, scheme.onSurface, if (isDark) 0.35f else 0.6f),
        fallback = scheme.onSurface,
        backgrounds = listOf(container, fill, iconBackground),
        alpha = GOAL_SECONDARY_ALPHA,
    )
    return GoalColors(accent, container, fill, content, iconBackground)
}

/**
 * [base] mixed with [accent] by [amount], or by less when [text] would not read on it: very light colours such as
 * yellow would otherwise make the fill too bright for light text in dark mode.
 */
internal fun readableTint(base: Color, accent: Color, amount: Float, text: Color): Color {
    var mix = amount
    while (mix > 0f) {
        val tint = lerp(base, accent, mix)
        if (contrastRatio(lerp(tint, text, GOAL_SECONDARY_ALPHA), tint) >= GOAL_MIN_CONTRAST) return tint
        mix -= 0.02f
    }
    return base
}

/** The WCAG contrast ratio between two opaque colours, from 1 to 21. */
internal fun contrastRatio(a: Color, b: Color): Float {
    val lighter = maxOf(a.luminance(), b.luminance())
    val darker = minOf(a.luminance(), b.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * [preferred], moved toward [fallback] only as far as needed to reach [minContrast] on every one of [backgrounds],
 * also when drawn at [alpha]. Gives [fallback] if even that is not enough.
 */
internal fun readableColor(
    preferred: Color,
    fallback: Color,
    backgrounds: List<Color>,
    minContrast: Float = GOAL_MIN_CONTRAST,
    alpha: Float = 1f,
): Color {
    fun readable(color: Color) = backgrounds.all { background ->
        contrastRatio(lerp(background, color, alpha), background) >= minContrast
    }
    for (step in 0..10) {
        val candidate = lerp(preferred, fallback, step / 10f)
        if (readable(candidate)) return candidate
    }
    return fallback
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

/** A small label on a goal's tile or header, on the same neutral surface as the icon, so it reads on every goal colour. */
@Composable
fun GoalPill(
    text: String,
    colors: GoalColors,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .background(colors.iconBackground, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon?.let {
            Icon(imageVector = it, contentDescription = null, tint = colors.content, modifier = Modifier.size(15.dp))
        }
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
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
