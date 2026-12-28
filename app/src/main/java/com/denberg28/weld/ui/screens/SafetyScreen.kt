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

// UI — Real-World Welding Safety & Training Disclaimer Screen
// Safety invariant: Keep this guidance clear and accessible for learners transitioning to shop equipment.
@Composable
fun SafetyScreen(
    acknowledged: Boolean,
    onAcknowledge: () -> Unit,
    onBack: () -> Unit
) {
    val safetyChecks = listOf(
        "Eye & Face Protection" to "Always wear an ANSI Z87.1 auto-darkening welding helmet (Shade 10–13 for MIG) with safety glasses underneath to prevent arc eye (UV/IR flash burn) and grinding injuries.",
        "Skin & Fire-Resistant PPE" to "Wear dry leather MIG welding gloves, flame-resistant (FR) cotton or leather jacket, cuffed-free pants, and leather boots. Never wear synthetic polyester/nylon that can melt.",
        "Fumes & Ventilation" to "Keep your head out of the fume plume. Use local exhaust ventilation and an appropriate respirator, especially near galvanized, painted, or stainless steels.",
        "Fire Watch & Work Area" to "Clear combustibles within 35 ft (11 m), keep a Class ABC fire extinguisher reachable, and maintain a fire watch after hot work.",
        "Electrical & Cylinder Safety" to "Inspect leads and ground clamps before striking an arc. Stay dry to avoid electric shock. Chain shielding-gas cylinders upright and close the valve when finished.",
        "Simulator Limitation" to "Weld is an offline practice aid with a simplified physics model. It is not affiliated with AWS or ISO, does not certify welders, and never replaces qualified instruction or your shop WPS."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .verticalScroll(rememberScrollState())
            .padding(WeldSpacing.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(WeldSpacing.SectionGap)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WeldColors.TextPrimary)
            }
            Column {
                Text("Real-World Welding Safety", style = MaterialTheme.typography.titleLarge)
                Text("Essential habits before touching a live MIG torch", fontSize = 12.sp, color = WeldColors.TextSecondary)
            }
        }

        safetyChecks.forEach { (title, body) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                    .background(WeldColors.CardSteel)
                    .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(WeldSpacing.CardRadius))
                    .padding(WeldSpacing.CardPadding)
            ) {
                Text(
                    text = title.uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = WeldColors.ArcOrange
                )
                Spacer(Modifier.height(4.dp))
                Text(text = body, style = MaterialTheme.typography.bodyMedium, color = WeldColors.TextPrimary)
            }
        }

        Button(
            onClick = {
                onAcknowledge()
                onBack()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (acknowledged) WeldColors.SafeEmerald else WeldColors.ArcOrange
            )
        ) {
            Text(
                text = if (acknowledged) "Safety Checklist Reviewed — Return" else "I Understand Shop Safety Rules",
                fontWeight = FontWeight.Bold
            )
        }
    }
}
