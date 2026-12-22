package com.example.ui

import com.example.data.AppLanguage
import com.example.data.FarmStrings

enum class PurchaseArea(val storageKey: String) {
    FARMING("Farming"),
    VEHICLE("Vehicle"),
    GENERAL("General");

    fun label(strings: FarmStrings): String = when (this) {
        FARMING -> strings.areaFarming
        VEHICLE -> strings.areaVehicle
        GENERAL -> strings.areaGeneral
    }
}

data class PurchaseSubCategory(
    val area: PurchaseArea,
    val en: String,
    val ml: String
) {
    val storageCategory: String get() = "${area.storageKey} • $en"
    fun label(language: AppLanguage): String = if (language == AppLanguage.MALAYALAM) ml else en
}

val purchaseCatalog: List<PurchaseSubCategory> = listOf(
    // Farming & Fertilizer
    PurchaseSubCategory(PurchaseArea.FARMING, "Fertilizer", "വളം"),
    PurchaseSubCategory(PurchaseArea.FARMING, "Organic Manure", "ജൈവവളം"),
    PurchaseSubCategory(PurchaseArea.FARMING, "Pesticide / Fungicide", "കീടനാശിനി"),
    PurchaseSubCategory(PurchaseArea.FARMING, "Seeds / Saplings", "വിത്ത് / തൈകൾ"),
    PurchaseSubCategory(PurchaseArea.FARMING, "Irrigation / Drip", "ജലസേചനം"),
    PurchaseSubCategory(PurchaseArea.FARMING, "Propping / Rope", "കയർ / താങ്ങ്"),
    PurchaseSubCategory(PurchaseArea.FARMING, "Other Farming", "മറ്റ് കൃഷി സാധനങ്ങൾ"),

    // Vehicle / Pickup related
    PurchaseSubCategory(PurchaseArea.VEHICLE, "Engine Oil", "എഞ്ചിൻ ഓയിൽ"),
    PurchaseSubCategory(PurchaseArea.VEHICLE, "Diesel / Petrol", "ഇന്ധനം"),
    PurchaseSubCategory(PurchaseArea.VEHICLE, "Tyres & Tube", "ടയർ / ട്യൂബ്"),
    PurchaseSubCategory(PurchaseArea.VEHICLE, "Spare Parts", "സ്പെയർ പാർട്സ്"),
    PurchaseSubCategory(PurchaseArea.VEHICLE, "Battery & Electrical", "ബാറ്ററി / ഇലക്ട്രിക്കൽ"),
    PurchaseSubCategory(PurchaseArea.VEHICLE, "Coolant & Fluids", "കൂളന്റ് / ഓയിൽ"),
    PurchaseSubCategory(PurchaseArea.VEHICLE, "Service Kit", "സർവീസ് കിറ്റ്"),
    PurchaseSubCategory(PurchaseArea.VEHICLE, "Other Vehicle", "മറ്റ് വാഹന സാധനങ്ങൾ"),

    // General / Farm Operations
    PurchaseSubCategory(PurchaseArea.GENERAL, "Tools & Hardware", "പണിയായുധങ്ങൾ"),
    PurchaseSubCategory(PurchaseArea.GENERAL, "Packing / Crates", "പാക്കിംഗ് / ക്രേറ്റ്"),
    PurchaseSubCategory(PurchaseArea.GENERAL, "Safety Gear", "സുരക്ഷാ സാമഗ്രികൾ"),
    PurchaseSubCategory(PurchaseArea.GENERAL, "Electricity / Water", "വൈദ്യുതി / വെള്ളം"),
    PurchaseSubCategory(PurchaseArea.GENERAL, "Other Item", "മറ്റ് സാധനങ്ങൾ")
)

fun subCategoriesFor(area: PurchaseArea): List<PurchaseSubCategory> =
    purchaseCatalog.filter { it.area == area }

fun parsePurchaseArea(categoryRaw: String): PurchaseArea? {
    val clean = categoryRaw.trim()
    val lower = clean.lowercase()
    return when {
        lower.startsWith("farming") ||
            lower.contains("fertiliz") ||
            lower.contains("manure") ||
            lower.contains("pesticid") ||
            lower.contains("seed") ||
            lower.contains("sapling") ||
            lower.contains("drip") ||
            lower.contains("irrigat") -> PurchaseArea.FARMING

        lower.startsWith("vehicle") ||
            lower.contains("engine oil") ||
            lower.contains("diesel") ||
            lower.contains("petrol") ||
            lower.contains("fuel") ||
            lower.contains("tyre") ||
            lower.contains("tire") ||
            lower.contains("spare") ||
            lower.contains("coolant") ||
            lower.contains("battery") ||
            lower.contains("pickup") -> PurchaseArea.VEHICLE

        lower.startsWith("general") ||
            lower.contains("tool") ||
            lower.contains("packing") ||
            lower.contains("crate") ||
            lower.contains("safety") -> PurchaseArea.GENERAL

        else -> null
    }
}

fun parseSubCategoryFromStorage(categoryRaw: String): String {
    val parts = categoryRaw.split("•", limit = 2)
    return if (parts.size == 2) parts[1].trim() else categoryRaw.trim()
}

fun localizedCategoryDisplay(categoryRaw: String, language: AppLanguage): String {
    val match = purchaseCatalog.firstOrNull {
        it.storageCategory.equals(categoryRaw.trim(), ignoreCase = true)
    }
    return if (match != null) {
        val areaLabel = when (match.area) {
            PurchaseArea.FARMING -> if (language == AppLanguage.MALAYALAM) "കൃഷി" else "Farming"
            PurchaseArea.VEHICLE -> if (language == AppLanguage.MALAYALAM) "വാഹനം" else "Vehicle"
            PurchaseArea.GENERAL -> if (language == AppLanguage.MALAYALAM) "പൊതുവായത്" else "General"
        }
        "$areaLabel • ${match.label(language)}"
    } else {
        categoryRaw
    }
}

fun findSubCategoryMatch(categoryRaw: String): PurchaseSubCategory? {
    val exact = purchaseCatalog.firstOrNull {
        it.storageCategory.equals(categoryRaw.trim(), ignoreCase = true)
    }
    if (exact != null) return exact
    val sub = parseSubCategoryFromStorage(categoryRaw)
    return purchaseCatalog.firstOrNull { it.en.equals(sub, ignoreCase = true) }
}
