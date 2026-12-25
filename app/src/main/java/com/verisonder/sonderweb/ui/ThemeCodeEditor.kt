package com.verisonder.sonderweb.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.core.ThemeCode
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.data.ThemeFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The theme as text, with its picture following. The text is only ever read as a list of values
 *  ([ThemeCode]); while something in it is wrong, the theme stays as it was. */
@Composable
internal fun ColumnScope.CodeEditor(ui: UiState, draft: ThemeDraft, shown: ThemeSpec, dark: Boolean, onDark: () -> Unit) {
    val p = LocalPalette.current
    // Undo and another start write the text anew; typing itself doesn't.
    var value by remember(draft) { mutableStateOf(TextFieldValue(draft.rough?.takeIf { it.first == draft.spec }?.second ?: ThemeFile.code(draft.spec), TextRange(0))) }
    var problem by remember(draft) { mutableStateOf<ThemeCode.Problem?>(null) }
    var jumps by remember(draft) { mutableIntStateOf(draft.jumps) }
    // The text as the app wrote it: as long as it's that, the theme isn't touched.
    val written = remember(draft) { arrayOf(ThemeFile.code(draft.spec)) }
    if (jumps != draft.jumps) {
        jumps = draft.jumps
        written[0] = ThemeFile.code(draft.spec)
        value = TextFieldValue(written[0], TextRange(0))
        problem = null
    }

    /** Reads the text now; true if it's a theme. */
    fun read(): Boolean {
        val text = value.text
        if (text == written[0]) return true
        val wrong = ThemeCode.problem(text)
        problem = wrong
        if (wrong != null) return false
        val next = ThemeFile.fromCode(text, draft.spec) ?: return false
        if (next != draft.spec) draft.live(next)
        return true
    }
    LaunchedEffect(value.text) {
        delay(180)
        val text = value.text
        val wrong = withContext(Dispatchers.Default) { ThemeCode.problem(text) }
        problem = wrong
        if (wrong == null && text != written[0]) {
            val next = withContext(Dispatchers.Default) { ThemeFile.fromCode(text, draft.spec) }
            if (next != null && next != draft.spec) draft.live(next)
            // One step for Undo, once you stop typing.
            delay(600)
            draft.settle()
        }
    }
    DisposableEffect(draft) {
        draft.check = {
            read().also { ok ->
                if (ok) draft.settle() else problem?.let { w -> com.verisonder.sonderweb.browser.Browser.host?.toast("Line ${lineOf(value.text, w.from)} needs fixing first") }
            }
        }
        onDispose {
            // Unfinished code is still there when you come back from another level.
            if (read()) draft.settle()
            draft.rough = if (problem != null) draft.spec to value.text else null
            draft.check = null
        }
    }

    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Box(Modifier.fillMaxWidth().height(if (typing) 120.dp else 210.dp)) {
        WidePicture(ui, shown, dark, Modifier.fillMaxSize().padding(horizontal = 16.dp))
        if (draft.spec.other != null) DarkButton(dark, Modifier.align(Alignment.TopEnd).padding(end = 12.dp), onDark)
    }
    Spacer(Modifier.height(12.dp))

    val style = TextStyle(fontFamily = FontFamily.Monospace, color = p.text, fontSize = 13.5.sp, lineHeight = 22.sp)
    val lines = remember(value.text) { value.text.count { it == '\n' } + 1 }
    val wrong = problem
    val inks = remember(p, wrong) { CodeInks(p, wrong) }
    Row(
        Modifier
            .weight(1f)
            .padding(horizontal = 14.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (p.dark) Color(0xFF161719) else p.card)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
    ) {
        Text(
            remember(lines) { (1..lines).joinToString("\n") },
            style = style.copy(color = p.faint.copy(alpha = 0.7f), textAlign = TextAlign.End),
            modifier = Modifier.width(38.dp).padding(end = 8.dp),
        )
        Box(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            BasicTextField(
                value = value,
                onValueChange = { value = tidy(value, it) },
                textStyle = style,
                cursorBrush = SolidColor(p.accent),
                visualTransformation = inks,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii),
                modifier = Modifier.widthIn(min = 300.dp).padding(end = 40.dp),
            )
        }
    }

    AnimatedVisibility(wrong != null) {
        // Kept while it closes.
        val last = remember { arrayOfNulls<ThemeCode.Problem>(1) }.also { if (wrong != null) it[0] = wrong }[0] ?: return@AnimatedVisibility
        Row(
            Modifier
                .padding(start = 14.dp, end = 14.dp, top = 10.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(p.danger.copy(alpha = if (p.dark) 0.2f else 0.12f))
                // The words take you to the place.
                .clickable { value = value.copy(selection = TextRange(last.from.coerceAtMost(value.text.length), last.to.coerceAtMost(value.text.length))) }
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.ErrorOutline, null, tint = p.danger, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text("Line ${lineOf(value.text, last.from)}: ${last.message}", color = p.text, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
            last.fix?.let { fix ->
                Text(
                    fix.label,
                    color = p.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.widthIn(max = 150.dp).clip(RoundedCornerShape(12.dp)).clickable {
                        // (Typed on since: the next check finds it again.)
                        if (problem === last && fix.to <= value.text.length) {
                            value = TextFieldValue(value.text.replaceRange(fix.from, fix.to, fix.text), TextRange(fix.from + fix.text.length))
                        }
                    }.padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
        }
    }

    // What fits where the cursor is, one tap away.
    val hints = remember(value.text, value.selection) { if (value.selection.collapsed) ThemeCode.hints(value.text, value.selection.start) else emptyList() }
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .height(62.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hints.isEmpty()) {
            Text("Tap a value to see what fits there", color = p.faint, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
        }
        hints.forEach { h ->
            Box(
                Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.field)
                    .clickable { value = TextFieldValue(value.text.replaceRange(h.from, h.to, h.text), TextRange(h.cursor)) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text(h.label, color = p.text, fontSize = 13.sp, fontFamily = FontFamily.Monospace, maxLines = 1) }
        }
    }
}

private fun lineOf(text: String, at: Int): Int = text.take(at.coerceIn(0, text.length)).count { it == '\n' } + 1

/** A new line starts as far in as the one before it, further after an opening bracket. */
private fun tidy(before: TextFieldValue, after: TextFieldValue): TextFieldValue {
    val at = after.selection.start
    // Far more than any theme: the rest of what was pasted isn't taken.
    if (after.text.length > ThemeCode.MAX_CHARS + 1) return after.copy(text = after.text.take(ThemeCode.MAX_CHARS + 1), selection = TextRange(minOf(at, ThemeCode.MAX_CHARS)))
    if (after.text.length != before.text.length + 1 || at < 1 || after.text[at - 1] != '\n') return after
    val line = after.text.substring(0, at - 1).substringAfterLast('\n')
    val open = line.trimEnd().lastOrNull().let { it == '{' || it == '[' }
    val space = line.takeWhile { it == ' ' } + if (open) "  " else ""
    if (space.isEmpty()) return after
    return after.copy(text = after.text.substring(0, at) + space + after.text.substring(at), selection = TextRange(at + space.length))
}

/** The colours of the code, and a line under what's wrong. */
private class CodeInks(p: Palette, private val problem: ThemeCode.Problem?) : VisualTransformation {
    private val name = SpanStyle(color = if (p.dark) Color(0xFF8AB4F8) else Color(0xFF1A5FC2))
    private val text = SpanStyle(color = if (p.dark) Color(0xFFA8DAA0) else Color(0xFF1E7B34))
    private val number = SpanStyle(color = if (p.dark) Color(0xFFF6B26B) else Color(0xFFB4540A))
    private val bad = SpanStyle(background = p.danger.copy(alpha = 0.25f), textDecoration = TextDecoration.Underline)

    override fun filter(text: AnnotatedString): TransformedText {
        val code = text.text
        val colored = buildAnnotatedString {
            append(code)
            ThemeCode.inks(code).forEach { (from, to, ink) ->
                addStyle(if (ink == ThemeCode.Ink.NAME) name else if (ink == ThemeCode.Ink.TEXT) this@CodeInks.text else number, from, to)
            }
            if (problem != null && problem.from < code.length) addStyle(bad, problem.from, problem.to.coerceIn(problem.from + 1, code.length))
        }
        return TransformedText(colored, OffsetMapping.Identity)
    }
}
