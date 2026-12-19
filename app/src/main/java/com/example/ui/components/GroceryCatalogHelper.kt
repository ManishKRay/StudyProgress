package com.example.ui.components

import com.example.data.model.GroceryChecklistItem
import java.util.UUID

data class GroceryCatalogEntry(
    val name: String,
    val category: String,
    val defaultQty: String,
    val defaultUnit: String,
    val aliases: List<String> = emptyList()
)

object GroceryCatalogHelper {
    const val CAT_ALL = "All"
    const val CAT_PULSES = "Pulses & Dal"
    const val CAT_MASALA = "Masala & Spices"
    const val CAT_VEGETABLES = "Vegetables"
    const val CAT_ESSENTIALS = "Grains & Essentials"
    const val CAT_HOUSEHOLD = "Household"

    val CATEGORIES = listOf(
        CAT_ALL,
        CAT_PULSES,
        CAT_MASALA,
        CAT_VEGETABLES,
        CAT_ESSENTIALS,
        CAT_HOUSEHOLD
    )

    val UNITS = listOf("pcs", "kg", "g", "L", "ml", "pkt", "bunch", "dozen", "box")

    val CATALOG: List<GroceryCatalogEntry> = listOf(
        // Pulses & Dal
        GroceryCatalogEntry("Toor Dal (Arhar)", CAT_PULSES, "1", "kg", listOf("toor", "arhar", "tuvar", "dal", "dala", "pulse", "pulses")),
        GroceryCatalogEntry("Moong Dal (Yellow)", CAT_PULSES, "500", "g", listOf("moong", "mung", "yellow dal", "dal", "dala")),
        GroceryCatalogEntry("Moong Whole (Green)", CAT_PULSES, "500", "g", listOf("sabut moong", "green moong", "hara moong", "dal")),
        GroceryCatalogEntry("Masoor Dal (Red)", CAT_PULSES, "500", "g", listOf("masoor", "red dal", "dal", "dala")),
        GroceryCatalogEntry("Chana Dal", CAT_PULSES, "500", "g", listOf("chana dal", "dal", "dala")),
        GroceryCatalogEntry("Urad Dal (White)", CAT_PULSES, "500", "g", listOf("urad", "dhuli urad", "dal", "dala")),
        GroceryCatalogEntry("Urad Whole (Black)", CAT_PULSES, "500", "g", listOf("kali urad", "sabut urad", "dal makhani", "dal")),
        GroceryCatalogEntry("Rajma (Kidney Beans)", CAT_PULSES, "500", "g", listOf("rajma", "kidney beans", "beans")),
        GroceryCatalogEntry("Kabuli Chana (Chickpeas)", CAT_PULSES, "500", "g", listOf("kabuli", "chhole", "chana", "chickpea", "chickpeas")),
        GroceryCatalogEntry("Kala Chana (Black)", CAT_PULSES, "500", "g", listOf("kala chana", "black chana", "chana")),
        GroceryCatalogEntry("Lobia (Black-Eyed Peas)", CAT_PULSES, "500", "g", listOf("lobia", "chawli", "cowpea")),
        GroceryCatalogEntry("Moth Bean", CAT_PULSES, "250", "g", listOf("moth", "matki")),
        GroceryCatalogEntry("Soya Chunks", CAT_PULSES, "250", "g", listOf("soya", "nutrela", "soyabean")),
        GroceryCatalogEntry("Besan (Gram Flour)", CAT_PULSES, "500", "g", listOf("besan", "gram flour")),
        GroceryCatalogEntry("Poha (Flattened Rice)", CAT_PULSES, "500", "g", listOf("poha", "chivda")),
        GroceryCatalogEntry("Daliya (Broken Wheat)", CAT_PULSES, "500", "g", listOf("daliya", "dalia")),
        GroceryCatalogEntry("Sabudana (Sago)", CAT_PULSES, "250", "g", listOf("sabudana", "sago")),

        // Masala & Spices
        GroceryCatalogEntry("Haldi (Turmeric Powder)", CAT_MASALA, "100", "g", listOf("haldi", "turmeric", "masala", "malasala")),
        GroceryCatalogEntry("Lal Mirch (Red Chilli)", CAT_MASALA, "100", "g", listOf("lal mirch", "red chilli", "chilli powder", "mirch", "masala")),
        GroceryCatalogEntry("Dhaniya Powder (Coriander)", CAT_MASALA, "200", "g", listOf("dhaniya powder", "coriander powder", "dhaniya", "masala")),
        GroceryCatalogEntry("Garam Masala", CAT_MASALA, "100", "g", listOf("garam masala", "masala", "malasala")),
        GroceryCatalogEntry("Jeera (Cumin Seeds)", CAT_MASALA, "100", "g", listOf("jeera", "cumin", "masala")),
        GroceryCatalogEntry("Rai / Sarso (Mustard Seeds)", CAT_MASALA, "100", "g", listOf("rai", "sarso", "mustard", "masala")),
        GroceryCatalogEntry("Kali Mirch (Black Pepper)", CAT_MASALA, "50", "g", listOf("kali mirch", "pepper", "black pepper")),
        GroceryCatalogEntry("Laung (Cloves)", CAT_MASALA, "50", "g", listOf("laung", "clove", "cloves")),
        GroceryCatalogEntry("Elaichi (Green Cardamom)", CAT_MASALA, "50", "g", listOf("elaichi", "cardamom", "hari elaichi")),
        GroceryCatalogEntry("Badi Elaichi (Black)", CAT_MASALA, "50", "g", listOf("badi elaichi", "black cardamom")),
        GroceryCatalogEntry("Dalchini (Cinnamon)", CAT_MASALA, "50", "g", listOf("dalchini", "cinnamon")),
        GroceryCatalogEntry("Tej Patta (Bay Leaf)", CAT_MASALA, "1", "pkt", listOf("tej patta", "bay leaf")),
        GroceryCatalogEntry("Hing (Asafoetida)", CAT_MASALA, "50", "g", listOf("hing", "asafoetida")),
        GroceryCatalogEntry("Methi Seeds (Fenugreek)", CAT_MASALA, "100", "g", listOf("methi", "fenugreek")),
        GroceryCatalogEntry("Saunf (Fennel Seeds)", CAT_MASALA, "100", "g", listOf("saunf", "fennel")),
        GroceryCatalogEntry("Ajwain (Carom Seeds)", CAT_MASALA, "100", "g", listOf("ajwain", "carom")),
        GroceryCatalogEntry("Kasuri Methi", CAT_MASALA, "50", "g", listOf("kasuri", "dried fenugreek")),
        GroceryCatalogEntry("Chaat Masala", CAT_MASALA, "100", "g", listOf("chaat", "chat masala", "masala")),
        GroceryCatalogEntry("Kitchen King Masala", CAT_MASALA, "100", "g", listOf("kitchen king", "sabzi masala", "masala")),
        GroceryCatalogEntry("Sambhar Masala", CAT_MASALA, "100", "g", listOf("sambhar", "sambar", "masala")),
        GroceryCatalogEntry("Pav Bhaji Masala", CAT_MASALA, "100", "g", listOf("pav bhaji", "masala")),
        GroceryCatalogEntry("Amchur (Dry Mango Powder)", CAT_MASALA, "100", "g", listOf("amchur", "mango powder")),
        GroceryCatalogEntry("Chhole Masala", CAT_MASALA, "100", "g", listOf("chhole masala", "chana masala", "masala")),
        GroceryCatalogEntry("Dry Red Chilli (Sabut)", CAT_MASALA, "100", "g", listOf("sukhi mirch", "dry chilli")),
        GroceryCatalogEntry("Coriander Seeds (Sabut Dhaniya)", CAT_MASALA, "200", "g", listOf("sabut dhaniya", "coriander seeds", "dhaniya")),
        GroceryCatalogEntry("Biryani Masala", CAT_MASALA, "100", "g", listOf("biryani", "pulao masala", "masala")),
        GroceryCatalogEntry("Dal Makhani / Rajma Masala", CAT_MASALA, "100", "g", listOf("dal makhani", "rajma masala", "masala")),
        GroceryCatalogEntry("Paneer / Shahi Paneer Masala", CAT_MASALA, "100", "g", listOf("paneer masala", "shahi paneer", "masala")),
        GroceryCatalogEntry("Tandoori Masala", CAT_MASALA, "100", "g", listOf("tandoori", "masala")),
        GroceryCatalogEntry("Black Pepper Whole", CAT_MASALA, "50", "g", listOf("sabut kali mirch", "peppercorns", "masala")),
        GroceryCatalogEntry("Nutmeg (Jaiphal)", CAT_MASALA, "25", "g", listOf("jaiphal", "nutmeg", "masala")),
        GroceryCatalogEntry("Mace (Javitri)", CAT_MASALA, "25", "g", listOf("javitri", "mace", "masala")),
        GroceryCatalogEntry("Star Anise (Chakra Phool)", CAT_MASALA, "25", "g", listOf("star anise", "chakra phool", "masala")),
        GroceryCatalogEntry("Nigella Seeds (Kalonji)", CAT_MASALA, "100", "g", listOf("kalonji", "nigella", "onion seeds")),
        GroceryCatalogEntry("Poppy Seeds (Khus Khus)", CAT_MASALA, "100", "g", listOf("khus khus", "poppy", "posto")),
        GroceryCatalogEntry("White Sesame (Safed Til)", CAT_MASALA, "200", "g", listOf("til", "sesame", "safed til")),
        GroceryCatalogEntry("Tamarind (Imli)", CAT_MASALA, "250", "g", listOf("imli", "tamarind")),
        GroceryCatalogEntry("Ginger-Garlic Paste", CAT_MASALA, "200", "g", listOf("ginger garlic paste", "adrak lahsun paste")),
        GroceryCatalogEntry("Vinegar (Sirka)", CAT_MASALA, "500", "ml", listOf("vinegar", "sirka")),
        GroceryCatalogEntry("Soy Sauce / Chilli Sauce", CAT_MASALA, "200", "ml", listOf("soy sauce", "sauce", "chilli sauce")),
        GroceryCatalogEntry("Tomato Ketchup", CAT_MASALA, "500", "g", listOf("ketchup", "tomato sauce", "sauce")),

        // Vegetables
        GroceryCatalogEntry("Potato (Aloo)", CAT_VEGETABLES, "2", "kg", listOf("aloo", "alu", "potato", "potatoes", "veg", "vegetable")),
        GroceryCatalogEntry("Onion (Pyaz)", CAT_VEGETABLES, "2", "kg", listOf("pyaz", "pyaaz", "onion", "onions", "veg")),
        GroceryCatalogEntry("Tomato (Tamatar)", CAT_VEGETABLES, "1", "kg", listOf("tamatar", "tomato", "tomatoes", "veg")),
        GroceryCatalogEntry("Ginger (Adrak)", CAT_VEGETABLES, "250", "g", listOf("adrak", "ginger")),
        GroceryCatalogEntry("Garlic (Lahsun)", CAT_VEGETABLES, "250", "g", listOf("lahsun", "lehsun", "garlic")),
        GroceryCatalogEntry("Green Chilli (Hari Mirch)", CAT_VEGETABLES, "100", "g", listOf("hari mirch", "green chilli", "chilli")),
        GroceryCatalogEntry("Coriander Leaves (Dhaniya)", CAT_VEGETABLES, "1", "bunch", listOf("hara dhaniya", "coriander", "dhaniya patta", "cilantro")),
        GroceryCatalogEntry("Lemon (Nimbu)", CAT_VEGETABLES, "4", "pcs", listOf("nimbu", "lemon", "lime")),
        GroceryCatalogEntry("Carrot (Gajar)", CAT_VEGETABLES, "500", "g", listOf("gajar", "carrot")),
        GroceryCatalogEntry("Cauliflower (Gobhi)", CAT_VEGETABLES, "1", "pcs", listOf("gobhi", "gobi", "cauliflower", "phool gobhi")),
        GroceryCatalogEntry("Cabbage (Patta Gobhi)", CAT_VEGETABLES, "1", "pcs", listOf("patta gobhi", "band gobhi", "cabbage")),
        GroceryCatalogEntry("Brinjal (Baingan)", CAT_VEGETABLES, "500", "g", listOf("baingan", "brinjal", "eggplant")),
        GroceryCatalogEntry("Ladyfinger (Bhindi)", CAT_VEGETABLES, "500", "g", listOf("bhindi", "okra", "ladyfinger")),
        GroceryCatalogEntry("Bottle Gourd (Lauki)", CAT_VEGETABLES, "1", "pcs", listOf("lauki", "ghiya", "bottle gourd")),
        GroceryCatalogEntry("Bitter Gourd (Karela)", CAT_VEGETABLES, "500", "g", listOf("karela", "bitter gourd")),
        GroceryCatalogEntry("Ridge Gourd (Tori)", CAT_VEGETABLES, "500", "g", listOf("tori", "turai", "ridge gourd")),
        GroceryCatalogEntry("Spinach (Palak)", CAT_VEGETABLES, "1", "bunch", listOf("palak", "spinach")),
        GroceryCatalogEntry("Green Peas (Matar)", CAT_VEGETABLES, "500", "g", listOf("matar", "peas")),
        GroceryCatalogEntry("Capsicum (Shimla Mirch)", CAT_VEGETABLES, "250", "g", listOf("shimla", "capsicum", "bell pepper")),
        GroceryCatalogEntry("Cucumber (Kheera)", CAT_VEGETABLES, "500", "g", listOf("kheera", "cucumber")),
        GroceryCatalogEntry("Beetroot (Chukandar)", CAT_VEGETABLES, "500", "g", listOf("beetroot", "chukandar")),
        GroceryCatalogEntry("Radish (Muli)", CAT_VEGETABLES, "500", "g", listOf("muli", "mooli", "radish")),
        GroceryCatalogEntry("French Beans", CAT_VEGETABLES, "250", "g", listOf("beans", "fansi")),
        GroceryCatalogEntry("Pumpkin (Kaddu)", CAT_VEGETABLES, "500", "g", listOf("kaddu", "pumpkin")),
        GroceryCatalogEntry("Sweet Corn", CAT_VEGETABLES, "2", "pcs", listOf("corn", "bhutta", "sweet corn")),

        // Essentials (Salt, Sugar, Grains, Millets, Flours, Oil, Dairy)
        GroceryCatalogEntry("Salt (Namak)", CAT_ESSENTIALS, "1", "kg", listOf("salt", "namak", "tata salt")),
        GroceryCatalogEntry("Black Salt (Kala Namak)", CAT_ESSENTIALS, "200", "g", listOf("kala namak", "black salt")),
        GroceryCatalogEntry("Rock Salt (Sendha Namak)", CAT_ESSENTIALS, "500", "g", listOf("sendha", "rock salt")),
        GroceryCatalogEntry("Sugar (Cheeni)", CAT_ESSENTIALS, "1", "kg", listOf("sugar", "cheeni", "chini", "shakkar")),
        GroceryCatalogEntry("Jaggery (Gur)", CAT_ESSENTIALS, "500", "g", listOf("gur", "jaggery")),
        GroceryCatalogEntry("Wheat (Gehu)", CAT_ESSENTIALS, "5", "kg", listOf("wheat", "gehu", "grain", "grains", "anaj")),
        GroceryCatalogEntry("Atta (Wheat Flour)", CAT_ESSENTIALS, "5", "kg", listOf("atta", "wheat flour", "flour", "grain", "grains")),
        GroceryCatalogEntry("Rice (Basmati)", CAT_ESSENTIALS, "2", "kg", listOf("basmati", "rice", "chawal", "grain", "grains", "anaj")),
        GroceryCatalogEntry("Rice (Regular)", CAT_ESSENTIALS, "5", "kg", listOf("rice", "chawal", "grain", "grains", "anaj")),
        GroceryCatalogEntry("Brown Rice", CAT_ESSENTIALS, "1", "kg", listOf("brown rice", "rice", "grain", "grains")),
        GroceryCatalogEntry("Bajra (Pearl Millet)", CAT_ESSENTIALS, "1", "kg", listOf("bajra", "millet", "grain", "grains", "anaj")),
        GroceryCatalogEntry("Jowar (Sorghum)", CAT_ESSENTIALS, "1", "kg", listOf("jowar", "sorghum", "millet", "grain", "grains", "anaj")),
        GroceryCatalogEntry("Ragi (Finger Millet)", CAT_ESSENTIALS, "1", "kg", listOf("ragi", "nachni", "millet", "grain", "grains")),
        GroceryCatalogEntry("Makka Atta (Corn Flour)", CAT_ESSENTIALS, "500", "g", listOf("makka", "corn flour", "maize", "grain", "grains")),
        GroceryCatalogEntry("Rice Flour (Chawal Atta)", CAT_ESSENTIALS, "500", "g", listOf("rice flour", "chawal atta", "grain", "grains")),
        GroceryCatalogEntry("Barley (Jau)", CAT_ESSENTIALS, "500", "g", listOf("barley", "jau", "grain", "grains")),
        GroceryCatalogEntry("Oats", CAT_ESSENTIALS, "500", "g", listOf("oats", "grain", "grains")),
        GroceryCatalogEntry("Quinoa", CAT_ESSENTIALS, "500", "g", listOf("quinoa", "grain", "grains")),
        GroceryCatalogEntry("Sattu", CAT_ESSENTIALS, "500", "g", listOf("sattu", "roasted gram", "grain", "grains")),
        GroceryCatalogEntry("Makhana (Fox Nuts)", CAT_ESSENTIALS, "250", "g", listOf("makhana", "fox nuts", "lotus seeds")),
        GroceryCatalogEntry("Rajgira (Amaranth)", CAT_ESSENTIALS, "250", "g", listOf("rajgira", "amaranth", "grain", "grains")),
        GroceryCatalogEntry("Sooji / Rava", CAT_ESSENTIALS, "500", "g", listOf("sooji", "suji", "rava", "semolina", "grain")),
        GroceryCatalogEntry("Maida", CAT_ESSENTIALS, "500", "g", listOf("maida", "all purpose flour", "grain")),
        GroceryCatalogEntry("Vermicelli (Sewai)", CAT_ESSENTIALS, "400", "g", listOf("sewai", "vermicelli", "sevai")),
        GroceryCatalogEntry("Corn Flakes", CAT_ESSENTIALS, "500", "g", listOf("corn flakes", "cereal", "grain")),
        GroceryCatalogEntry("Pasta / Macaroni", CAT_ESSENTIALS, "500", "g", listOf("pasta", "macaroni")),
        GroceryCatalogEntry("Noodles", CAT_ESSENTIALS, "2", "pkt", listOf("noodles", "maggi")),
        GroceryCatalogEntry("Tea (Chai Patti)", CAT_ESSENTIALS, "250", "g", listOf("tea", "chai", "chai patti")),
        GroceryCatalogEntry("Coffee", CAT_ESSENTIALS, "100", "g", listOf("coffee")),
        GroceryCatalogEntry("Mustard Oil (Sarso Tel)", CAT_ESSENTIALS, "1", "L", listOf("mustard oil", "sarso tel", "oil", "tel", "kachi ghani")),
        GroceryCatalogEntry("Sunflower / Refined Oil", CAT_ESSENTIALS, "1", "L", listOf("refined oil", "sunflower", "oil", "tel")),
        GroceryCatalogEntry("Groundnut / Peanut Oil", CAT_ESSENTIALS, "1", "L", listOf("groundnut oil", "peanut oil", "mungfali tel", "oil", "tel")),
        GroceryCatalogEntry("Soybean Oil", CAT_ESSENTIALS, "1", "L", listOf("soybean oil", "soya oil", "oil", "tel")),
        GroceryCatalogEntry("Rice Bran Oil", CAT_ESSENTIALS, "1", "L", listOf("rice bran oil", "oil", "tel")),
        GroceryCatalogEntry("Coconut Oil (Nariyal Tel)", CAT_ESSENTIALS, "500", "ml", listOf("coconut oil", "nariyal tel", "oil", "tel")),
        GroceryCatalogEntry("Olive Oil", CAT_ESSENTIALS, "500", "ml", listOf("olive oil", "jaitun tel", "oil", "tel")),
        GroceryCatalogEntry("Sesame Oil (Til Tel)", CAT_ESSENTIALS, "500", "ml", listOf("sesame oil", "til tel", "oil", "tel")),
        GroceryCatalogEntry("Desi Ghee", CAT_ESSENTIALS, "500", "ml", listOf("ghee", "desi ghee", "oil")),
        GroceryCatalogEntry("Milk (Doodh)", CAT_ESSENTIALS, "1", "L", listOf("milk", "doodh")),
        GroceryCatalogEntry("Curd (Dahi)", CAT_ESSENTIALS, "500", "g", listOf("curd", "dahi", "yogurt")),
        GroceryCatalogEntry("Paneer", CAT_ESSENTIALS, "250", "g", listOf("paneer")),
        GroceryCatalogEntry("Bread", CAT_ESSENTIALS, "1", "pkt", listOf("bread")),
        GroceryCatalogEntry("Eggs", CAT_ESSENTIALS, "1", "dozen", listOf("egg", "eggs", "anda")),
        GroceryCatalogEntry("Butter", CAT_ESSENTIALS, "100", "g", listOf("butter", "makhan")),
        GroceryCatalogEntry("Biscuits", CAT_ESSENTIALS, "2", "pkt", listOf("biscuit", "biscuits", "cookie")),

        // Household / Extra
        GroceryCatalogEntry("Bath Soap", CAT_HOUSEHOLD, "4", "pcs", listOf("soap", "sabun")),
        GroceryCatalogEntry("Detergent Powder", CAT_HOUSEHOLD, "1", "kg", listOf("detergent", "surf", "washing powder")),
        GroceryCatalogEntry("Dishwash Liquid / Bar", CAT_HOUSEHOLD, "1", "pcs", listOf("dishwash", "vim", "bartan soap")),
        GroceryCatalogEntry("Toothpaste", CAT_HOUSEHOLD, "1", "pcs", listOf("toothpaste", "paste", "colgate")),
        GroceryCatalogEntry("Toothbrush", CAT_HOUSEHOLD, "2", "pcs", listOf("toothbrush", "brush")),
        GroceryCatalogEntry("Shampoo", CAT_HOUSEHOLD, "1", "pcs", listOf("shampoo")),
        GroceryCatalogEntry("Tissue Paper", CAT_HOUSEHOLD, "1", "pkt", listOf("tissue", "napkin")),
        GroceryCatalogEntry("Garbage Bags", CAT_HOUSEHOLD, "1", "pkt", listOf("garbage bag", "dustbin bag")),
        GroceryCatalogEntry("Aluminium Foil", CAT_HOUSEHOLD, "1", "pcs", listOf("foil", "aluminium foil")),
        GroceryCatalogEntry("Matchbox", CAT_HOUSEHOLD, "1", "pkt", listOf("matchbox", "machis")),
        GroceryCatalogEntry("Agarbatti", CAT_HOUSEHOLD, "1", "pkt", listOf("agarbatti", "incense"))
    )

    val QUICK_ESSENTIALS_NAMES = listOf(
        "Salt (Namak)",
        "Sugar (Cheeni)",
        "Wheat (Gehu)",
        "Atta (Wheat Flour)",
        "Rice (Basmati)",
        "Toor Dal (Arhar)",
        "Moong Dal (Yellow)",
        "Haldi (Turmeric Powder)",
        "Lal Mirch (Red Chilli)",
        "Dhaniya Powder (Coriander)",
        "Garam Masala",
        "Potato (Aloo)",
        "Onion (Pyaz)",
        "Tomato (Tamatar)"
    )

    fun searchCatalog(query: String, category: String = CAT_ALL): List<GroceryCatalogEntry> {
        val q = query.trim().lowercase()
        return CATALOG.filter { entry ->
            val catMatch = category == CAT_ALL || entry.category == category
            val qMatch = q.isBlank() ||
                entry.name.lowercase().contains(q) ||
                entry.category.lowercase().contains(q) ||
                entry.aliases.any { it.contains(q) }
            catMatch && qMatch
        }
    }

    fun findCatalogMatch(name: String): GroceryCatalogEntry? {
        val norm = name.trim().lowercase()
        if (norm.isBlank()) return null
        return CATALOG.firstOrNull { entry ->
            entry.name.lowercase() == norm ||
                entry.aliases.any { it == norm }
        } ?: CATALOG.firstOrNull { entry ->
            entry.name.lowercase().startsWith(norm) ||
                (norm.length >= 4 && entry.name.lowercase().contains(norm)) ||
                (norm.length >= 4 && entry.aliases.any { it.contains(norm) || norm.contains(it) })
        }
    }

    fun toChecklistItem(entry: GroceryCatalogEntry): GroceryChecklistItem = GroceryChecklistItem(
        id = UUID.randomUUID().toString(),
        name = entry.name,
        quantity = entry.defaultQty,
        unit = entry.defaultUnit,
        category = entry.category,
        isChecked = false
    )

    fun essentialsStarterPack(): List<GroceryChecklistItem> =
        QUICK_ESSENTIALS_NAMES.mapNotNull { target ->
            CATALOG.firstOrNull { it.name == target }?.let(::toChecklistItem)
        }

    /**
     * Full monthly pantry pack with realistic 1-month household quantities for
     * Oils, Ghee, Masala & Spices, Pulses/Dal, Grains, Salt, and Sugar.
     */
    fun monthlyPantryPack(): List<GroceryChecklistItem> {
        val monthlyQuantities: List<Triple<String, String, String>> = listOf(
            // Oils & Ghee
            Triple("Mustard Oil (Sarso Tel)", "2", "L"),
            Triple("Sunflower / Refined Oil", "2", "L"),
            Triple("Desi Ghee", "500", "ml"),
            // Salt & Sugar & Grains
            Triple("Salt (Namak)", "2", "kg"),
            Triple("Sugar (Cheeni)", "2", "kg"),
            Triple("Atta (Wheat Flour)", "10", "kg"),
            Triple("Rice (Basmati)", "5", "kg"),
            Triple("Sooji / Rava", "500", "g"),
            Triple("Poha (Flattened Rice)", "1", "kg"),
            Triple("Tea (Chai Patti)", "500", "g"),
            // Pulses & Dal
            Triple("Toor Dal (Arhar)", "2", "kg"),
            Triple("Moong Dal (Yellow)", "1", "kg"),
            Triple("Masoor Dal (Red)", "1", "kg"),
            Triple("Chana Dal", "1", "kg"),
            Triple("Urad Dal (White)", "500", "g"),
            Triple("Rajma (Kidney Beans)", "1", "kg"),
            Triple("Kabuli Chana (Chickpeas)", "1", "kg"),
            Triple("Besan (Gram Flour)", "1", "kg"),
            // Masala & Spices
            Triple("Haldi (Turmeric Powder)", "200", "g"),
            Triple("Lal Mirch (Red Chilli)", "200", "g"),
            Triple("Dhaniya Powder (Coriander)", "250", "g"),
            Triple("Garam Masala", "100", "g"),
            Triple("Jeera (Cumin Seeds)", "200", "g"),
            Triple("Rai / Sarso (Mustard Seeds)", "100", "g"),
            Triple("Kali Mirch (Black Pepper)", "50", "g"),
            Triple("Hing (Asafoetida)", "50", "g"),
            Triple("Kitchen King Masala", "100", "g"),
            Triple("Kasuri Methi", "50", "g")
        )
        return monthlyQuantities.mapNotNull { (targetName, qty, unit) ->
            CATALOG.firstOrNull { it.name == targetName }?.let { entry ->
                GroceryChecklistItem(
                    id = UUID.randomUUID().toString(),
                    name = entry.name,
                    quantity = qty,
                    unit = unit,
                    category = entry.category,
                    isChecked = false
                )
            }
        }
    }

    private val leadingBulletRegex = Regex("""^\s*(?:[-•*▪▫✓✔☐☑✅]+|\d+[.)])\s+""")
    private val qtyUnitPrefixRegex = Regex(
        """^(\d+(?:\.\d+)?)\s*(kgs?|kilograms?|gms?|grams?|g|liters?|litres?|l|ml|pcs?|pieces?|pkts?|packets?|packs?|bunches?|bunch|doz(?:en)?|box(?:es)?|bottles?|jars?|bags?)\b\s*(?:of\s+)?(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val qtyUnitSuffixRegex = Regex(
        """^(.+?)\s*[-–—:,]?\s*(\d+(?:\.\d+)?)\s*(kgs?|kilograms?|gms?|grams?|g|liters?|litres?|l|ml|pcs?|pieces?|pkts?|packets?|packs?|bunches?|bunch|doz(?:en)?|box(?:es)?|bottles?|jars?|bags?)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val xSuffixRegex = Regex("""^(.+?)\s*[x×]\s*(\d+(?:\.\d+)?)\s*$""", RegexOption.IGNORE_CASE)
    private val xPrefixRegex = Regex("""^(\d+(?:\.\d+)?)\s*[x×]\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val numberPrefixOnlyRegex = Regex("""^(\d+(?:\.\d+)?)\s+([a-zA-Z].+)$""")
    private val numberSuffixOnlyRegex = Regex("""^([a-zA-Z][a-zA-Z0-9\s()/-]*?)\s*[-–—:]?\s*(\d+(?:\.\d+)?)\s*$""")

    private fun normalizeUnit(raw: String): String {
        return when (raw.trim().lowercase()) {
            "kg", "kgs", "kilogram", "kilograms" -> "kg"
            "g", "gm", "gms", "gram", "grams" -> "g"
            "l", "liter", "liters", "litre", "litres" -> "L"
            "ml" -> "ml"
            "pc", "pcs", "piece", "pieces" -> "pcs"
            "pkt", "pkts", "packet", "packets", "pack", "packs" -> "pkt"
            "bunch", "bunches" -> "bunch"
            "doz", "dozen" -> "dozen"
            "box", "boxes" -> "box"
            "bottle", "bottles" -> "bottle"
            "jar", "jars" -> "jar"
            "bag", "bags" -> "bag"
            else -> raw.trim().lowercase().ifBlank { "pcs" }
        }
    }

    /**
     * Parses WhatsApp / SMS / clipboard text into checklist items with auto quantity & unit detection.
     * Supports:
     * - "2 kg aloo, 500g toor dal, 1L milk"
     * - "Sugar 2kg\nSalt 1 pkt\n6 lemon\nBread x2\nCoriander"
     * - Bulleted/numbered WhatsApp lists ("- 250g haldi", "1. 4 soap")
     * Unknown items without quantity automatically default to "1 pcs".
     */
    fun parseListText(rawText: String): List<GroceryChecklistItem> {
        val normalizedText = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()
        if (normalizedText.isBlank()) return emptyList()

        val tokens = normalizedText
            .split(Regex("[\n,;]+"))
            .map { it.replace(leadingBulletRegex, "").trim() }
            .filter { it.length >= 2 }

        val result = mutableListOf<GroceryChecklistItem>()
        for (rawLine in tokens) {
            var itemName: String
            var qty: String? = null
            var unit: String? = null

            val mPrefix = qtyUnitPrefixRegex.matchEntire(rawLine)
            val mSuffix = if (mPrefix == null) qtyUnitSuffixRegex.matchEntire(rawLine) else null
            val mXPrefix = if (mPrefix == null && mSuffix == null) xPrefixRegex.matchEntire(rawLine) else null
            val mXSuffix = if (mPrefix == null && mSuffix == null && mXPrefix == null) xSuffixRegex.matchEntire(rawLine) else null
            val mNumPrefix = if (mPrefix == null && mSuffix == null && mXPrefix == null && mXSuffix == null) numberPrefixOnlyRegex.matchEntire(rawLine) else null
            val mNumSuffix = if (mPrefix == null && mSuffix == null && mXPrefix == null && mXSuffix == null && mNumPrefix == null) numberSuffixOnlyRegex.matchEntire(rawLine) else null

            when {
                mPrefix != null -> {
                    qty = mPrefix.groupValues[1]
                    unit = normalizeUnit(mPrefix.groupValues[2])
                    itemName = mPrefix.groupValues[3]
                }
                mSuffix != null -> {
                    itemName = mSuffix.groupValues[1]
                    qty = mSuffix.groupValues[2]
                    unit = normalizeUnit(mSuffix.groupValues[3])
                }
                mXPrefix != null -> {
                    qty = mXPrefix.groupValues[1]
                    unit = "pcs"
                    itemName = mXPrefix.groupValues[2]
                }
                mXSuffix != null -> {
                    itemName = mXSuffix.groupValues[1]
                    qty = mXSuffix.groupValues[2]
                    unit = "pcs"
                }
                mNumPrefix != null -> {
                    qty = mNumPrefix.groupValues[1]
                    unit = "pcs"
                    itemName = mNumPrefix.groupValues[2]
                }
                mNumSuffix != null -> {
                    itemName = mNumSuffix.groupValues[1]
                    qty = mNumSuffix.groupValues[2]
                    unit = "pcs"
                }
                else -> {
                    itemName = rawLine
                }
            }

            val cleanedName = itemName.trim().trim('-', ':', ',', '.').replace(Regex("\\s+"), " ")
            if (cleanedName.isBlank()) continue
            val catalogHit = findCatalogMatch(cleanedName)
            val finalName = catalogHit?.name ?: cleanedName.replaceFirstChar { it.uppercase() }
            val finalQty = qty ?: catalogHit?.defaultQty ?: "1"
            val finalUnit = unit ?: catalogHit?.defaultUnit ?: "pcs"
            val finalCategory = catalogHit?.category ?: "Other"

            result.add(
                GroceryChecklistItem(
                    id = UUID.randomUUID().toString(),
                    name = finalName,
                    quantity = finalQty,
                    unit = finalUnit,
                    category = finalCategory,
                    isChecked = false
                )
            )
        }
        return result
    }

    fun formatForShare(title: String, items: List<GroceryChecklistItem>): String {
        val header = title.trim().ifBlank { "Grocery List" }
        if (items.isEmpty()) return header
        val grouped = items.groupBy { it.category.ifBlank { "Other" } }
        return buildString {
            appendLine("*$header*")
            val order = (CATEGORIES.drop(1) + grouped.keys).distinct()
            order.forEach { cat ->
                val list = grouped[cat].orEmpty()
                if (list.isNotEmpty()) {
                    appendLine()
                    appendLine("_${cat}_")
                    list.forEach { item ->
                        val mark = if (item.isChecked) "✓" else "☐"
                        appendLine("$mark ${item.name} - ${item.qtyLabel}")
                    }
                }
            }
        }.trim()
    }
}
