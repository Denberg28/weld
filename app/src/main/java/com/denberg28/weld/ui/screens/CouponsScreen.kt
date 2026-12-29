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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.model.SavedCoupon
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing

// UI — Simplified Saved Coupons List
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
            Text("Saved Coupons", style = MaterialTheme.typography.titleLarge)
        }

        Spacer(Modifier.height(8.dp))

        if (coupons.isEmpty()) {
            Text(
                text = "No saved welds yet.",
                fontSize = 13.sp,
                color = WeldColors.TextSecondary,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                items(coupons, key = { it.id }) { coupon ->
                    val passColor = if (coupon.report.passed) WeldColors.SafeEmerald else WeldColors.DefectCrimson
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(WeldColors.CardSteel)
                            .border(1.dp, WeldColors.BorderSteel, RoundedCornerShape(12.dp))
                            .clickable { onInspectCoupon(coupon) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(coupon.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${coupon.report.letterGrade} (${coupon.report.score}%) • ${coupon.jointType.shortTitle} ${coupon.thickness.shortCode}",
                                fontSize = 12.sp,
                                color = passColor
                            )
                        }
                        IconButton(onClick = { onDeleteCoupon(coupon.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = WeldColors.TextMuted)
                        }
                    }
                }
            }
        }
    }
}
