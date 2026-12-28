package com.denberg28.weld.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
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
import com.denberg28.weld.model.SavedCoupon
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing

// UI — Saved Weld Coupon Rack (Offline History)
// Reopen any past weld to inspect defects and slice its macro-etch cross-section again.
@Composable
fun CouponsScreen(
    coupons: List<SavedCoupon>,
    onInspectCoupon: (SavedCoupon) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .padding(WeldSpacing.ScreenPadding)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WeldColors.TextPrimary)
            }
            Column {
                Text("Saved Coupon Rack", style = MaterialTheme.typography.titleLarge)
                Text("Tap any coupon to cut and re-inspect offline", fontSize = 12.sp, color = WeldColors.TextSecondary)
            }
        }

        Spacer(Modifier.height(10.dp))

        if (coupons.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                    .background(WeldColors.CardSteel)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No saved coupons yet.", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Complete your first weld in Career or Free Practice to fill your rack.",
                    fontSize = 12.sp,
                    color = WeldColors.TextSecondary
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(coupons, key = { it.id }) { coupon ->
                    val passColor = if (coupon.report.passed) WeldColors.SafeEmerald else WeldColors.DefectCrimson
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                            .background(WeldColors.CardSteel)
                            .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(WeldSpacing.CardRadius))
                            .clickable { onInspectCoupon(coupon) }
                            .padding(WeldSpacing.CardPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${coupon.jointType.shortTitle} • ${coupon.thickness.shortCode} • ${coupon.position.code}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = WeldColors.ArcOrange
                            )
                            Text(text = coupon.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Grade ${coupon.report.letterGrade} (${coupon.report.score}%) • ${coupon.report.standard.shortLabel} • ${coupon.report.defects.size} findings",
                                fontSize = 12.sp,
                                color = passColor
                            )
                        }
                        IconButton(onClick = { onDeleteCoupon(coupon.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete coupon", tint = WeldColors.TextMuted)
                        }
                    }
                }
            }
        }
    }
}
