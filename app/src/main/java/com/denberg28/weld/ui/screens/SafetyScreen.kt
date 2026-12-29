package com.denberg28.weld.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing

// UI — Concise Real-World Welding Safety & Non-Certification Disclaimer
@Composable
fun SafetyScreen(
    acknowledged: Boolean,
    onAcknowledge: () -> Unit,
    onBack: () -> Unit
) {
    val rules = listOf(
        "Eyes & Face" to "Wear an ANSI Z87.1 auto-darkening helmet (Shade 10–13) plus safety glasses underneath.",
        "Gloves & Clothing" to "Wear dry leather gloves, FR cotton/leather jacket, and boots. No synthetic fabrics.",
        "Fumes" to "Stay out of the fume plume and use exhaust ventilation or an appropriate respirator.",
        "Fire & Shock" to "Clear combustibles, keep a fire extinguisher nearby, stay dry, and inspect leads, stinger, and ground clamp before striking an arc.",
        "Practice Only" to "Weld is a simplified simulator — not AWS/ISO certification and not a substitute for real instruction or a WPS."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .verticalScroll(rememberScrollState())
            .padding(WeldSpacing.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WeldColors.TextPrimary)
            }
            Text("Welding Safety", style = MaterialTheme.typography.titleLarge)
        }

        rules.forEach { (title, body) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WeldColors.CardSteel)
                    .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = title.uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = WeldColors.ArcOrange
                )
                Spacer(Modifier.height(3.dp))
                Text(text = body, fontSize = 13.sp, color = WeldColors.TextPrimary)
            }
        }

        Button(
            onClick = {
                onAcknowledge()
                onBack()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (acknowledged) WeldColors.SafeEmerald else WeldColors.ArcOrange
            )
        ) {
            Text(if (acknowledged) "Done" else "I Understand", fontWeight = FontWeight.Bold)
        }
    }
}
