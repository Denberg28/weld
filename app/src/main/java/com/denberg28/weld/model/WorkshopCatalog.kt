package com.denberg28.weld.model

// Progression — Offline Workshop Store catalog
// All items are earned purely with in-game Weld Coins (zero real-money purchases).
object WorkshopCatalog {

    val items: List<WorkshopItem> = listOf(
        // Welding Hoods — customize the welding booth visor bezel & trim
        WorkshopItem(
            id = "hood_classic",
            category = ShopCategory.HOOD,
            name = "Matte Black Hood",
            description = "Default shop hood.",
            costCoins = 0,
            previewColorHex = 0xFF1F2630,
            accentColorHex = 0xFFFF8A1F
        ),
        WorkshopItem(
            id = "hood_worn_steel",
            category = ShopCategory.HOOD,
            name = "Worn Steel Hood",
            description = "Brushed gunmetal trim.",
            costCoins = 120,
            previewColorHex = 0xFF343D48,
            accentColorHex = 0xFFE5A93B
        ),
        WorkshopItem(
            id = "hood_highvis_gold",
            category = ShopCategory.HOOD,
            name = "Pipeline Amber",
            description = "High-vis amber trim.",
            costCoins = 220,
            previewColorHex = 0xFF472C12,
            accentColorHex = 0xFFFFB703
        ),
        WorkshopItem(
            id = "hood_carbon_pro",
            category = ShopCategory.HOOD,
            name = "Carbon Pro Hood",
            description = "Carbon shell with blue trim.",
            costCoins = 360,
            previewColorHex = 0xFF161D2B,
            accentColorHex = 0xFF38BDF8
        ),

        // Auto-Darkening Lenses — changes the actual live viewing filter tint while welding
        WorkshopItem(
            id = "lens_green",
            category = ShopCategory.LENS,
            name = "Classic Green Lens",
            description = "Standard green shade filter.",
            costCoins = 0,
            previewColorHex = 0xFF0A2A1E,
            accentColorHex = 0xFF4ADE80
        ),
        WorkshopItem(
            id = "lens_true_color",
            category = ShopCategory.LENS,
            name = "True-Color Blue",
            description = "Clear blue arc filter tint.",
            costCoins = 180,
            previewColorHex = 0xFF0B1F33,
            accentColorHex = 0xFF60A5FA
        ),
        WorkshopItem(
            id = "lens_gold_dichroic",
            category = ShopCategory.LENS,
            name = "Gold Dichroic",
            description = "Warm gold contrast filter.",
            costCoins = 300,
            previewColorHex = 0xFF2B200B,
            accentColorHex = 0xFFFACC15
        ),

        // Shop Tools — unlock extra training overlays during practice & inspection
        WorkshopItem(
            id = "tool_fillet_gauge",
            category = ShopCategory.TOOL,
            name = "Fillet Gauge",
            description = "Shows leg & throat guide lines in Cross-Section.",
            costCoins = 150,
            previewColorHex = 0xFF243447,
            accentColorHex = 0xFF2DD4BF
        ),
        WorkshopItem(
            id = "tool_seam_laser",
            category = ShopCategory.TOOL,
            name = "Seam Laser Guide",
            description = "Projects a centerline guide on the coupon.",
            costCoins = 200,
            previewColorHex = 0xFF3B1B24,
            accentColorHex = 0xFFF43F5E
        )
    )

    fun byId(id: String): WorkshopItem? = items.firstOrNull { it.id == id }
}
