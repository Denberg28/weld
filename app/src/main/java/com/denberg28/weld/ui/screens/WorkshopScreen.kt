package com.denberg28.weld.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.weld.model.PlayerProfile
import com.denberg28.weld.model.ShopCategory
import com.denberg28.weld.model.WorkshopCatalog
import com.denberg28.weld.ui.theme.WeldColors
import com.denberg28.weld.ui.theme.WeldSpacing

// UI — Offline Workshop Gear Store
// Spend Weld Coins earned from drills on custom welding hoods, auto-darkening lenses, and inspection tools.
@Composable
fun WorkshopScreen(
    profile: PlayerProfile,
    statusBanner: String?,
    onBuyOrEquip: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeldColors.BgSteel)
            .padding(WeldSpacing.ScreenPadding)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WeldColors.TextPrimary)
                }
                Column {
                    Text("Workshop Gear", style = MaterialTheme.typography.titleLarge)
                    Text("Earned 100% offline with Weld Coins", fontSize = 12.sp, color = WeldColors.TextSecondary)
                }
            }
            Text(
                text = "${profile.coins} COINS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = WeldColors.CoinGold
            )
        }

        if (statusBanner != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = statusBanner,
                fontSize = 12.sp,
                color = WeldColors.InfoCobalt,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(WeldColors.ElevatedSteel)
                    .padding(8.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(WorkshopCatalog.items, key = { it.id }) { item ->
                val owned = item.id in profile.ownedItemIds
                val equipped = when (item.category) {
                    ShopCategory.HOOD -> profile.equippedHoodId == item.id
                    ShopCategory.LENS -> profile.equippedLensId == item.id
                    ShopCategory.TOOL -> owned
                }
                val canAfford = profile.coins >= item.costCoins

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(WeldSpacing.CardRadius))
                        .background(WeldColors.CardSteel)
                        .border(
                            width = if (equipped) 1.5.dp else 1.dp,
                            color = if (equipped) WeldColors.SafeEmerald else WeldColors.BorderSteel,
                            shape = RoundedCornerShape(WeldSpacing.CardRadius)
                        )
                        .padding(WeldSpacing.CardPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Color swatch preview of the hood/lens/tool
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(item.previewColorHex))
                            .border(2.5.dp, Color(item.accentColorHex), RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.category.label.uppercase(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(item.accentColorHex)
                        )
                        Text(text = item.name, style = MaterialTheme.typography.titleMedium)
                        Text(text = item.description, fontSize = 12.sp, color = WeldColors.TextSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    when {
                        equipped -> {
                            Text(
                                text = if (item.category == ShopCategory.TOOL) "ACTIVE" else "EQUIPPED",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = WeldColors.SafeEmerald
                            )
                        }
                        owned -> {
                            OutlinedButton(onClick = { onBuyOrEquip(item.id) }) {
                                Text("Equip", color = WeldColors.TextPrimary, fontSize = 12.sp)
                            }
                        }
                        else -> {
                            Button(
                                onClick = { onBuyOrEquip(item.id) },
                                enabled = canAfford,
                                colors = ButtonDefaults.buttonColors(containerColor = WeldColors.CoinGold)
                            ) {
                                Text(
                                    text = "${item.costCoins}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1C1400),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
