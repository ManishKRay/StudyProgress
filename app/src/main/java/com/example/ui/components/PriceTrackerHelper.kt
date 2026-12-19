package com.example.ui.components

import com.example.data.model.PriceEntry
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

data class StorePreset(
    val name: String,
    val isOnline: Boolean
)

data class ItemPriceSummary(
    val key: String,
    val itemName: String,
    val brand: String,
    val packSize: String,
    val category: String,
    val latestEntry: PriceEntry,
    val cheapestEntry: PriceEntry,
    val highestEntry: PriceEntry,
    val averagePrice: Double,
    val potentialSavings: Double,
    val latestByStore: List<PriceEntry>,
    val history: List<PriceEntry>
)

data class MultiBrandItemGroup(
    val itemName: String,
    val category: String,
    val brandSummaries: List<ItemPriceSummary>,
    val cheapestOverall: PriceEntry,
    val highestOverall: PriceEntry,
    val maxSavingsAcrossBrands: Double,
    val onlineCount: Int,
    val offlineCount: Int,
    val totalHistoryCount: Int
)

data class ScannedBillItem(
    val id: String = UUID.randomUUID().toString(),
    val itemName: String,
    val brand: String = "",
    val packSize: String = "",
    val price: Double,
    val category: String = "Other",
    val selected: Boolean = true
)

data class ParsedBillResult(
    val detectedStore: String,
    val items: List<ScannedBillItem>,
    val rawLineCount: Int
)

data class CsvImportReport(
    val entries: List<PriceEntry>,
    val importedCount: Int,
    val skippedCount: Int
)

object PriceTrackerHelper {

    val STORE_PRESETS: List<StorePreset> = listOf(
        StorePreset("Reliance Smart", isOnline = false),
        StorePreset("Vishal Mega Mart", isOnline = false),
        StorePreset("DMart", isOnline = false),
        StorePreset("Sarai", isOnline = false),
        StorePreset("Mandi", isOnline = false),
        StorePreset("Wholesale", isOnline = false),
        StorePreset("Kirana", isOnline = false),
        StorePreset("Amazon Fresh", isOnline = true),
        StorePreset("Amazon", isOnline = true),
        StorePreset("Flipkart Minutes", isOnline = true),
        StorePreset("Flipkart", isOnline = true),
        StorePreset("Zepto", isOnline = true),
        StorePreset("Blinkit", isOnline = true),
        StorePreset("Swiggy Instamart", isOnline = true),
        StorePreset("BigBasket", isOnline = true),
        StorePreset("JioMart", isOnline = true)
    )

    val POPULAR_BRANDS: List<String> = listOf(
        // Tea / Coffee / Beverages
        "Tata", "Tata Tea Gold", "Tata Tea Premium", "Red Label", "Taj Mahal", "Wagh Bakri",
        "Nescafe", "Bru", "Bournvita", "Horlicks",
        // Detergents & Dishwash & Cleaners
        "Surf Excel", "Ariel", "Tide", "Rin", "Ghadi", "Wheel", "Nirma", "Henko", "Comfort", "Vanish", "Ezee",
        "Vim", "Pril", "Exo", "Scotch-Brite", "Pitambari", "Harpic", "Lizol", "Colin", "Domex",
        // Toiletries & Personal Care
        "Dettol", "Savlon", "Dove", "Lux", "Lifebuoy", "Pears", "Cinthol", "Santoor",
        "Colgate", "Pepsodent", "Sensodyne", "Close-Up", "Dabur Red",
        "Clinic Plus", "Head & Shoulders", "Pantene", "Sunsilk", "Tresemme", "Parachute",
        "Goodknight", "All Out", "Hit", "Odonil",
        // Staples, Rice, Besan, Sattu, Dairy, Oils & Spices
        "Amul", "Mother Dairy", "Sudha", "Aashirvaad", "Pillsbury", "Fortune", "Saffola", "Dhara",
        "India Gate", "Daawat", "Kohinoor", "Rajdhani", "Tata Sampann", "24 Mantra",
        "MDH", "Everest", "Catch", "Maggi", "Haldiram", "Patanjali"
    )

    private val receiptNoiseRegex = Regex(
        """\b(?:total|sub\s*total|subtotal|grand\s*total|net\s*(?:amt|amount|payable)|gross|cgst|sgst|igst|gst|vat|tax|round\s*off|rounding|discount|disc|savings?|you\s+saved|cash|change|tendered|card|upi|paytm|phonepe|gpay|invoice|bill\s*no|receipt|cashier|pos|terminal|store\s*no|gstin|fssai|cin|phone|mobile|tel|thank\s*you|thanks|visit\s+again|welcome|www\.|http|कुल|योग|छूट|जीएसटी|नकद|वापसी|बिल|धन्यवाद)\b""",
        RegexOption.IGNORE_CASE
    )
    private val priceTokenRegex = Regex(
        """(?:₹|rs\.?|inr)?\s*(\d{1,5}(?:\.\d{1,2})?)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val packSizeRegex = Regex(
        """\b(\d+(?:\.\d+)?)\s*(kg|g|gm|gms|ml|l|ltr|litre|liter|pcs|pc|pack|pkt|dozen|tray)\b""",
        RegexOption.IGNORE_CASE
    )
    private val leadingQtyNoiseRegex = Regex("""^\s*\d+\s*[.)]\s+""")

    fun isOnlineStore(storeName: String): Boolean {
        val lower = storeName.trim().lowercase(Locale.ROOT)
        return STORE_PRESETS.firstOrNull { it.name.equals(storeName.trim(), ignoreCase = true) }?.isOnline
            ?: (lower in setOf(
                "amazon", "amazon.in", "amazon fresh", "flipkart", "flipkart minutes",
                "bigbasket", "blinkit", "zepto", "jiomart", "swiggy", "swiggy instamart", "instamart", "myntra", "nykaa"
            ))
    }

    fun normalizeKey(itemName: String, brand: String = "", packSize: String = ""): String {
        val n = itemName.trim().lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ")
        val b = brand.trim().lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ")
        val p = packSize.trim().lowercase(Locale.ROOT).replace(Regex("""\s+"""), "")
        return "$n|$b|$p"
    }

    fun summarizePrices(entries: List<PriceEntry>): List<ItemPriceSummary> {
        if (entries.isEmpty()) return emptyList()
        return entries
            .filter { it.price > 0.0 && it.itemName.isNotBlank() }
            .groupBy { normalizeKey(it.itemName, it.brand, it.packSize) }
            .map { (key, list) ->
                val sortedDesc = list.sortedByDescending { it.recordedAt }
                val latestByStore = list
                    .groupBy { it.storeName.trim().lowercase(Locale.ROOT) }
                    .map { (_, storeEntries) -> storeEntries.maxByOrNull { it.recordedAt }!! }
                    .sortedBy { it.price }
                val cheapest = latestByStore.firstOrNull() ?: list.minBy { it.price }
                val highest = latestByStore.lastOrNull() ?: list.maxBy { it.price }
                val avg = list.map { it.price }.average()
                val savings = (highest.price - cheapest.price).coerceAtLeast(0.0)
                val first = sortedDesc.first()
                ItemPriceSummary(
                    key = key,
                    itemName = first.itemName.trim(),
                    brand = first.brand.trim(),
                    packSize = first.packSize.trim(),
                    category = first.category.ifBlank { "Other" },
                    latestEntry = first,
                    cheapestEntry = cheapest,
                    highestEntry = highest,
                    averagePrice = avg,
                    potentialSavings = savings,
                    latestByStore = latestByStore,
                    history = sortedDesc
                )
            }
            .sortedWith(compareByDescending<ItemPriceSummary> { it.potentialSavings }.thenBy { it.itemName.lowercase(Locale.ROOT) })
    }

    fun totalPotentialSavings(summaries: List<ItemPriceSummary>): Double =
        summaries.sumOf { it.potentialSavings }

    /**
     * Groups multiple brands of the SAME item together (e.g., Detergent Powder: Surf Excel vs Ariel vs Tide)
     * so users can compare brand prices AND online vs offline history side-by-side.
     */
    fun groupByItemAcrossBrands(entries: List<PriceEntry>): List<MultiBrandItemGroup> {
        val brandSummaries = summarizePrices(entries)
        if (brandSummaries.isEmpty()) return emptyList()
        return brandSummaries
            .groupBy { it.itemName.trim().lowercase(Locale.ROOT) }
            .map { (_, summariesForItem) ->
                val allEntries = summariesForItem.flatMap { it.history }
                val latestPerBrandAndStore = summariesForItem.flatMap { it.latestByStore }
                val cheapest = latestPerBrandAndStore.minBy { it.price }
                val highest = latestPerBrandAndStore.maxBy { it.price }
                val savings = (highest.price - cheapest.price).coerceAtLeast(0.0)
                MultiBrandItemGroup(
                    itemName = summariesForItem.first().itemName,
                    category = summariesForItem.first().category,
                    brandSummaries = summariesForItem.sortedBy { it.cheapestEntry.price },
                    cheapestOverall = cheapest,
                    highestOverall = highest,
                    maxSavingsAcrossBrands = savings,
                    onlineCount = latestPerBrandAndStore.count { it.isOnline },
                    offlineCount = latestPerBrandAndStore.count { !it.isOnline },
                    totalHistoryCount = allEntries.size
                )
            }
            .sortedWith(
                compareByDescending<MultiBrandItemGroup> { it.maxSavingsAcrossBrands }
                    .thenByDescending { it.brandSummaries.size }
                    .thenBy { it.itemName.lowercase(Locale.ROOT) }
            )
    }

    fun suggestedBrandsForItem(itemName: String): List<String> {
        val n = itemName.lowercase(Locale.ROOT)
        return when {
            "detergent" in n || "surf" in n -> listOf("Surf Excel", "Ariel", "Tide", "Rin", "Ghadi", "Wheel", "Nirma", "Henko", "Ezee")
            "dishwash" in n || "vim" in n -> listOf("Vim", "Pril", "Exo", "Odopic", "Pitambari")
            "toilet cleaner" in n || "harpic" in n -> listOf("Harpic", "Domex", "Sanifresh")
            "floor cleaner" in n || "lizol" in n -> listOf("Lizol", "Domex", "Dettol", "Colin")
            "soap" in n -> listOf("Dove", "Lux", "Lifebuoy", "Dettol", "Pears", "Cinthol", "Santoor", "Savlon")
            "toothpaste" in n -> listOf("Colgate", "Pepsodent", "Sensodyne", "Close-Up", "Dabur Red")
            "shampoo" in n -> listOf("Clinic Plus", "Head & Shoulders", "Pantene", "Sunsilk", "Tresemme", "Dove")
            "tea" in n -> listOf("Tata Tea Gold", "Tata Tea Premium", "Red Label", "Taj Mahal", "Wagh Bakri", "Society")
            "coffee" in n -> listOf("Nescafe", "Bru", "Continental")
            "paneer" in n || "butter" in n || "milk" in n || "ghee" in n -> listOf("Amul", "Mother Dairy", "Sudha", "Patanjali", "Local")
            "oil" in n -> listOf("Fortune", "Saffola", "Dhara", "Emami", "Patanjali")
            "atta" in n -> listOf("Aashirvaad", "Pillsbury", "Fortune", "Patanjali", "Rajdhani")
            "besan" in n || "sattu" in n || "daliya" in n || "poha" in n -> listOf("Fortune", "Rajdhani", "Tata Sampann", "Aashirvaad", "Patanjali", "Loose")
            "rice" in n || "basmati" in n -> listOf("India Gate", "Daawat", "Fortune", "Kohinoor", "Loose")
            "dal" in n || "moong" in n || "chana" in n || "toor" in n || "masoor" in n || "rajma" in n -> listOf("Tata Sampann", "Fortune", "24 Mantra", "Patanjali", "Loose")
            "masala" in n || "haldi" in n || "mirch" in n -> listOf("MDH", "Everest", "Catch", "Tata Sampann", "Loose")
            "noodle" in n || "maggi" in n -> listOf("Maggi", "Yippee", "Top Ramen")
            else -> emptyList()
        }
    }

    data class SmartBuySuggestion(
        val itemName: String,
        val storeName: String,
        val isOnline: Boolean,
        val price: Double,
        val savingsVsHighest: Double,
        val brand: String
    )

    /**
     * Builds a smart shopping plan grouped by the cheapest store/app for each item
     * (e.g., Sarai for masala, Amazon Fresh for Tata Tea Gold, Zepto/Blinkit for daily dairy, Mandi for veggies).
     */
    fun buildSmartShoppingPlan(
        groceryItems: List<com.example.data.model.GroceryChecklistItem>,
        priceEntries: List<PriceEntry>
    ): Map<String, List<SmartBuySuggestion>> {
        val grouped = linkedMapOf<String, MutableList<SmartBuySuggestion>>()
        val targetNames = if (groceryItems.isNotEmpty()) {
            groceryItems.filter { !it.isChecked }.map { it.name }.distinct()
        } else {
            groupByItemAcrossBrands(priceEntries).map { it.itemName }
        }
        val itemGroups = groupByItemAcrossBrands(priceEntries)
        for (rawName in targetNames) {
            val matchedGroup = itemGroups.firstOrNull { g ->
                g.itemName.equals(rawName, ignoreCase = true) ||
                    g.itemName.contains(rawName, ignoreCase = true) ||
                    rawName.contains(g.itemName, ignoreCase = true)
            }
            val suggestion = if (matchedGroup != null) {
                val best = matchedGroup.cheapestOverall
                SmartBuySuggestion(
                    itemName = rawName,
                    storeName = best.storeName,
                    isOnline = best.isOnline,
                    price = best.price,
                    savingsVsHighest = matchedGroup.maxSavingsAcrossBrands,
                    brand = best.brand
                )
            } else {
                val fallbackStore = groceryItems.firstOrNull { it.name.equals(rawName, ignoreCase = true) }?.preferredPlace
                    ?.takeIf { it.isNotBlank() } ?: continue
                SmartBuySuggestion(
                    itemName = rawName,
                    storeName = fallbackStore,
                    isOnline = isOnlineStore(fallbackStore),
                    price = 0.0,
                    savingsVsHighest = 0.0,
                    brand = ""
                )
            }
            grouped.getOrPut(suggestion.storeName) { mutableListOf() }.add(suggestion)
        }
        return grouped
    }

    fun cheapestForItem(entries: List<PriceEntry>, itemName: String): PriceEntry? {
        val target = itemName.trim().lowercase(Locale.ROOT)
        if (target.isBlank() || entries.isEmpty()) return null
        val exact = entries.filter {
            it.price > 0.0 && (
                it.itemName.trim().lowercase(Locale.ROOT) == target ||
                    it.itemName.lowercase(Locale.ROOT).contains(target) ||
                    target.contains(it.itemName.trim().lowercase(Locale.ROOT))
                )
        }
        if (exact.isEmpty()) return null
        return exact
            .groupBy { it.storeName.trim().lowercase(Locale.ROOT) }
            .map { (_, list) -> list.maxByOrNull { it.recordedAt }!! }
            .minByOrNull { it.price }
    }

    fun formatRupee(amount: Double): String {
        val rounded = amount.roundToInt()
        return if (abs(amount - rounded) < 0.01) "₹$rounded" else "₹${String.format(Locale.ROOT, "%.2f", amount)}"
    }

    fun buildOnlineSearchUrl(storeName: String, itemName: String, brand: String = "", packSize: String = ""): String {
        val q = listOf(brand, itemName, packSize).filter { it.isNotBlank() }.joinToString(" ").trim()
        val encoded = URLEncoder.encode(q, "UTF-8")
        return when (storeName.trim().lowercase(Locale.ROOT)) {
            "amazon fresh" -> "https://www.amazon.in/s?i=fresh&k=$encoded"
            "amazon" -> "https://www.amazon.in/s?k=$encoded"
            "flipkart minutes" -> "https://www.flipkart.com/search?q=$encoded"
            "flipkart" -> "https://www.flipkart.com/search?q=$encoded"
            "zepto" -> "https://www.zeptonow.com/search?query=$encoded"
            "blinkit" -> "https://blinkit.com/s/?q=$encoded"
            "swiggy", "swiggy instamart", "instamart" -> "https://www.swiggy.com/instamart/search?custom_back=true&query=$encoded"
            "bigbasket" -> "https://www.bigbasket.com/ps/?q=$encoded"
            "jiomart" -> "https://www.jiomart.com/search/$encoded"
            else -> "https://www.google.com/search?tbm=shop&q=$encoded"
        }
    }

    fun detectStoreName(rawText: String): String {
        val upper = rawText.uppercase(Locale.ROOT)
        return when {
            "RELIANCE" in upper || "SMART BAZAAR" in upper || "रिलायंस" in rawText -> "Reliance Smart"
            "VISHAL" in upper || "विशाल" in rawText -> "Vishal Mega Mart"
            "DMART" in upper || "D-MART" in upper || "AVENUE SUPERMARTS" in upper -> "DMart"
            "AMAZON FRESH" in upper -> "Amazon Fresh"
            "AMAZON" in upper || "अमेज़न" in rawText -> "Amazon"
            "FLIPKART MINUTES" in upper -> "Flipkart Minutes"
            "FLIPKART" in upper -> "Flipkart"
            "ZEPTO" in upper || "ज़ेप्टो" in rawText -> "Zepto"
            "SWIGGY" in upper || "INSTAMART" in upper -> "Swiggy Instamart"
            "BIGBASKET" in upper || "BIG BASKET" in upper -> "BigBasket"
            "BLINKIT" in upper -> "Blinkit"
            "JIOMART" in upper || "JIO MART" in upper -> "JioMart"
            "SARAI" in upper || "सराय" in rawText -> "Sarai"
            "MANDI" in upper || "मंडी" in rawText -> "Mandi"
            "KIRANA" in upper || "किराना" in rawText -> "Kirana"
            else -> "Reliance Smart"
        }
    }

    /**
     * Parses English + Hindi (Devanagari) retail bills or pasted receipt lines into structured items + ₹ prices.
     */
    fun parseBillText(rawText: String, fallbackStore: String = ""): ParsedBillResult {
        val lines = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val detectedStore = if (fallbackStore.isNotBlank()) fallbackStore else detectStoreName(rawText)
        val parsed = mutableListOf<ScannedBillItem>()

        for (rawLine in lines) {
            if (rawLine.length < 3) continue
            if (receiptNoiseRegex.containsMatchIn(rawLine)) continue
            // Skip pure dates/times/phone numbers
            if (Regex("""^\d{1,2}[/\-]\d{1,2}[/\-]\d{2,4}""").containsMatchIn(rawLine)) continue

            val cleanedLine = rawLine.replace(leadingQtyNoiseRegex, "").trim()
            val priceMatch = priceTokenRegex.find(cleanedLine) ?: continue
            val priceVal = priceMatch.groupValues[1].toDoubleOrNull() ?: continue
            if (priceVal <= 0.0 || priceVal > 50_000.0) continue

            val leftPart = cleanedLine.removeRange(priceMatch.range)
                .trim()
                .trim('-', ':', '|', ',', '.', 'x', 'X')
                .trim()
            if (leftPart.length < 2) continue
            if (leftPart.all { it.isDigit() || it == '.' || it == ' ' }) continue

            val packMatch = packSizeRegex.find(leftPart)
            val packSize = packMatch?.let {
                val u = it.groupValues[2].lowercase(Locale.ROOT).let { rawU ->
                    when (rawU) {
                        "gm", "gms" -> "g"
                        "ltr", "litre", "liter" -> "L"
                        "pc" -> "pcs"
                        "pack" -> "pkt"
                        else -> rawU
                    }
                }
                "${it.groupValues[1]} $u"
            }.orEmpty()

            val nameWithoutPack = if (packMatch != null) {
                leftPart.removeRange(packMatch.range)
            } else {
                leftPart
            }
                .replace(Regex("""\b\d+\s*[xX×]\s*$"""), "")
                .replace(Regex("""\s+"""), " ")
                .trim('-', ':', ',', ' ', '(', ')')

            if (nameWithoutPack.length < 2) continue

            val matchedCatalog = GroceryCatalogHelper.findCatalogMatch(nameWithoutPack)
            val resolvedName = matchedCatalog?.name ?: nameWithoutPack
            val resolvedCategory = matchedCatalog?.category ?: "Other"
            val detectedBrand = detectBrand(nameWithoutPack)

            parsed.add(
                ScannedBillItem(
                    itemName = resolvedName,
                    brand = detectedBrand,
                    packSize = packSize,
                    price = priceVal,
                    category = resolvedCategory
                )
            )
        }

        return ParsedBillResult(
            detectedStore = detectedStore,
            items = parsed,
            rawLineCount = lines.size
        )
    }

    fun detectBrand(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        return POPULAR_BRANDS
            .sortedByDescending { it.length }
            .firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
            .orEmpty()
    }

    private const val CSV_HEADER = "itemName,brand,packSize,price,storeName,category,isOnline,source,recordedAt"

    fun exportToCsv(entries: List<PriceEntry>): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT)
        val sb = StringBuilder()
        sb.appendLine(CSV_HEADER)
        entries.sortedByDescending { it.recordedAt }.forEach { e ->
            sb.appendLine(
                listOf(
                    csvEscape(e.itemName),
                    csvEscape(e.brand),
                    csvEscape(e.packSize),
                    String.format(Locale.ROOT, "%.2f", e.price),
                    csvEscape(e.storeName),
                    csvEscape(e.category),
                    e.isOnline.toString(),
                    csvEscape(e.source),
                    csvEscape(iso.format(Date(e.recordedAt)))
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun importFromCsv(csvText: String): CsvImportReport {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT)
        val lines = csvText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .lines()
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return CsvImportReport(emptyList(), 0, 0)

        val hasHeader = lines.first().lowercase(Locale.ROOT).contains("itemname") &&
            lines.first().lowercase(Locale.ROOT).contains("price")
        val dataLines = if (hasHeader) lines.drop(1) else lines

        val imported = mutableListOf<PriceEntry>()
        var skipped = 0

        for (line in dataLines) {
            val cols = parseCsvLine(line)
            if (cols.size < 5) {
                skipped++
                continue
            }
            val itemName = cols[0].trim()
            val brand = cols.getOrNull(1)?.trim().orEmpty()
            val packSize = cols.getOrNull(2)?.trim().orEmpty()
            val price = cols.getOrNull(3)?.trim()?.replace("₹", "")?.toDoubleOrNull()
            val storeName = cols.getOrNull(4)?.trim().orEmpty()
            if (itemName.isBlank() || storeName.isBlank() || price == null || price <= 0.0) {
                skipped++
                continue
            }
            val category = cols.getOrNull(5)?.trim().orEmpty().ifBlank { "Other" }
            val isOnline = cols.getOrNull(6)?.trim()?.toBooleanStrictOrNull() ?: isOnlineStore(storeName)
            val source = cols.getOrNull(7)?.trim().orEmpty().ifBlank { "CSV" }
            val rawDate = cols.getOrNull(8)?.trim().orEmpty()
            val recordedAt = runCatching {
                when {
                    rawDate.isBlank() -> System.currentTimeMillis()
                    rawDate.all { it.isDigit() } -> rawDate.toLong()
                    else -> iso.parse(rawDate)?.time ?: System.currentTimeMillis()
                }
            }.getOrDefault(System.currentTimeMillis())

            imported.add(
                PriceEntry(
                    id = UUID.randomUUID().toString(),
                    itemName = itemName,
                    brand = brand,
                    packSize = packSize,
                    price = price,
                    storeName = storeName,
                    category = category,
                    isOnline = isOnline,
                    source = source,
                    recordedAt = recordedAt
                )
            )
        }
        return CsvImportReport(imported, imported.size, skipped)
    }

    private fun csvEscape(value: String): String {
        val v = value.replace("\n", " ").replace("\r", " ")
        return if (v.contains(",") || v.contains("\"")) "\"${v.replace("\"", "\"\"")}\"" else v
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        result.add(cur.toString())
        return result
    }
}
