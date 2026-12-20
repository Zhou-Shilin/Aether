package com.zhousl.aether.ui

import android.app.Application
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "en-w320dp-h640dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ConversationSessionStatsLayoutTest {
    @Test
    fun narrowScreenAndLargeTextKeepAllStatisticsVisible() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            val activity = controller.get()
            val view = ComposeView(activity)
            activity.setContentView(view)
            view.setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                    MaterialTheme {
                        ConversationSessionStatsRow(
                            ConversationSessionStats(1, 6, 104.5, 694_200, 0.649, 100),
                        )
                    }
                }
            }
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
            view.measure(
                View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(640, View.MeasureSpec.AT_MOST),
            )
            view.layout(0, 0, view.measuredWidth, view.measuredHeight)
            val root = (view.getChildAt(0) as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode
            val texts = mutableListOf<String>()
            fun checkNode(node: SemanticsNode) {
                node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.let { getLayout ->
                    val layouts = mutableListOf<TextLayoutResult>()
                    assertTrue(getLayout(layouts))
                    for (layout in layouts) {
                        val text = layout.layoutInput.text.text
                        texts += text
                        // Compose can measure a paragraph at the entire available width even
                        // when its glyphs occupy a much narrower box. Check the rendered lines.
                        val bounds = node.boundsInRoot
                        assertTrue(text, bounds.left >= 0f && bounds.right <= 320f)
                        assertTrue(text, bounds.height >= layout.size.height)
                        assertEquals(text, text.length, layout.getLineEnd(layout.lineCount - 1))
                        for (line in 0 until layout.lineCount) {
                            assertTrue(text, layout.getLineLeft(line) >= 0f)
                            assertTrue(text, layout.getLineRight(line) <= bounds.width + 1f)
                        }
                    }
                }
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.let { texts.addAll(it) }
                node.children.forEach(::checkNode)
            }
            checkNode(root)
            assertTrue(texts.toString(), texts.any { "104.5 tok/s" in it })
            assertTrue(texts.toString(), texts.any { "694.2K" in it && "64.9%" in it })
            assertTrue(texts.toString(), "100%" in texts)
            assertTrue(texts.toString(), "100% full context" in texts)
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
