package com.citg.welcome.ui.screens.warning

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.tv.material3.Text
import com.citg.welcome.ui.theme.CitgColors
import com.citg.welcome.ui.theme.CitgType

/** One staff warning: its label ("NETWORK WARNING") and what is wrong. */
data class StaffWarning(val label: String, val text: String)

/**
 * The whole TV goes black with the staff warnings in the middle (the head
 * dev's rule): no guest screen and no buttons until the problem is fixed.
 * Nothing here takes focus, so the remote does nothing. It goes away by
 * itself once the box no longer reports the problem. English only: it is
 * for IT, not the guest.
 */
@Composable
fun StaffWarningScreen(warnings: List<StaffWarning>) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .padding(horizontal = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(40.dp),
        ) {
            warnings.forEach { warning ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = warning.label,
                        style = CitgType.PanelEyebrow.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = WarningRed,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = warning.text,
                        style = CitgType.PanelTitle.copy(fontSize = 34.sp, lineHeight = 44.sp),
                        color = CitgColors.Text,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Text(
                text = "This screen goes away by itself once the problem is fixed.",
                style = CitgType.InfoSubtitle,
                color = CitgColors.TextHint,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Pure red: the label must stand out at once from across the room. */
private val WarningRed = Color(0xFFFF0000)
