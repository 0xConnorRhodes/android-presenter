package com.connor.presenter.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.connor.presenter.data.ConnState
import com.connor.presenter.data.DeckState

/**
 * The live deck controls: slide indicator, speaker-notes panel, and the
 * prev/next + secondary buttons. Stateless - driven by [state]/[conn] and
 * forwards every command via [onCmd] (e.g. "next", "prev", "goto", ...).
 */
@Composable
fun Controls(
    state: DeckState?,
    conn: ConnState,
    onCmd: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        val slideLabel = if (state != null && state.total > 0) {
            "${state.h + 1} / ${state.total}"
        } else if (state != null) {
            "slide ${state.h + 1}" + (if (state.v > 0) ".${state.v + 1}" else "")
        } else "-"
        Text(slideLabel, style = MaterialTheme.typography.headlineSmall)
        if (state?.paused == true) {
            Text("(paused)", color = MaterialTheme.colorScheme.secondary)
        }
        Spacer(Modifier.height(12.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                val notes = state?.notes.orEmpty()
                if (notes.isEmpty()) {
                    Text(
                        if (conn == ConnState.CONNECTED) "No speaker notes for this slide."
                        else "Connecting to the presentation…",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            "Speaker notes",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(notes, fontSize = 17.sp, lineHeight = 24.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ControlButton("Previous", { onCmd("prev") }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null)
            }
            ControlButton("Next", { onCmd("next") }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
            }
        }
        Spacer(Modifier.height(12.dp))
        val paused = state?.paused == true
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // togglePause flips state on the display; relabel as Resume while
            // paused so the same button doubles as the resume control.
            MiniButton(
                label = if (paused) "Resume" else "Pause",
                icon = if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                onClick = { onCmd("togglePause") },
            )
            MiniButton("Up", Icons.Default.KeyboardArrowUp) { onCmd("up") }
            MiniButton("Down", Icons.Default.KeyboardArrowDown) { onCmd("down") }
            MiniButton("Overview", Icons.Default.PlayArrow) { onCmd("toggleOverview") }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ControlButton(
    label: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    // Weight applies to THIS Column - the direct child of the Row - so the
    // two primary buttons split the row width evenly. (Previously the weight
    // was passed down to the Button, a grandchild, where RowScope.weight is
    // ignored and the buttons collapsed.)
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val container by animateColorAsState(
        if (pressed) cs.primary else cs.primaryContainer,
        label = "controlContainer",
    )
    Column(
        Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(
            onClick = onClick,
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().height(72.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = if (pressed) cs.onPrimary else cs.onPrimaryContainer,
            ),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { icon() }
        }
        Spacer(Modifier.size(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.MiniButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Full square press target (fills the column width) so any tap inside
    // the cell registers - unlike a bare 48dp IconButton where the column
    // around the icon was dead space.
    val bg by animateColorAsState(
        if (pressed) cs.secondary else cs.surfaceVariant,
        label = "miniBg",
    )
    val fg by animateColorAsState(
        if (pressed) cs.onSecondary else cs.onSurfaceVariant,
        label = "miniFg",
    )
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            interactionSource = interaction,
            shape = RoundedCornerShape(16.dp),
            color = bg,
            contentColor = fg,
            modifier = Modifier.fillMaxWidth().height(72.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(32.dp))
            }
        }
        Spacer(Modifier.size(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
