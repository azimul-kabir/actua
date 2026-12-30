package com.azimulkabir.actua

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import java.io.File

/** Temporary, never merged: lists every text on screen and whether it is cut off. */
object TextCheck {
    fun scan(): String = buildString {
        WindowInspector.getGlobalWindowViews().forEach { window ->
            roots(window).forEach { root ->
                root.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false).forEach { node ->
                    val out = mutableListOf<TextLayoutResult>()
                    node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
                    out.forEach { r ->
                        val dots = (0 until r.lineCount).any(r::isLineEllipsized)
                        val flags = listOfNotNull(
                            "dots".takeIf { dots }, "width".takeIf { r.didOverflowWidth }, "height".takeIf { r.didOverflowHeight },
                        ).joinToString("+").ifEmpty { "ok" }
                        val b = node.boundsInWindow
                        append(flags).append('\t').append(r.lineCount).append('\t')
                            .append("${b.left.toInt()},${b.top.toInt()},${b.right.toInt()},${b.bottom.toInt()}").append('\t')
                            .append("${r.size.width}x${r.size.height}").append('\t')
                            .append(r.layoutInput.text.text.replace('\n', ' ').replace('\t', ' ')).append('\n')
                    }
                }
            }
        }
    }

    private fun roots(view: View): List<RootForTest> =
        (if (view is RootForTest) listOf(view) else emptyList()) +
            if (view is ViewGroup) (0 until view.childCount).flatMap { roots(view.getChildAt(it)) } else emptyList()

    fun start(dir: File) {
        val handler = Handler(Looper.getMainLooper())
        handler.post(object : Runnable {
            override fun run() {
                runCatching { File(dir, "text-check.txt").writeText(scan()) }
                handler.postDelayed(this, 700)
            }
        })
    }
}
