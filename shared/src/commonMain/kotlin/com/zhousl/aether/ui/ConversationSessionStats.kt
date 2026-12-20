package com.zhousl.aether.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhousl.aether.data.PromptCacheTotals
import com.zhousl.aether.shared.resources.Res
import com.zhousl.aether.shared.resources.chat_context_percent
import com.zhousl.aether.shared.resources.chat_stats_tokens_cache
import com.zhousl.aether.shared.resources.chat_stats_turns_steps
import com.zhousl.aether.ui.theme.AetherOnSurfaceVariant
import kotlin.math.roundToLong
import org.jetbrains.compose.resources.stringResource

data class ConversationSessionStats(
    val turns: Int,
    val steps: Int,
    val tokensPerSecond: Double?,
    val totalTokens: Long?,
    val cacheHitRate: Double?,
    val contextPercent: Int?,
)

class ConversationSessionStatsBuilder {
    private var turns = 0
    private var steps = 0
    private var latestSpeed: Double? = null
    private var tokens = 0L
    private val cache = PromptCacheTotals()

    fun addMessage(
        fromUser: Boolean,
        toolCount: Int,
        tokensPerSecond: Double?,
        totalTokens: Long?,
        inputTokens: Long?,
        cachedInputTokens: Long?,
        cacheWriteTokens: Long?,
    ) {
        if (fromUser) turns++
        steps += toolCount
        if (tokensPerSecond != null) latestSpeed = tokensPerSecond
        tokens += totalTokens ?: 0L
        cache.add(inputTokens, cachedInputTokens, cacheWriteTokens)
    }

    fun build(contextPercent: Int?) = ConversationSessionStats(
        turns = turns,
        steps = steps,
        tokensPerSecond = latestSpeed,
        totalTokens = tokens.takeIf { it > 0L },
        cacheHitRate = cache.hitRate,
        contextPercent = contextPercent,
    )
}

@Composable
fun ConversationSessionStatsRow(stats: ConversationSessionStats) {
    if (stats.turns == 0 && stats.totalTokens == null) return
    val rate = stats.tokensPerSecond?.let(::formatSharedDecimal) ?: "-"
    val tokens = stats.totalTokens?.let(::formatCompactTokenCount) ?: "-"
    val cache = stats.cacheHitRate?.let(::formatSharedPercent) ?: "-"
    val tint = AetherOnSurfaceVariant.copy(alpha = 0.72f)
    val style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)

    @Composable
    fun Segment(icon: ImageVector, text: String) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(10.dp))
            Text(text, style = style, color = tint)
        }
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 12.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Segment(
            LucideIcons.RotateCcw,
            stringResource(Res.string.chat_stats_turns_steps, stats.turns, stats.steps, rate),
        )
        Segment(
            LucideIcons.ChartNoAxesColumn,
            stringResource(Res.string.chat_stats_tokens_cache, tokens, cache),
        )
        stats.contextPercent?.let { percent ->
            val contextLabel = stringResource(Res.string.chat_context_percent, "$percent%")
            Row(
                modifier = Modifier.clearAndSetSemantics { contentDescription = contextLabel },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CircularProgressIndicator(
                    progress = { percent.coerceIn(0, 100) / 100f },
                    modifier = Modifier.size(11.dp),
                    color = tint,
                    trackColor = AetherOnSurfaceVariant.copy(alpha = 0.18f),
                    strokeWidth = 1.5.dp,
                )
                Text("$percent%", style = style, color = tint)
            }
        }
    }
}

internal fun formatCompactTokenCount(tokens: Long): String = when {
    tokens >= 1_000_000_000L -> "${formatSharedDecimal(tokens / 1_000_000_000.0)}B"
    tokens >= 10_000_000L -> "${(tokens / 1_000_000.0).roundToLong()}M"
    tokens >= 1_000_000L -> "${formatSharedDecimal(tokens / 1_000_000.0)}M"
    tokens >= 1_000L -> "${formatSharedDecimal(tokens / 1_000.0)}K"
    else -> tokens.toString()
}

fun formatSharedPercent(rate: Double): String =
    "${formatSharedDecimal(rate * 100.0)}%"

internal fun formatSharedDecimal(value: Double): String {
    if (!value.isFinite()) return "-"
    val tenths = (value.coerceAtLeast(0.0) * 10.0).roundToLong()
    return "${tenths / 10L}.${tenths % 10L}"
}
