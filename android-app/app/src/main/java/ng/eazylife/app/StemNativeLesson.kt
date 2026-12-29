package ng.eazylife.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Reusable native lesson template. A lesson is described with NativeLessonContent (plain data)
 * plus an optional interactive "experiment" composable. NativeLessonScreen draws every section.
 * New lessons only need a content object and, if they have one, an experiment composable.
 */

internal data class LessonConcept(val title: String, val paragraphs: List<String>)
internal data class LessonTerm(val term: String, val meaning: String)
internal data class LessonWire(val from: String, val to: String)
internal data class LessonTrouble(val title: String, val body: String)
internal data class LessonQuiz(
    val heading: String,
    val intro: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val correctFeedback: String,
    val wrongFeedback: String
)

internal data class NativeLessonContent(
    val moduleLabel: String,
    val title: String,
    val timeText: String,
    val learnHeading: String,
    val learnIntro: String,
    val concepts: List<LessonConcept>,
    val callout: String? = null,
    val glossary: List<LessonTerm> = emptyList(),
    val experimentHeading: String = "",
    val experimentIntro: String = "",
    val modelCaveat: String = "",
    val experimentPrompts: List<String> = emptyList(),
    val buildHeading: String = "",
    val buildIntro: String = "",
    val components: List<String> = emptyList(),
    val safetyNote: String? = null,
    val wiring: List<LessonWire> = emptyList(),
    val wiringNote: String? = null,
    val code: String? = null,
    val codeNote: String? = null,
    val observations: List<String> = emptyList(),
    val troubleshooting: List<LessonTrouble> = emptyList(),
    val quiz: LessonQuiz? = null
)

@Composable
internal fun NativeLessonScreen(
    padding: PaddingValues,
    content: NativeLessonContent,
    onBack: () -> Unit,
    backLabel: String = "Lesson library",
    experiment: (@Composable ColumnScope.() -> Unit)? = null
) {
    ToolScaffold(
        padding = padding,
        title = content.title,
        subtitle = "${content.moduleLabel}  •  ${content.timeText}",
        backLabel = backLabel,
        onBack = onBack
    ) {
        // 1. Learn
        ToolCard(content.learnHeading, content.learnIntro) {
            content.concepts.forEachIndexed { i, c ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        (i + 1).toString().padStart(2, '0'),
                        color = Brand.teal, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(c.title, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        c.paragraphs.forEach { Text(it, color = Brand.ink, fontSize = 13.sp, lineHeight = 19.sp) }
                    }
                }
            }
            if (content.callout != null) {
                Text(
                    content.callout,
                    color = Brand.ink, fontSize = 12.sp, lineHeight = 18.sp,
                    modifier = Modifier.fillMaxWidth().background(Brand.pale, RoundedCornerShape(12.dp)).padding(12.dp)
                )
            }
        }

        if (content.glossary.isNotEmpty()) {
            ToolCard("Key terms") {
                content.glossary.forEach { t ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(t.term, color = Brand.teal, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(t.meaning, color = Brand.muted, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
            }
        }

        // Topic-specific native circuit diagram and interactive behavioural simulation.
        val visualModule = content.moduleLabel.filter { it.isDigit() }.toIntOrNull()
        if (visualModule != null && visualModule in 6..29) {
            ToolCard("Circuit diagram & interactive simulation", "Explore the signal path, change an input and observe the model respond.") {
                LessonVisualLab(visualModule)
            }
        }

        // 2. Experiment
        if (experiment != null) {
            ToolCard(content.experimentHeading, content.experimentIntro) {
                experiment()
                if (content.modelCaveat.isNotEmpty()) HintText(content.modelCaveat)
                if (content.experimentPrompts.isNotEmpty()) {
                    Text("Experiment prompts", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    content.experimentPrompts.forEachIndexed { i, p ->
                        Text("${i + 1}. $p", color = Brand.ink, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
            }
        }

        // 3. Build
        if (content.components.isNotEmpty() || content.wiring.isNotEmpty() || content.code != null) {
            ToolCard(content.buildHeading, content.buildIntro) {
                if (content.components.isNotEmpty()) {
                    Text("Components", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    content.components.forEach { Text("•  $it", color = Brand.ink, fontSize = 12.sp, lineHeight = 17.sp) }
                }
                if (content.safetyNote != null) {
                    Text(
                        content.safetyNote,
                        color = Brand.ink, fontSize = 12.sp, lineHeight = 17.sp,
                        modifier = Modifier.fillMaxWidth().background(Brand.note, RoundedCornerShape(12.dp)).padding(12.dp)
                    )
                }
                if (content.wiring.isNotEmpty()) {
                    Text("Wiring connections", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    content.wiring.forEach { w ->
                        Column(
                            Modifier.fillMaxWidth().background(Brand.pale, RoundedCornerShape(10.dp)).padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(w.from, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("→ ${w.to}", color = Brand.teal, fontSize = 12.sp)
                        }
                    }
                    if (content.wiringNote != null) HintText(content.wiringNote)
                }
                if (content.code != null) CodeBlock("Arduino sketch", content.code, content.codeNote)
                if (content.observations.isNotEmpty()) {
                    Text("What you should observe", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    content.observations.forEach { Text("•  $it", color = Brand.ink, fontSize = 12.sp, lineHeight = 17.sp) }
                }
            }
        }

        // 4. Troubleshooting
        if (content.troubleshooting.isNotEmpty()) {
            ToolCard("Troubleshooting guide", "Check the signal path one stage at a time.") {
                content.troubleshooting.forEach { t ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(t.title, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(t.body, color = Brand.muted, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
            }
        }

        // 5. Quiz
        if (content.quiz != null) LessonQuizCard(content.quiz)
    }
}

@Composable
private fun CodeBlock(title: String, code: String, note: String?) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        TextButton(onClick = { clipboard.setText(AnnotatedString(code)); copied = true }) {
            Text(if (copied) "Copied" else "Copy code")
        }
    }
    Text(
        code,
        color = Color(0xFFE6F4F1),
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A2E2B), RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState())
            .padding(12.dp)
    )
    if (note != null) HintText(note)
}

@Composable
private fun LessonQuizCard(quiz: LessonQuiz) {
    var answered by remember { mutableStateOf<Int?>(null) }
    ToolCard(quiz.heading, quiz.intro) {
        Text(quiz.prompt, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        quiz.options.forEachIndexed { i, text ->
            val bg = when {
                answered == null -> Brand.canvas
                i == quiz.correctIndex -> Brand.correct
                i == answered -> Brand.wrong
                else -> Brand.canvas
            }
            Card(
                modifier = Modifier.fillMaxWidth().clickable(enabled = answered == null) { answered = i },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = bg)
            ) {
                Text(text, color = Brand.ink, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
            }
        }
        HintText(
            when (answered) {
                null -> "Choose an answer to check your understanding."
                quiz.correctIndex -> quiz.correctFeedback
                else -> quiz.wrongFeedback
            }
        )
    }
}
