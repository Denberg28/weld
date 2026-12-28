package com.denberg28.weld.model

// Progression — Offline Workshop Store catalog
// All items are earned purely with in-game Weld Coins (zero real-money purchases).
object WorkshopCatalog {

    val items: List<WorkshopItem> = listOf(
        // Welding Hoods — customize the welding booth visor bezel & trim
        WorkshopItem(
            id = "hood_classic",
            category = ShopCategory.HOOD,
            name = "Shop Matte Black",
            description = "Standard industrial thermoplastic hood included with your locker.",
            costCoins = 0,
            previewColorHex = 0xFF1F2630,
            accentColorHex = 0xFFFF8A1F
        ),
        WorkshopItem(
            id = "hood_worn_steel",
            category = ShopCategory.HOOD,
            name = "Worn Shop Steel",
            description = "Brushed gunmetal shell with heat-patina trim from years on the bench.",
            costCoins = 120,
            previewColorHex = 0xFF343D48,
            accentColorHex = 0xFFE5A93B
        ),
        WorkshopItem(
            id = "hood_highvis_gold",
            category = ShopCategory.HOOD,
            name = "Pipeline Amber",
            description = "High-visibility amber safety shell built for structural job sites.",
            costCoins = 220,
            previewColorHex = 0xFF472C12,
            accentColorHex = 0xFFFFB703
        ),
        WorkshopItem(
            id = "hood_carbon_pro",
            category = ShopCategory.HOOD,
            name = "Carbon Fiber Pro",
            description = "Ultra-lightweight carbon composite hood with cobalt telemetry trim.",
            costCoins = 360,
            previewColorHex = 0xFF161D2B,
            accentColorHex = 0xFF38BDF8
        ),

        // Auto-Darkening Lenses — changes the actual live viewing filter tint while welding
        WorkshopItem(
            id = "lens_green",
            category = ShopCategory.LENS,
            name = "Classic Green Shade",
            description = "Traditional emerald-green auto-darkening filter tint.",
            costCoins = 0,
            previewColorHex = 0xFF0A2A1E,
            accentColorHex = 0xFF4ADE80
        ),
        WorkshopItem(
            id = "lens_true_color",
            category = ShopCategory.LENS,
            name = "True-Color Clear Blue",
            description = "High-clarity optical filter that makes puddle edges and joint seams pop.",
            costCoins = 180,
            previewColorHex = 0xFF0B1F33,
            accentColorHex = 0xFF60A5FA
        ),
        WorkshopItem(
            id = "lens_gold_dichroic",
            category = ShopCategory.LENS,
            name = "Gold Dichroic Pro",
            description = "Warm gold-coat filter prized by pipe welders for crisp puddle contrast.",
            costCoins = 300,
            previewColorHex = 0xFF2B200B,
            accentColorHex = 0xFFFACC15
        ),

        // Shop Tools — unlock extra training overlays during practice & inspection
        WorkshopItem(
            id = "tool_fillet_gauge",
            category = ShopCategory.TOOL,
            name = "Fillet Gauge Overlay",
            description = "Displays ideal leg-length and throat reference lines in the Cross-Section Cutter.",
            costCoins = 150,
            previewColorHex = 0xFF243447,
            accentColorHex = 0xFF2DD4BF
        ),
        WorkshopItem(
            id = "tool_seam_laser",
            category = ShopCategory.TOOL,
            name = "Root Laser Guide",
            description = "Projects a subtle precision centerline guide during coaching-enabled drills.",
            costCoins = 200,
            previewColorHex = 0xFF3B1B24,
            accentColorHex = 0xFFF43F5E
        )
    )

    fun byId(id: String): WorkshopItem? = items.firstOrNull { it.id == id }
}
