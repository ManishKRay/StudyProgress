package com.example.ui.components

import com.example.data.model.GroceryChecklistItem
import com.example.data.model.TodoTaskItem
import java.util.UUID

data class GroceryCatalogEntry(
    val name: String,
    val category: String,
    val suggestedUnit: String = "pcs",
    val aliases: List<String> = emptyList()
)

data class GroceryParseReport(
    val items: List<GroceryChecklistItem>,
    val cleanedText: String,
    val autoFixes: List<String>,
    val mergedDuplicates: Int = 0
)

object GroceryCatalogHelper {
    const val CAT_ALL = "All"
    const val CAT_PULSES = "Pulses & Dal"
    const val CAT_MASALA = "Masala & Spices"
    const val CAT_ESSENTIALS = "Grains & Essentials"
    const val CAT_VEGETABLES = "Vegetables & Fruits"
    const val CAT_HOUSEHOLD = "Household & Puja"

    val CATEGORIES = listOf(
        CAT_ALL,
        CAT_PULSES,
        CAT_MASALA,
        CAT_ESSENTIALS,
        CAT_VEGETABLES,
        CAT_HOUSEHOLD
    )

    val UNITS = listOf("g", "kg", "ml", "L", "pcs", "pkt", "bunch", "dozen", "box", "bottle")

    /**
     * Comprehensive Indian grocery catalog with zero forced default quantities.
     * Quantities are remembered solely from the user's last saved choice per item.
     */
    val CATALOG: List<GroceryCatalogEntry> = listOf(
        // === PULSES, DAL & LEGUMES ===
        GroceryCatalogEntry("Moong Whole (Sabut Green)", CAT_PULSES, "kg", listOf("moong", "mung", "hara moong", "green moong", "sabut moong", "dal", "dala")),
        GroceryCatalogEntry("Moong Dal (Yellow Split)", CAT_PULSES, "kg", listOf("moong dal", "yellow moong", "dhuli moong", "mung dal", "moongdaal", "mungdaal", "moong", "dal", "dala")),
        GroceryCatalogEntry("Moong Dal (Chilka / Split Green)", CAT_PULSES, "kg", listOf("moong chilka", "hari moong dal", "split green moong", "moong dal chilka", "moong", "dal")),
        GroceryCatalogEntry("Toor Dal (Arhar)", CAT_PULSES, "kg", listOf("toor dal", "arhar dal", "tuvar dal", "tur dal", "toordal", "arhardal", "toor", "arhar", "tuvar", "dal", "dala", "pulse", "pulses")),
        GroceryCatalogEntry("Masoor Dal (Red Split)", CAT_PULSES, "kg", listOf("masoor dal", "masur dal", "masoordal", "masoor", "red dal", "lal masoor", "dal", "dala")),
        GroceryCatalogEntry("Masoor Whole (Brown / Sabut)", CAT_PULSES, "kg", listOf("sabut masoor", "kali masoor", "brown masoor", "whole masoor", "masoor whole", "dal")),
        GroceryCatalogEntry("Chana Dal", CAT_PULSES, "kg", listOf("chana dal", "chanadal", "bengal gram", "dal", "dala")),
        GroceryCatalogEntry("Urad Dal (White / Dhuli)", CAT_PULSES, "kg", listOf("urad dal", "uraddal", "dhuli urad", "urad", "white urad", "dal", "dala")),
        GroceryCatalogEntry("Urad Dal (Chilka / Black Split)", CAT_PULSES, "kg", listOf("urad chilka", "kali urad dal", "split black urad", "urad dal chilka", "dal")),
        GroceryCatalogEntry("Urad Whole (Sabut Black)", CAT_PULSES, "kg", listOf("sabut urad", "kali urad", "dal makhani", "black gram", "urad whole", "dal")),
        GroceryCatalogEntry("Mix Dal (Panchratna)", CAT_PULSES, "kg", listOf("mix dal", "mixed dal", "panchratna", "panchmel dal", "dal")),
        GroceryCatalogEntry("Rajma (Chitra)", CAT_PULSES, "kg", listOf("rajma", "chitra rajma", "kidney beans")),
        GroceryCatalogEntry("Rajma (Red / Jammu)", CAT_PULSES, "kg", listOf("lal rajma", "jammu rajma", "red rajma", "rajma")),
        GroceryCatalogEntry("Kabuli Chana (White Chickpeas)", CAT_PULSES, "kg", listOf("kabuli", "chhole", "chole", "white chana", "chickpea", "chickpeas")),
        GroceryCatalogEntry("Kala Chana (Black Chickpeas)", CAT_PULSES, "kg", listOf("kala chana", "black chana", "desi chana", "chana")),
        GroceryCatalogEntry("Roasted Chana (Bhuna Chana)", CAT_PULSES, "g", listOf("bhuna chana", "roasted chana", "chana")),
        GroceryCatalogEntry("Lobia (Black-Eyed Peas)", CAT_PULSES, "kg", listOf("lobia", "chawli", "rongi", "cowpea")),
        GroceryCatalogEntry("Moth Bean (Matki)", CAT_PULSES, "g", listOf("moth", "matki", "moth dal")),
        GroceryCatalogEntry("Horse Gram (Kulthi)", CAT_PULSES, "g", listOf("kulthi", "horse gram", "gahat")),
        GroceryCatalogEntry("Dried Green Peas (Hara Matar)", CAT_PULSES, "g", listOf("sukha matar", "dried green peas", "matar")),
        GroceryCatalogEntry("Dried White Peas (Vatana / Ragda)", CAT_PULSES, "g", listOf("vatana", "white peas", "safed matar", "ragda")),
        GroceryCatalogEntry("Groundnuts (Peanuts / Mungfali)", CAT_PULSES, "g", listOf("mungfali", "moongfali", "peanut", "peanuts", "groundnut")),
        GroceryCatalogEntry("Soya Chunks (Nutrela)", CAT_PULSES, "g", listOf("soya", "nutrela", "soyabean", "soya chunks")),
        GroceryCatalogEntry("Soya Granules", CAT_PULSES, "g", listOf("soya granules", "soya keema")),
        GroceryCatalogEntry("Besan (Gram Flour)", CAT_PULSES, "kg", listOf("besan", "gram flour", "fortune besan", "rajdhani besan", "tata sampann besan", "बेसन")),
        GroceryCatalogEntry("Poha (Thick / Flattened Rice)", CAT_PULSES, "kg", listOf("poha", "mota poha", "chivda")),
        GroceryCatalogEntry("Poha (Thin / Paper)", CAT_PULSES, "g", listOf("patla poha", "thin poha", "poha")),
        GroceryCatalogEntry("Daliya (Broken Wheat)", CAT_PULSES, "kg", listOf("daliya", "dalia", "broken wheat")),
        GroceryCatalogEntry("Sabudana (Sago)", CAT_PULSES, "g", listOf("sabudana", "sago", "tapioca")),
        GroceryCatalogEntry("Papad", CAT_PULSES, "pkt", listOf("papad", "lijjat", "papadum")),
        GroceryCatalogEntry("Moongodi / Urad Badi", CAT_PULSES, "g", listOf("badi", "vadi", "moongodi", "wari")),

        // === MASALA, WHOLE SPICES & PASTES ===
        GroceryCatalogEntry("Haldi (Turmeric Powder)", CAT_MASALA, "g", listOf("haldi", "turmeric", "masala", "malasala")),
        GroceryCatalogEntry("Lal Mirch (Red Chilli Powder)", CAT_MASALA, "g", listOf("lal mirch", "red chilli", "chilli powder", "mirch", "masala")),
        GroceryCatalogEntry("Kashmiri Red Chilli Powder", CAT_MASALA, "g", listOf("kashmiri mirch", "degi mirch", "kashmiri chilli", "masala")),
        GroceryCatalogEntry("Dhaniya Powder (Coriander)", CAT_MASALA, "g", listOf("dhaniya powder", "coriander powder", "dhaniya", "masala")),
        GroceryCatalogEntry("Jeera Powder (Roasted Cumin)", CAT_MASALA, "g", listOf("jeera powder", "roasted cumin", "bhuna jeera", "masala")),
        GroceryCatalogEntry("Kali Mirch Powder (Black Pepper)", CAT_MASALA, "g", listOf("kali mirch powder", "black pepper powder", "pepper")),
        GroceryCatalogEntry("Amchur (Dry Mango Powder)", CAT_MASALA, "g", listOf("amchur", "mango powder", "khatai")),
        GroceryCatalogEntry("Saunth (Dry Ginger Powder)", CAT_MASALA, "g", listOf("saunth", "sonth", "dry ginger powder")),
        GroceryCatalogEntry("Garam Masala", CAT_MASALA, "g", listOf("garam masala", "masala", "malasala")),
        GroceryCatalogEntry("Kitchen King Masala", CAT_MASALA, "g", listOf("kitchen king", "masala")),
        GroceryCatalogEntry("Sabzi Masala", CAT_MASALA, "g", listOf("sabzi masala", "subzi masala", "masala")),
        GroceryCatalogEntry("Chhole Masala", CAT_MASALA, "g", listOf("chhole masala", "chana masala", "chole masala", "masala")),
        GroceryCatalogEntry("Rajma Masala", CAT_MASALA, "g", listOf("rajma masala", "masala")),
        GroceryCatalogEntry("Dal Makhani Masala", CAT_MASALA, "g", listOf("dal makhani masala", "masala")),
        GroceryCatalogEntry("Shahi Paneer Masala", CAT_MASALA, "g", listOf("shahi paneer", "paneer masala", "masala")),
        GroceryCatalogEntry("Kadhai Paneer Masala", CAT_MASALA, "g", listOf("kadhai paneer", "kadai paneer", "masala")),
        GroceryCatalogEntry("Sambhar Masala", CAT_MASALA, "g", listOf("sambhar", "sambar", "masala")),
        GroceryCatalogEntry("Rasam Masala", CAT_MASALA, "g", listOf("rasam", "masala")),
        GroceryCatalogEntry("Pav Bhaji Masala", CAT_MASALA, "g", listOf("pav bhaji", "masala")),
        GroceryCatalogEntry("Chaat Masala", CAT_MASALA, "g", listOf("chaat", "chat masala", "masala")),
        GroceryCatalogEntry("Biryani / Pulao Masala", CAT_MASALA, "g", listOf("biryani", "pulao masala", "masala")),
        GroceryCatalogEntry("Tandoori Masala", CAT_MASALA, "g", listOf("tandoori", "masala")),
        GroceryCatalogEntry("Chicken Masala", CAT_MASALA, "g", listOf("chicken masala", "masala")),
        GroceryCatalogEntry("Meat / Mutton Masala", CAT_MASALA, "g", listOf("meat masala", "mutton masala", "masala")),
        GroceryCatalogEntry("Fish Masala", CAT_MASALA, "g", listOf("fish masala", "masala")),
        GroceryCatalogEntry("Pani Puri Masala", CAT_MASALA, "g", listOf("pani puri", "golgappa masala", "masala")),
        GroceryCatalogEntry("Jaljeera Masala", CAT_MASALA, "g", listOf("jaljeera", "masala")),
        GroceryCatalogEntry("Maggi Masala-ae-Magic", CAT_MASALA, "pkt", listOf("maggi masala", "masala magic", "masala")),
        GroceryCatalogEntry("Kasuri Methi", CAT_MASALA, "g", listOf("kasuri", "dried fenugreek", "methi")),
        GroceryCatalogEntry("Hing (Asafoetida)", CAT_MASALA, "g", listOf("hing", "asafoetida")),
        // Whole Spices (Khade Masale)
        GroceryCatalogEntry("Jeera (Cumin Seeds)", CAT_MASALA, "g", listOf("jeera", "jira", "cumin", "masala")),
        GroceryCatalogEntry("Shahi Jeera (Caraway)", CAT_MASALA, "g", listOf("shahi jeera", "black cumin", "masala")),
        GroceryCatalogEntry("Coriander Seeds (Sabut Dhaniya)", CAT_MASALA, "g", listOf("sabut dhaniya", "coriander seeds", "dhaniya")),
        GroceryCatalogEntry("Rai (Black Mustard Seeds)", CAT_MASALA, "g", listOf("rai", "black mustard", "sarso", "masala")),
        GroceryCatalogEntry("Pili Sarso (Yellow Mustard)", CAT_MASALA, "g", listOf("pili sarso", "yellow mustard", "sarso")),
        GroceryCatalogEntry("Saunf (Fennel Seeds)", CAT_MASALA, "g", listOf("saunf", "fennel", "sauf")),
        GroceryCatalogEntry("Ajwain (Carom Seeds)", CAT_MASALA, "g", listOf("ajwain", "carom")),
        GroceryCatalogEntry("Methi Dana (Fenugreek Seeds)", CAT_MASALA, "g", listOf("methi dana", "fenugreek seeds", "methi")),
        GroceryCatalogEntry("Kalonji (Nigella Seeds)", CAT_MASALA, "g", listOf("kalonji", "nigella", "mangrail")),
        GroceryCatalogEntry("Kali Mirch Whole (Peppercorns)", CAT_MASALA, "g", listOf("sabut kali mirch", "black pepper", "kali mirch")),
        GroceryCatalogEntry("Laung (Cloves)", CAT_MASALA, "g", listOf("laung", "long", "clove", "cloves")),
        GroceryCatalogEntry("Hari Elaichi (Green Cardamom)", CAT_MASALA, "g", listOf("elaichi", "chhoti elaichi", "cardamom", "green cardamom")),
        GroceryCatalogEntry("Badi Elaichi (Black Cardamom)", CAT_MASALA, "g", listOf("badi elaichi", "moti elaichi", "black cardamom")),
        GroceryCatalogEntry("Dalchini (Cinnamon)", CAT_MASALA, "g", listOf("dalchini", "cinnamon")),
        GroceryCatalogEntry("Tej Patta (Bay Leaf)", CAT_MASALA, "pkt", listOf("tej patta", "bay leaf")),
        GroceryCatalogEntry("Chakra Phool (Star Anise)", CAT_MASALA, "g", listOf("star anise", "chakra phool", "badiyan")),
        GroceryCatalogEntry("Jaiphal (Nutmeg)", CAT_MASALA, "g", listOf("jaiphal", "nutmeg")),
        GroceryCatalogEntry("Javitri (Mace)", CAT_MASALA, "g", listOf("javitri", "mace")),
        GroceryCatalogEntry("Dry Red Chilli (Sabut)", CAT_MASALA, "g", listOf("sukhi mirch", "dry chilli", "sabut lal mirch")),
        GroceryCatalogEntry("Khus Khus (Poppy Seeds)", CAT_MASALA, "g", listOf("khus khus", "poppy", "posto")),
        GroceryCatalogEntry("Safed Til (White Sesame)", CAT_MASALA, "g", listOf("til", "safed til", "sesame")),
        GroceryCatalogEntry("Kala Til (Black Sesame)", CAT_MASALA, "g", listOf("kala til", "black sesame")),
        GroceryCatalogEntry("Anardana (Dried Pomegranate)", CAT_MASALA, "g", listOf("anardana", "pomegranate seeds")),
        GroceryCatalogEntry("Dagad Phool (Stone Flower)", CAT_MASALA, "g", listOf("dagad phool", "stone flower")),
        GroceryCatalogEntry("Tamarind (Imli)", CAT_MASALA, "g", listOf("imli", "tamarind")),
        GroceryCatalogEntry("Kokum", CAT_MASALA, "g", listOf("kokum")),
        GroceryCatalogEntry("Ginger-Garlic Paste", CAT_MASALA, "g", listOf("ginger garlic paste", "adrak lahsun paste")),
        GroceryCatalogEntry("Baking Soda (Meetha Soda)", CAT_MASALA, "pkt", listOf("baking soda", "meetha soda")),
        GroceryCatalogEntry("Baking Powder", CAT_MASALA, "pkt", listOf("baking powder")),
        GroceryCatalogEntry("Vinegar (Sirka)", CAT_MASALA, "ml", listOf("vinegar", "sirka")),
        GroceryCatalogEntry("Soy Sauce", CAT_MASALA, "ml", listOf("soy sauce", "soya sauce")),
        GroceryCatalogEntry("Green / Red Chilli Sauce", CAT_MASALA, "ml", listOf("chilli sauce", "sauce")),
        GroceryCatalogEntry("Tomato Ketchup", CAT_MASALA, "bottle", listOf("ketchup", "tomato sauce")),

        // === GRAINS, ESSENTIALS, OILS, DRY FRUITS & DAIRY ===
        GroceryCatalogEntry("Salt (Namak / Iodized)", CAT_ESSENTIALS, "kg", listOf("salt", "namak", "tata salt")),
        GroceryCatalogEntry("Black Salt (Kala Namak)", CAT_ESSENTIALS, "g", listOf("kala namak", "black salt")),
        GroceryCatalogEntry("Rock Salt (Sendha Namak)", CAT_ESSENTIALS, "g", listOf("sendha", "sendha namak", "rock salt")),
        GroceryCatalogEntry("Sugar (Cheeni)", CAT_ESSENTIALS, "kg", listOf("sugar", "cheeni", "chini", "shakkar")),
        GroceryCatalogEntry("Brown Sugar", CAT_ESSENTIALS, "g", listOf("brown sugar")),
        GroceryCatalogEntry("Powdered Sugar / Boora", CAT_ESSENTIALS, "g", listOf("boora", "bura", "powdered sugar", "tagar")),
        GroceryCatalogEntry("Mishri (Rock Sugar)", CAT_ESSENTIALS, "g", listOf("mishri", "rock sugar")),
        GroceryCatalogEntry("Jaggery (Gur)", CAT_ESSENTIALS, "kg", listOf("gur", "jaggery", "gud")),
        GroceryCatalogEntry("Honey (Shahad)", CAT_ESSENTIALS, "bottle", listOf("honey", "shahad")),
        // Grains & Flours
        GroceryCatalogEntry("Wheat (Gehu)", CAT_ESSENTIALS, "kg", listOf("wheat", "gehu", "grain", "grains", "anaj")),
        GroceryCatalogEntry("Atta (Chakki Wheat Flour)", CAT_ESSENTIALS, "kg", listOf("atta", "wheat flour", "chakki atta", "grain", "grains")),
        GroceryCatalogEntry("Multigrain Atta", CAT_ESSENTIALS, "kg", listOf("multigrain atta", "atta", "grain")),
        GroceryCatalogEntry("Rice (Basmati)", CAT_ESSENTIALS, "kg", listOf("basmati", "rice", "chawal", "india gate", "daawat", "kohinoor", "grain", "grains", "anaj", "बासमती", "चावल")),
        GroceryCatalogEntry("Rice (Sona Masoori / Regular)", CAT_ESSENTIALS, "kg", listOf("sona masoori", "rice", "chawal", "grain", "grains", "anaj")),
        GroceryCatalogEntry("Kolam / Daily Rice", CAT_ESSENTIALS, "kg", listOf("kolam", "rice", "chawal", "grain")),
        GroceryCatalogEntry("Idli / Dosa Rice", CAT_ESSENTIALS, "kg", listOf("idli rice", "dosa rice", "rice", "grain")),
        GroceryCatalogEntry("Brown Rice", CAT_ESSENTIALS, "kg", listOf("brown rice", "rice", "grain", "grains")),
        GroceryCatalogEntry("Murmura (Puffed Rice)", CAT_ESSENTIALS, "g", listOf("murmura", "laiya", "puffed rice", "mamra")),
        GroceryCatalogEntry("Rice Flour (Chawal Atta)", CAT_ESSENTIALS, "g", listOf("rice flour", "chawal atta", "grain", "grains")),
        GroceryCatalogEntry("Bajra (Pearl Millet)", CAT_ESSENTIALS, "kg", listOf("bajra", "millet", "grain", "grains", "anaj")),
        GroceryCatalogEntry("Bajra Atta", CAT_ESSENTIALS, "kg", listOf("bajra atta", "grain")),
        GroceryCatalogEntry("Jowar (Sorghum)", CAT_ESSENTIALS, "kg", listOf("jowar", "sorghum", "millet", "grain", "grains", "anaj")),
        GroceryCatalogEntry("Jowar Atta", CAT_ESSENTIALS, "kg", listOf("jowar atta", "grain")),
        GroceryCatalogEntry("Ragi (Finger Millet)", CAT_ESSENTIALS, "kg", listOf("ragi", "nachni", "millet", "grain", "grains")),
        GroceryCatalogEntry("Ragi Atta", CAT_ESSENTIALS, "kg", listOf("ragi atta", "grain")),
        GroceryCatalogEntry("Makka Atta (Corn Flour)", CAT_ESSENTIALS, "g", listOf("makka", "maize", "corn flour", "grain", "grains")),
        GroceryCatalogEntry("Cornstarch (Ararot)", CAT_ESSENTIALS, "g", listOf("cornstarch", "corn flour", "ararot")),
        GroceryCatalogEntry("Barley (Jau)", CAT_ESSENTIALS, "g", listOf("barley", "jau", "grain", "grains")),
        GroceryCatalogEntry("Oats", CAT_ESSENTIALS, "g", listOf("oats", "grain", "grains")),
        GroceryCatalogEntry("Quinoa", CAT_ESSENTIALS, "g", listOf("quinoa", "grain", "grains")),
        GroceryCatalogEntry("Sattu (Roasted Chana Flour)", CAT_ESSENTIALS, "g", listOf("sattu", "rajdhani sattu", "chana sattu", "grain", "grains", "सत्तू")),
        GroceryCatalogEntry("Kuttu Atta (Buckwheat)", CAT_ESSENTIALS, "g", listOf("kuttu", "buckwheat", "vrat atta")),
        GroceryCatalogEntry("Singhara Atta (Water Chestnut)", CAT_ESSENTIALS, "g", listOf("singhara", "water chestnut flour")),
        GroceryCatalogEntry("Rajgira (Amaranth)", CAT_ESSENTIALS, "g", listOf("rajgira", "amaranth", "grain", "grains")),
        GroceryCatalogEntry("Sooji / Rava (Semolina)", CAT_ESSENTIALS, "g", listOf("sooji", "suji", "rava", "semolina", "grain")),
        GroceryCatalogEntry("Maida (Refined Flour)", CAT_ESSENTIALS, "g", listOf("maida", "all purpose flour", "grain")),
        GroceryCatalogEntry("Vermicelli (Sewai)", CAT_ESSENTIALS, "g", listOf("sewai", "sevai", "vermicelli")),
        GroceryCatalogEntry("Corn Flakes", CAT_ESSENTIALS, "g", listOf("corn flakes", "cereal", "grain")),
        GroceryCatalogEntry("Pasta / Macaroni", CAT_ESSENTIALS, "pkt", listOf("pasta", "macaroni")),
        GroceryCatalogEntry("Noodles (Maggi / Hakka)", CAT_ESSENTIALS, "pkt", listOf("noodles", "maggi", "hakka")),
        // Oils & Ghee
        GroceryCatalogEntry("Mustard Oil (Sarso Tel)", CAT_ESSENTIALS, "L", listOf("mustard oil", "sarso tel", "kachi ghani", "oil", "tel")),
        GroceryCatalogEntry("Sunflower / Refined Oil", CAT_ESSENTIALS, "L", listOf("refined oil", "sunflower", "fortune", "oil", "tel")),
        GroceryCatalogEntry("Groundnut / Peanut Oil", CAT_ESSENTIALS, "L", listOf("groundnut oil", "peanut oil", "mungfali tel", "oil", "tel")),
        GroceryCatalogEntry("Soybean Oil", CAT_ESSENTIALS, "L", listOf("soybean oil", "soya oil", "oil", "tel")),
        GroceryCatalogEntry("Rice Bran Oil", CAT_ESSENTIALS, "L", listOf("rice bran oil", "oil", "tel")),
        GroceryCatalogEntry("Coconut Oil (Nariyal Tel)", CAT_ESSENTIALS, "ml", listOf("coconut oil", "nariyal tel", "oil", "tel")),
        GroceryCatalogEntry("Olive Oil", CAT_ESSENTIALS, "ml", listOf("olive oil", "jaitun tel", "oil", "tel")),
        GroceryCatalogEntry("Sesame Oil (Til Tel)", CAT_ESSENTIALS, "ml", listOf("sesame oil", "til tel", "gingelly", "oil", "tel")),
        GroceryCatalogEntry("Desi Ghee", CAT_ESSENTIALS, "ml", listOf("ghee", "desi ghee", "cow ghee", "oil")),
        GroceryCatalogEntry("Vanaspati Ghee", CAT_ESSENTIALS, "kg", listOf("vanaspati", "dalda", "ghee")),
        // Dry Fruits & Nuts
        GroceryCatalogEntry("Almonds (Badam)", CAT_ESSENTIALS, "g", listOf("badam", "almond", "almonds", "dry fruit")),
        GroceryCatalogEntry("Cashews (Kaju)", CAT_ESSENTIALS, "g", listOf("kaju", "cashew", "cashews", "dry fruit")),
        GroceryCatalogEntry("Raisins (Kishmish)", CAT_ESSENTIALS, "g", listOf("kishmish", "raisin", "raisins", "dry fruit")),
        GroceryCatalogEntry("Walnuts (Akhrot)", CAT_ESSENTIALS, "g", listOf("akhrot", "walnut", "walnuts", "dry fruit")),
        GroceryCatalogEntry("Pistachios (Pista)", CAT_ESSENTIALS, "g", listOf("pista", "pistachio", "dry fruit")),
        GroceryCatalogEntry("Dates (Khajoor)", CAT_ESSENTIALS, "g", listOf("khajoor", "date", "dates", "dry fruit")),
        GroceryCatalogEntry("Figs (Anjeer)", CAT_ESSENTIALS, "g", listOf("anjeer", "fig", "figs", "dry fruit")),
        GroceryCatalogEntry("Makhana (Fox Nuts)", CAT_ESSENTIALS, "g", listOf("makhana", "fox nuts", "lotus seeds")),
        GroceryCatalogEntry("Desiccated Coconut (Nariyal Burada)", CAT_ESSENTIALS, "g", listOf("nariyal burada", "dry coconut", "kopra")),
        // Beverages, Dairy & Bakery
        GroceryCatalogEntry("Tea (Chai Patti)", CAT_ESSENTIALS, "g", listOf("tea", "chai", "chai patti", "tata tea", "tata tea gold", "tata tea premium", "red label", "taj mahal", "wagh bakri", "चाय", "टाटा टी")),
        GroceryCatalogEntry("Tata Tea Gold", CAT_ESSENTIALS, "kg", listOf("tata tea gold", "tata gold", "टाटा टी गोल्ड")),
        GroceryCatalogEntry("Tata Tea Premium", CAT_ESSENTIALS, "kg", listOf("tata tea premium", "tata premium", "टाटा टी प्रीमियम")),
        GroceryCatalogEntry("Red Label Tea", CAT_ESSENTIALS, "kg", listOf("red label", "brooke bond red label", "रेड लेबल")),
        GroceryCatalogEntry("Green Tea", CAT_ESSENTIALS, "pkt", listOf("green tea", "tea", "lipton", "tetley")),
        GroceryCatalogEntry("Coffee", CAT_ESSENTIALS, "g", listOf("coffee", "nescafe", "bru", "कॉफी")),
        GroceryCatalogEntry("Milk (Doodh)", CAT_ESSENTIALS, "L", listOf("milk", "doodh", "amul milk", "mother dairy", "दूध")),
        GroceryCatalogEntry("Milk Powder", CAT_ESSENTIALS, "g", listOf("milk powder", "dairy whitener", "amulya")),
        GroceryCatalogEntry("Curd (Dahi)", CAT_ESSENTIALS, "g", listOf("curd", "dahi", "yogurt", "दही")),
        GroceryCatalogEntry("Buttermilk (Chaach / Lassi)", CAT_ESSENTIALS, "pkt", listOf("chaach", "buttermilk", "lassi", "छाछ")),
        GroceryCatalogEntry("Paneer", CAT_ESSENTIALS, "g", listOf("paneer", "panneer", "amul paneer", "mother dairy paneer", "पनीर")),
        GroceryCatalogEntry("Butter (Makhan)", CAT_ESSENTIALS, "g", listOf("butter", "makhan", "amul butter", "मक्खन")),
        GroceryCatalogEntry("Cheese", CAT_ESSENTIALS, "pkt", listOf("cheese", "amul cheese", "चीज़")),
        GroceryCatalogEntry("Bread", CAT_ESSENTIALS, "pkt", listOf("bread", "ब्रेड")),
        GroceryCatalogEntry("Pav / Bun", CAT_ESSENTIALS, "pkt", listOf("pav", "bun")),
        GroceryCatalogEntry("Eggs (Ande)", CAT_ESSENTIALS, "dozen", listOf("egg", "eggs", "anda", "ande", "अंडा", "अंडे")),
        GroceryCatalogEntry("Biscuits", CAT_ESSENTIALS, "pkt", listOf("biscuit", "biscuits", "cookie", "parle", "britannia", "बिस्किट")),
        GroceryCatalogEntry("Noodles (Maggi / Yippee)", CAT_ESSENTIALS, "pkt", listOf("maggi", "noodles", "yippee", "मैगी")),
        GroceryCatalogEntry("Rusk / Toast", CAT_ESSENTIALS, "pkt", listOf("rusk", "toast")),
        GroceryCatalogEntry("Namkeen / Bhujia", CAT_ESSENTIALS, "pkt", listOf("namkeen", "bhujia", "mixture", "haldiram")),
        GroceryCatalogEntry("Pickle (Achar)", CAT_ESSENTIALS, "bottle", listOf("achar", "pickle", "अचार")),
        GroceryCatalogEntry("Jam", CAT_ESSENTIALS, "bottle", listOf("jam")),

        // === VEGETABLES, GREENS & FRUITS ===
        GroceryCatalogEntry("Potato (Aloo)", CAT_VEGETABLES, "kg", listOf("aloo", "alu", "potato", "potatoes", "veg", "vegetable")),
        GroceryCatalogEntry("Onion (Pyaz)", CAT_VEGETABLES, "kg", listOf("pyaz", "pyaaz", "onion", "onions", "veg")),
        GroceryCatalogEntry("Tomato (Tamatar)", CAT_VEGETABLES, "kg", listOf("tamatar", "tomato", "tomatoes", "veg")),
        GroceryCatalogEntry("Ginger (Adrak)", CAT_VEGETABLES, "g", listOf("adrak", "ginger")),
        GroceryCatalogEntry("Garlic (Lahsun)", CAT_VEGETABLES, "g", listOf("lahsun", "lehsun", "garlic")),
        GroceryCatalogEntry("Green Chilli (Hari Mirch)", CAT_VEGETABLES, "g", listOf("hari mirch", "green chilli", "chilli")),
        GroceryCatalogEntry("Coriander Leaves (Hara Dhaniya)", CAT_VEGETABLES, "bunch", listOf("hara dhaniya", "coriander", "dhaniya patta", "cilantro")),
        GroceryCatalogEntry("Mint Leaves (Pudina)", CAT_VEGETABLES, "bunch", listOf("pudina", "mint")),
        GroceryCatalogEntry("Curry Leaves (Kadi Patta)", CAT_VEGETABLES, "bunch", listOf("kadi patta", "curry leaves", "meetha neem")),
        GroceryCatalogEntry("Lemon (Nimbu)", CAT_VEGETABLES, "pcs", listOf("nimbu", "lemon", "lime")),
        GroceryCatalogEntry("Carrot (Gajar)", CAT_VEGETABLES, "kg", listOf("gajar", "carrot")),
        GroceryCatalogEntry("Cauliflower (Phool Gobhi)", CAT_VEGETABLES, "pcs", listOf("gobhi", "gobi", "cauliflower", "phool gobhi")),
        GroceryCatalogEntry("Cabbage (Patta Gobhi)", CAT_VEGETABLES, "pcs", listOf("patta gobhi", "band gobhi", "cabbage")),
        GroceryCatalogEntry("Brinjal (Baingan)", CAT_VEGETABLES, "kg", listOf("baingan", "brinjal", "eggplant")),
        GroceryCatalogEntry("Ladyfinger (Bhindi)", CAT_VEGETABLES, "g", listOf("bhindi", "okra", "ladyfinger")),
        GroceryCatalogEntry("Bottle Gourd (Lauki / Ghiya)", CAT_VEGETABLES, "pcs", listOf("lauki", "ghiya", "bottle gourd")),
        GroceryCatalogEntry("Bitter Gourd (Karela)", CAT_VEGETABLES, "g", listOf("karela", "bitter gourd")),
        GroceryCatalogEntry("Ridge Gourd (Tori / Turai)", CAT_VEGETABLES, "g", listOf("tori", "turai", "ridge gourd")),
        GroceryCatalogEntry("Tinda (Apple Gourd)", CAT_VEGETABLES, "g", listOf("tinda", "apple gourd")),
        GroceryCatalogEntry("Pointed Gourd (Parwal)", CAT_VEGETABLES, "g", listOf("parwal", "parval", "pointed gourd")),
        GroceryCatalogEntry("Ivy Gourd (Kundru / Tindora)", CAT_VEGETABLES, "g", listOf("kundru", "tindora", "tendli")),
        GroceryCatalogEntry("Colocasia (Arbi)", CAT_VEGETABLES, "g", listOf("arbi", "arvi", "taro")),
        GroceryCatalogEntry("Elephant Foot Yam (Jimikand / Suran)", CAT_VEGETABLES, "g", listOf("jimikand", "suran", "yam")),
        GroceryCatalogEntry("Spinach (Palak)", CAT_VEGETABLES, "bunch", listOf("palak", "spinach")),
        GroceryCatalogEntry("Fenugreek Leaves (Methi)", CAT_VEGETABLES, "bunch", listOf("hari methi", "methi leaves", "methi")),
        GroceryCatalogEntry("Bathua", CAT_VEGETABLES, "bunch", listOf("bathua")),
        GroceryCatalogEntry("Mustard Greens (Sarson Saag)", CAT_VEGETABLES, "bunch", listOf("sarson saag", "saag")),
        GroceryCatalogEntry("Green Peas (Matar)", CAT_VEGETABLES, "g", listOf("matar", "peas", "green peas")),
        GroceryCatalogEntry("Capsicum (Shimla Mirch)", CAT_VEGETABLES, "g", listOf("shimla", "capsicum", "bell pepper")),
        GroceryCatalogEntry("Cucumber (Kheera)", CAT_VEGETABLES, "g", listOf("kheera", "cucumber", "kakdi")),
        GroceryCatalogEntry("Beetroot (Chukandar)", CAT_VEGETABLES, "g", listOf("beetroot", "chukandar")),
        GroceryCatalogEntry("Radish (Muli)", CAT_VEGETABLES, "g", listOf("muli", "mooli", "radish")),
        GroceryCatalogEntry("French Beans", CAT_VEGETABLES, "g", listOf("beans", "fansi")),
        GroceryCatalogEntry("Cluster Beans (Gawar Phali)", CAT_VEGETABLES, "g", listOf("gawar", "guar phali")),
        GroceryCatalogEntry("Drumstick (Sahjan)", CAT_VEGETABLES, "pcs", listOf("sahjan", "drumstick", "moringa")),
        GroceryCatalogEntry("Pumpkin (Kaddu)", CAT_VEGETABLES, "kg", listOf("kaddu", "pumpkin")),
        GroceryCatalogEntry("Sweet Corn (Bhutta)", CAT_VEGETABLES, "pcs", listOf("corn", "bhutta", "sweet corn")),
        GroceryCatalogEntry("Mushroom", CAT_VEGETABLES, "pkt", listOf("mushroom")),
        GroceryCatalogEntry("Spring Onion (Hara Pyaz)", CAT_VEGETABLES, "bunch", listOf("spring onion", "hara pyaz")),
        GroceryCatalogEntry("Raw Banana (Kachcha Kela)", CAT_VEGETABLES, "pcs", listOf("kachcha kela", "raw banana")),
        GroceryCatalogEntry("Raw Mango (Kairi)", CAT_VEGETABLES, "g", listOf("kairi", "raw mango", "kachcha aam")),
        // Common Fruits
        GroceryCatalogEntry("Banana (Kela)", CAT_VEGETABLES, "dozen", listOf("banana", "kela", "fruit")),
        GroceryCatalogEntry("Apple (Seb)", CAT_VEGETABLES, "kg", listOf("apple", "seb", "fruit")),
        GroceryCatalogEntry("Orange (Santra)", CAT_VEGETABLES, "kg", listOf("orange", "santra", "fruit")),
        GroceryCatalogEntry("Papaya (Papita)", CAT_VEGETABLES, "pcs", listOf("papaya", "papita", "fruit")),
        GroceryCatalogEntry("Mango (Aam)", CAT_VEGETABLES, "kg", listOf("mango", "aam", "fruit")),
        GroceryCatalogEntry("Pomegranate (Anar)", CAT_VEGETABLES, "kg", listOf("pomegranate", "anar", "fruit")),
        GroceryCatalogEntry("Grapes (Angoor)", CAT_VEGETABLES, "g", listOf("grapes", "angoor", "fruit")),
        GroceryCatalogEntry("Guava (Amrood)", CAT_VEGETABLES, "kg", listOf("guava", "amrood", "fruit")),
        GroceryCatalogEntry("Watermelon (Tarbooz)", CAT_VEGETABLES, "pcs", listOf("watermelon", "tarbooz", "fruit")),

        // === HOUSEHOLD, PERSONAL CARE & PUJA ===
        GroceryCatalogEntry("Bath Soap (Sabun)", CAT_HOUSEHOLD, "pcs", listOf("soap", "sabun", "dove", "lux", "lifebuoy", "dettol soap", "pears", "cinthol", "santoor", "साबुन")),
        GroceryCatalogEntry("Handwash", CAT_HOUSEHOLD, "bottle", listOf("handwash", "dettol handwash", "savlon", "lifebuoy handwash", "हैंडवॉश")),
        GroceryCatalogEntry("Body Wash / Shower Gel", CAT_HOUSEHOLD, "bottle", listOf("body wash", "shower gel", "nivea", "dove body wash")),
        GroceryCatalogEntry("Detergent Powder", CAT_HOUSEHOLD, "kg", listOf("detergent", "surf", "surf excel", "ariel", "tide", "rin", "ghadi", "wheel", "nirma", "henko", "washing powder", "सर्फ", "सर्फ एक्सेल", "डिटर्जेंट")),
        GroceryCatalogEntry("Detergent Bar", CAT_HOUSEHOLD, "pcs", listOf("detergent bar", "rin bar", "tide bar", "ghadi bar", "washing soap", "surf bar")),
        GroceryCatalogEntry("Liquid Detergent", CAT_HOUSEHOLD, "bottle", listOf("liquid detergent", "surf excel matic", "ariel matic", "ezee", "genteel")),
        GroceryCatalogEntry("Fabric Softener", CAT_HOUSEHOLD, "bottle", listOf("comfort", "softener", "softtouch", "fabric conditioner")),
        GroceryCatalogEntry("Stain Remover (Vanish)", CAT_HOUSEHOLD, "bottle", listOf("vanish", "stain remover", "ala", "bleach")),
        GroceryCatalogEntry("Dishwash Bar", CAT_HOUSEHOLD, "pcs", listOf("dishwash bar", "vim", "vim bar", "exo", "pril bar", "bartan soap", "विम")),
        GroceryCatalogEntry("Dishwash Liquid", CAT_HOUSEHOLD, "bottle", listOf("dishwash liquid", "vim liquid", "pril liquid", "pril", "exo liquid", "विम लिक्विड")),
        GroceryCatalogEntry("Scrubber / Steel Wool", CAT_HOUSEHOLD, "pcs", listOf("scrubber", "sponge", "scotch brite", "scotch-brite", "junna")),
        GroceryCatalogEntry("Brass/Copper Cleaner (Pitambari)", CAT_HOUSEHOLD, "pkt", listOf("pitambari", "brass cleaner")),
        GroceryCatalogEntry("Floor Cleaner", CAT_HOUSEHOLD, "bottle", listOf("phenyl", "lizol", "domex", "floor cleaner", "dettol floor", "फिनाइल", "लाइज़ोल")),
        GroceryCatalogEntry("Toilet Cleaner", CAT_HOUSEHOLD, "bottle", listOf("harpic", "domex toilet", "toilet cleaner", "sanifresh", "हारपिक")),
        GroceryCatalogEntry("Glass / Surface Cleaner", CAT_HOUSEHOLD, "bottle", listOf("colin", "glass cleaner", "surface cleaner", "mr muscle")),
        GroceryCatalogEntry("Bathroom / Tile Cleaner", CAT_HOUSEHOLD, "bottle", listOf("harpic bathroom", "tile cleaner")),
        GroceryCatalogEntry("Disinfectant Liquid", CAT_HOUSEHOLD, "bottle", listOf("dettol", "savlon liquid", "antiseptic", "डेटॉल")),
        GroceryCatalogEntry("Air Freshener (Odonil)", CAT_HOUSEHOLD, "pkt", listOf("odonil", "air freshener", "room freshener", "godrej aer")),
        GroceryCatalogEntry("Insect Spray (Hit)", CAT_HOUSEHOLD, "bottle", listOf("hit", "mortein spray", "cockroach spray", "mosquito spray")),
        GroceryCatalogEntry("Toothpaste", CAT_HOUSEHOLD, "pcs", listOf("toothpaste", "paste", "colgate", "pepsodent", "sensodyne", "closeup", "close-up", "dabur red", "टूथपेस्ट", "कोलगेट")),
        GroceryCatalogEntry("Toothbrush", CAT_HOUSEHOLD, "pcs", listOf("toothbrush", "brush", "oral-b", "colgate brush", "टूथब्रश")),
        GroceryCatalogEntry("Mouthwash", CAT_HOUSEHOLD, "bottle", listOf("mouthwash", "listerine", "colgate plax")),
        GroceryCatalogEntry("Shampoo", CAT_HOUSEHOLD, "bottle", listOf("shampoo", "clinic plus", "head and shoulders", "head & shoulders", "pantene", "sunsilk", "tresemme", "dove shampoo", "शैम्पू")),
        GroceryCatalogEntry("Hair Conditioner", CAT_HOUSEHOLD, "bottle", listOf("conditioner", "hair conditioner")),
        GroceryCatalogEntry("Hair Oil", CAT_HOUSEHOLD, "bottle", listOf("hair oil", "parachute", "dabur amla", "bajaj almond", "navratna", "तेल")),
        GroceryCatalogEntry("Face Wash", CAT_HOUSEHOLD, "pcs", listOf("face wash", "garnier", "himalaya face wash", "ponds", "nivea face wash")),
        GroceryCatalogEntry("Body Lotion / Cream", CAT_HOUSEHOLD, "bottle", listOf("lotion", "vaseline", "nivea", "boroplus", "ponds cream")),
        GroceryCatalogEntry("Talcum Powder", CAT_HOUSEHOLD, "bottle", listOf("talc", "powder", "ponds powder", "dermicool", "navratna powder")),
        GroceryCatalogEntry("Deodorant / Perfume", CAT_HOUSEHOLD, "bottle", listOf("deo", "deodorant", "fogg", "nivea deo", "wild stone", "engage")),
        GroceryCatalogEntry("Shaving Foam / Gel / Razor", CAT_HOUSEHOLD, "pcs", listOf("gillette", "shaving foam", "razor", "blade")),
        GroceryCatalogEntry("Sanitary Pads", CAT_HOUSEHOLD, "pkt", listOf("whisper", "stayfree", "sofy", "sanitary pad", "pads")),
        GroceryCatalogEntry("Toilet Paper Roll", CAT_HOUSEHOLD, "pkt", listOf("toilet paper", "tissue roll")),
        GroceryCatalogEntry("Tissue Paper", CAT_HOUSEHOLD, "pkt", listOf("tissue", "napkin")),
        GroceryCatalogEntry("Kitchen Towel Roll", CAT_HOUSEHOLD, "pkt", listOf("kitchen roll", "paper towel")),
        GroceryCatalogEntry("Garbage Bags", CAT_HOUSEHOLD, "pkt", listOf("garbage bag", "dustbin bag")),
        GroceryCatalogEntry("Aluminium Foil", CAT_HOUSEHOLD, "pkt", listOf("foil", "aluminium foil")),
        GroceryCatalogEntry("Matchbox (Machis)", CAT_HOUSEHOLD, "pkt", listOf("matchbox", "machis")),
        GroceryCatalogEntry("Candles (Mombatti)", CAT_HOUSEHOLD, "pkt", listOf("candle", "candles", "mombatti")),
        GroceryCatalogEntry("Mosquito Repellent", CAT_HOUSEHOLD, "pcs", listOf("all out", "good knight", "mosquito")),
        GroceryCatalogEntry("Agarbatti (Incense)", CAT_HOUSEHOLD, "pkt", listOf("agarbatti", "incense")),
        GroceryCatalogEntry("Dhoop", CAT_HOUSEHOLD, "pkt", listOf("dhoop")),
        GroceryCatalogEntry("Camphor (Kapur)", CAT_HOUSEHOLD, "pkt", listOf("kapur", "camphor")),
        GroceryCatalogEntry("Cotton Wicks (Batti)", CAT_HOUSEHOLD, "pkt", listOf("batti", "cotton wick", "puja")),
        GroceryCatalogEntry("Puja Oil (Til / Diya Oil)", CAT_HOUSEHOLD, "bottle", listOf("diya oil", "puja oil"))
    )

    val QUICK_ESSENTIALS_NAMES = listOf(
        "Salt (Namak / Iodized)",
        "Sugar (Cheeni)",
        "Wheat (Gehu)",
        "Atta (Chakki Wheat Flour)",
        "Rice (Basmati)",
        "Toor Dal (Arhar)",
        "Moong Dal (Yellow Split)",
        "Moong Whole (Sabut Green)",
        "Haldi (Turmeric Powder)",
        "Lal Mirch (Red Chilli Powder)",
        "Dhaniya Powder (Coriander)",
        "Garam Masala",
        "Potato (Aloo)",
        "Onion (Pyaz)",
        "Tomato (Tamatar)"
    )

    val MONTHLY_PANTRY_NAMES = listOf(
        "Mustard Oil (Sarso Tel)",
        "Sunflower / Refined Oil",
        "Desi Ghee",
        "Salt (Namak / Iodized)",
        "Sugar (Cheeni)",
        "Atta (Chakki Wheat Flour)",
        "Rice (Basmati)",
        "Sooji / Rava (Semolina)",
        "Poha (Thick / Flattened Rice)",
        "Tea (Chai Patti)",
        "Toor Dal (Arhar)",
        "Moong Whole (Sabut Green)",
        "Moong Dal (Yellow Split)",
        "Masoor Dal (Red Split)",
        "Chana Dal",
        "Urad Dal (White / Dhuli)",
        "Rajma (Chitra)",
        "Kabuli Chana (White Chickpeas)",
        "Besan (Gram Flour)",
        "Haldi (Turmeric Powder)",
        "Lal Mirch (Red Chilli Powder)",
        "Dhaniya Powder (Coriander)",
        "Garam Masala",
        "Jeera (Cumin Seeds)",
        "Rai (Black Mustard Seeds)",
        "Kali Mirch Whole (Peppercorns)",
        "Hing (Asafoetida)",
        "Kitchen King Masala",
        "Kasuri Methi"
    )

    const val DEFAULT_MASALA_PLACE = "Sarai"
    const val ANY_STORE_LABEL = "Any Store"
    val SUGGESTED_MARKET_PLACES = listOf(
        "Reliance Smart",
        "Vishal Mega Mart",
        "DMart",
        "Amazon Fresh",
        "Flipkart Minutes",
        "Zepto",
        "Blinkit",
        "Swiggy Instamart",
        "BigBasket",
        "Sarai",
        "Mandi",
        "Wholesale",
        "Kirana"
    )

    fun keyFor(name: String): String = name.trim().lowercase()

    fun encodeLastQty(quantity: String, unit: String): String =
        "${quantity.trim()}|${unit.trim()}"

    fun decodeLastQty(encoded: String?): Pair<String, String>? {
        if (encoded.isNullOrBlank()) return null
        val parts = encoded.split("|", limit = 2)
        val q = parts.getOrNull(0)?.trim().orEmpty()
        if (q.isBlank()) return null
        val u = parts.getOrNull(1)?.trim().orEmpty()
        return q to u
    }

    fun formatLastQty(lastQuantities: Map<String, String>, name: String): String? {
        val (q, u) = decodeLastQty(lastQuantities[keyFor(name)]) ?: return null
        return if (u.isNotBlank()) "$q $u" else q
    }

    fun placeForItem(lastPlaces: Map<String, String>, name: String): String? =
        lastPlaces[keyFor(name)]?.trim()?.takeIf { it.isNotBlank() }

    fun recordLastQuantities(
        existing: Map<String, String>,
        items: List<GroceryChecklistItem>
    ): Map<String, String> {
        val updated = existing.toMutableMap()
        items.forEach { item ->
            val q = item.quantity.trim()
            if (q.isNotBlank()) {
                updated[keyFor(item.name)] = encodeLastQty(q, item.unit)
            }
        }
        return updated
    }

    fun recordLastPlaces(
        existing: Map<String, String>,
        items: List<GroceryChecklistItem>
    ): Map<String, String> {
        val updated = existing.toMutableMap()
        items.forEach { item ->
            val place = item.preferredPlace.trim()
            if (place.isNotBlank()) {
                updated[keyFor(item.name)] = place
            }
        }
        return updated
    }

    /**
     * Ordered unique list of market/place suggestions. Always puts "Sarai" first for Masala & Spices,
     * followed by saved GPS places, common markets, and any custom places already used on items.
     */
    fun placeSuggestions(
        savedPlaceNames: List<String> = emptyList(),
        items: List<GroceryChecklistItem> = emptyList(),
        category: String = CAT_ALL
    ): List<String> {
        val ordered = LinkedHashMap<String, String>()
        fun add(raw: String) {
            val clean = raw.trim()
            if (clean.isNotBlank() && !clean.equals(ANY_STORE_LABEL, ignoreCase = true)) {
                ordered.putIfAbsent(clean.lowercase(), clean)
            }
        }
        if (category == CAT_MASALA) add(DEFAULT_MASALA_PLACE)
        savedPlaceNames.forEach(::add)
        SUGGESTED_MARKET_PLACES.forEach(::add)
        items.forEach { add(it.preferredPlace) }
        return ordered.values.toList()
    }

    /**
     * Tags Masala & Spices items with the given cheap market (default: Sarai).
     * Returns updated list and count of newly tagged items.
     */
    fun tagMasalaItemsWithPlace(
        items: List<GroceryChecklistItem>,
        place: String = DEFAULT_MASALA_PLACE,
        onlyUnset: Boolean = true
    ): Pair<List<GroceryChecklistItem>, Int> {
        val cleanPlace = place.trim().ifBlank { DEFAULT_MASALA_PLACE }
        var changed = 0
        val updated = items.map { item ->
            val isMasala = item.category == CAT_MASALA ||
                findCatalogMatch(item.name)?.category == CAT_MASALA
            val shouldUpdate = isMasala && if (onlyUnset) item.preferredPlace.isBlank() else !item.preferredPlace.equals(cleanPlace, ignoreCase = true)
            if (shouldUpdate) {
                changed++
                item.copy(preferredPlace = cleanPlace)
            } else {
                item
            }
        }
        return updated to changed
    }

    fun groupItemsByPlace(items: List<GroceryChecklistItem>): List<Pair<String, List<GroceryChecklistItem>>> {
        if (items.isEmpty()) return emptyList()
        val displayNames = LinkedHashMap<String, String>()
        val buckets = LinkedHashMap<String, MutableList<GroceryChecklistItem>>()
        items.forEach { item ->
            val label = item.preferredPlace.trim().ifBlank { ANY_STORE_LABEL }
            val key = label.lowercase()
            displayNames.putIfAbsent(key, label)
            buckets.getOrPut(key) { mutableListOf() }.add(item)
        }
        val anyKey = ANY_STORE_LABEL.lowercase()
        return buckets.entries
            .sortedWith(
                compareBy(
                    { it.key == anyKey },
                    { !it.key.equals(DEFAULT_MASALA_PLACE, ignoreCase = true) },
                    { displayNames[it.key].orEmpty().lowercase() }
                )
            )
            .map { (key, list) -> displayNames[key].orEmpty() to list.toList() }
    }

    fun itemsForPlaceAlert(placeName: String, tasks: List<TodoTaskItem>): List<GroceryChecklistItem> {
        val target = placeName.trim()
        if (target.isBlank()) return emptyList()
        return tasks
            .filter { !it.isDone }
            .flatMap { it.checklistItems }
            .filter { !it.isChecked && it.preferredPlace.equals(target, ignoreCase = true) }
            .distinctBy { it.name.lowercase() }
    }

    /**
     * Smart + / - quantity stepping respecting unit scale (g/ml vs kg/L vs pcs/pkt).
     * Stepping down to <= 0 returns "" (unset) so no artificial default is forced.
     */
    fun stepQuantity(currentQty: String, unit: String, deltaSign: Int): String {
        val dir = if (deltaSign >= 0) 1.0 else -1.0
        val cur = currentQty.trim().toDoubleOrNull() ?: 0.0
        val u = unit.trim().lowercase()
        val step = when (u) {
            "g", "gm", "gms", "ml" -> if (cur > 0 && cur < 50) 25.0 else 50.0
            "kg", "l" -> 0.5
            else -> 1.0
        }
        val next = cur + dir * step
        if (next <= 0.0001) return ""
        return if (next % 1.0 == 0.0) {
            next.toInt().toString()
        } else {
            "%.1f".format(next).trimEnd('0').trimEnd('.')
        }
    }

    private fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            "%.2f".format(value).trimEnd('0').trimEnd('.')
        }

    fun searchCatalog(query: String, category: String = CAT_ALL): List<GroceryCatalogEntry> {
        val q = applyHinglishTypos(query.trim().lowercase())
        return CATALOG.filter { entry ->
            val catMatch = category == CAT_ALL || entry.category == category
            val qMatch = q.isBlank() ||
                entry.name.lowercase().contains(q) ||
                entry.category.lowercase().contains(q) ||
                entry.aliases.any { it.contains(q) }
            catMatch && qMatch
        }
    }

    private val typoReplacements: List<Pair<Regex, String>> = listOf(
        Regex("""\b(?:alooo+|aalu|aalo|potatos)\b""") to "aloo",
        Regex("""\b(?:piyaz|pyaj|piyaj|onions)\b""") to "pyaz",
        Regex("""\b(?:tamater|tmatar|tomatos|tomatoes)\b""") to "tamatar",
        Regex("""\b(?:hldi|turmic|turmerik)\b""") to "haldi",
        Regex("""\b(?:nmk|namk)\b""") to "namak",
        Regex("""\b(?:sgr|sugr|chini)\b""") to "sugar",
        Regex("""\b(?:dhal|daal|dala)\b""") to "dal",
        Regex("""\b(?:moongdaal|mungdal|mungdaal)\b""") to "moong dal",
        Regex("""\b(?:toordal|turdal|arhardal)\b""") to "toor dal",
        Regex("""\b(?:masoordal|masurdal|masur)\b""") to "masoor dal",
        Regex("""\b(?:chanadal)\b""") to "chana dal",
        Regex("""\b(?:uraddal)\b""") to "urad dal",
        Regex("""\b(?:malasala|maslaa+|msala)\b""") to "masala",
        Regex("""\b(?:srso|sarson)\b""") to "sarso",
        Regex("""\b(?:jeer|jira)\b""") to "jeera",
        Regex("""\b(?:dhania|dhniya)\b""") to "dhaniya",
        Regex("""\b(?:lahsan|lehsan|lehsun)\b""") to "lahsun",
        Regex("""\b(?:adrk)\b""") to "adrak",
        Regex("""\b(?:nmbu|nibu)\b""") to "nimbu",
        Regex("""\b(?:mirchi|mirchh)\b""") to "mirch",
        Regex("""\b(?:chwl|chaval)\b""") to "chawal",
        Regex("""\b(?:aata)\b""") to "atta",
        Regex("""\b(?:ghee+|ghii)\b""") to "ghee"
    )

    private fun applyHinglishTypos(input: String): String {
        var out = input
        for ((regex, replacement) in typoReplacements) {
            out = out.replace(regex, replacement)
        }
        return out.replace(Regex("""\s+"""), " ").trim()
    }

    fun findCatalogMatch(name: String): GroceryCatalogEntry? {
        val rawNorm = name.trim().lowercase().replace(Regex("""\s+"""), " ")
        if (rawNorm.isBlank()) return null
        val norm = applyHinglishTypos(rawNorm)
        val candidates = listOf(rawNorm, norm).distinct()

        // 1. Exact name or alias match
        for (q in candidates) {
            CATALOG.firstOrNull { entry ->
                entry.name.lowercase() == q || entry.aliases.any { it == q }
            }?.let { return it }
        }

        // 2. Name starts with query (prefer shortest matching canonical name)
        for (q in candidates) {
            if (q.length >= 3) {
                CATALOG.filter { it.name.lowercase().startsWith(q) }
                    .minByOrNull { it.name.length }
                    ?.let { return it }
            }
        }

        // 3. Name contains query
        for (q in candidates) {
            if (q.length >= 4) {
                CATALOG.filter { it.name.lowercase().contains(q) }
                    .minByOrNull { it.name.length }
                    ?.let { return it }
            }
        }

        // 4. Specific alias / token-overlap match (avoid generic <= 3 char aliases hijacking multi-word queries)
        for (q in candidates) {
            if (q.length >= 4) {
                val queryTokens = q.split(" ").filter { it.length >= 3 }.toSet()
                val best = CATALOG.mapNotNull { entry ->
                    val entryText = (entry.name + " " + entry.aliases.joinToString(" ")).lowercase()
                    val tokenHits = if (queryTokens.size >= 2) {
                        queryTokens.count { tok -> entryText.contains(tok) }
                    } else 0
                    val aliasMatchLen = entry.aliases
                        .filter { alias ->
                            alias.contains(q) || (alias.length >= 5 && q.contains(alias))
                        }
                        .maxOfOrNull { minOf(it.length, q.length) }
                    if (tokenHits >= 2 || aliasMatchLen != null) {
                        val nameTokenHits = queryTokens.count { tok -> entry.name.lowercase().contains(tok) }
                        Triple(entry, tokenHits * 100 + nameTokenHits * 20, aliasMatchLen ?: 0)
                    } else null
                }.maxWithOrNull(compareBy({ it.second }, { it.third }))
                if (best != null) return best.first
            }
        }

        return null
    }

    /**
     * Converts a catalog entry into a checklist item using ONLY the user's remembered last quantity & place.
     * If no previous quantity was saved, quantity stays empty ("") ready for + / input.
     */
    fun toChecklistItem(
        entry: GroceryCatalogEntry,
        lastQuantities: Map<String, String> = emptyMap(),
        lastPlaces: Map<String, String> = emptyMap()
    ): GroceryChecklistItem {
        val remembered = decodeLastQty(lastQuantities[keyFor(entry.name)])
        val rememberedPlace = placeForItem(lastPlaces, entry.name).orEmpty()
        return GroceryChecklistItem(
            id = UUID.randomUUID().toString(),
            name = entry.name,
            quantity = remembered?.first.orEmpty(),
            unit = remembered?.second?.ifBlank { entry.suggestedUnit } ?: entry.suggestedUnit,
            category = entry.category,
            isChecked = false,
            preferredPlace = rememberedPlace
        )
    }

    fun essentialsStarterPack(
        lastQuantities: Map<String, String> = emptyMap(),
        lastPlaces: Map<String, String> = emptyMap()
    ): List<GroceryChecklistItem> =
        QUICK_ESSENTIALS_NAMES.mapNotNull { target ->
            CATALOG.firstOrNull { it.name == target }?.let { toChecklistItem(it, lastQuantities, lastPlaces) }
        }

    fun monthlyPantryPack(
        lastQuantities: Map<String, String> = emptyMap(),
        lastPlaces: Map<String, String> = emptyMap()
    ): List<GroceryChecklistItem> =
        MONTHLY_PANTRY_NAMES.mapNotNull { target ->
            CATALOG.firstOrNull { it.name == target }?.let { toChecklistItem(it, lastQuantities, lastPlaces) }
        }

    private val invisibleCharsRegex = Regex("""[\u200B-\u200F\u202A-\u202E\u2060\uFEFF]""")
    private val waBracketHeaderRegex = Regex("""^\[\d{1,2}/\d{1,2}(?:/\d{2,4})?,\s*\d{1,2}:\d{2}(?:\s*[APap][Mm])?]\s*[^:\n]{1,40}:\s*""")
    private val waDashHeaderRegex = Regex("""^\d{1,2}/\d{1,2}(?:/\d{2,4})?,\s*\d{1,2}:\d{2}(?:\s*[APap][Mm])?\s*[-–]\s*[^:\n]{1,40}:\s*""")
    private val waForwardLineRegex = Regex("""^(?:forwarded(?:\s+many\s+times)?|message\s+deleted|shopping\s+list|grocery\s+list|market\s+list|monthly\s+ration|ration\s+list|buy\s+today)\s*[:\-–—]*\s*$""", RegexOption.IGNORE_CASE)
    private val leadingBulletRegex = Regex("""^\s*(?:[-•*▪▫✓✔☐☑✅👉➡▶●○◆◇]+\s*|\d+[.)]\s+)""")
    private val markdownWrapRegex = Regex("""[*_~`]+""")
    private val rupeeNoiseRegex = Regex("""(?:₹|rs\.?|inr)\s*\d+(?:\.\d+)?""", RegexOption.IGNORE_CASE)
    private val trailingAtPlaceRegex = Regex("""\s*@\s*([A-Za-z][A-Za-z0-9\s]{1,28}?)\s*$""")
    private val trailingFromPlaceRegex = Regex("""\s+(?:from|at|near)\s+([A-Za-z][A-Za-z0-9\s]{1,28}?)\s*$""", RegexOption.IGNORE_CASE)
    private val trailingParenPlaceRegex = Regex("""\s*\(\s*(sarai(?:\s+station)?|mandi|wholesale|dmart|d-mart|kirana|bazaar|bazar)\s*\)\s*$""", RegexOption.IGNORE_CASE)
    private val sectionHeaderPlaceRegex = Regex("""^(?:📍\s*)?([A-Za-z][A-Za-z0-9\s]{1,28}?)\s*(?:items?|list|cheap|market)?\s*[:\-–—]+\s*$""", RegexOption.IGNORE_CASE)
    private val leadingFillerRegex = Regex("""^(?:please|pls|plz|just|only|i\s+need|need|add|buy|get|bring|take|pick\s+up|remember\s+to\s+buy)\s+""", RegexOption.IGNORE_CASE)
    private val ignoredPlaceWords = setOf(
        "home", "time", "morning", "evening", "night", "noon", "midnight", "today", "tomorrow", "once", "all", "least", "most"
    )

    private val unitPattern =
        """kgs?\.?|k\.g\.?|k[io]ll?ogs?\.?|kilos?|kilograms?|gms?\.?|grms?\.?|grams?|g|liters?|litres?|ltrs?\.?|lt\.?|l|m\.?l\.?|pcs?\.?|pics?\.?|pieces?|nos?\.?|pis|pkts?\.?|pckts?\.?|pkets?\.?|packets?|packs?|bunches?|bunch|gadd?i|doz(?:en|n)?|dz|dar[jz]an|box(?:es)?|bottles?|botles?|btls?\.?|jars?|bags?"""

    private val qtyUnitPrefixRegex = Regex(
        """^(\d+(?:\.\d+)?)\s*($unitPattern)\b\s*(?:of\s+)?(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val qtyUnitSuffixRegex = Regex(
        """^(.+?)\s*[-–—:,]?\s*(\d+(?:\.\d+)?)\s*($unitPattern)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val xSuffixRegex = Regex("""^(.+?)\s*[x×]\s*(\d+(?:\.\d+)?)\s*$""", RegexOption.IGNORE_CASE)
    private val xPrefixRegex = Regex("""^(\d+(?:\.\d+)?)\s*[x×]\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val numberPrefixOnlyRegex = Regex("""^(\d+(?:\.\d+)?)\s+([a-zA-Z].+)$""")
    private val numberSuffixOnlyRegex = Regex("""^([a-zA-Z][a-zA-Z0-9\s()/-]*?)\s*[-–—:]?\s*(\d+(?:\.\d+)?)\s*$""")

    private fun normalizeUnit(raw: String): String {
        return when (raw.trim().lowercase().replace(".", "")) {
            "kg", "kgs", "kilo", "kilos", "kilog", "kilogs", "killog", "killogs", "kilogram", "kilograms", "kolog", "kologs" -> "kg"
            "g", "gm", "gms", "grm", "grms", "gram", "grams" -> "g"
            "l", "lt", "ltr", "ltrs", "liter", "liters", "litre", "litres" -> "L"
            "ml" -> "ml"
            "pc", "pcs", "pic", "pics", "piece", "pieces", "no", "nos", "pis" -> "pcs"
            "pkt", "pkts", "pckt", "pckts", "pket", "pkets", "packet", "packets", "pack", "packs" -> "pkt"
            "bunch", "bunches", "gaddi", "gadi" -> "bunch"
            "doz", "dozn", "dozen", "dz", "darjan", "darzan" -> "dozen"
            "box", "boxes" -> "box"
            "bottle", "bottles", "botle", "botles", "btl", "btls" -> "bottle"
            "jar", "jars" -> "jar"
            "bag", "bags" -> "bag"
            else -> raw.trim().lowercase().ifBlank { "pcs" }
        }
    }

    private fun normalizePlaceLabel(raw: String): String {
        val clean = raw.trim().replace(Regex("""\s+"""), " ")
        return when (clean.lowercase()) {
            "d-mart", "dmart" -> "DMart"
            "sarai" -> "Sarai"
            "mandi" -> "Mandi"
            "wholesale" -> "Wholesale"
            "kirana" -> "Kirana"
            else -> clean.split(" ").joinToString(" ") { word ->
                word.replaceFirstChar { it.uppercase() }
            }
        }
    }

    /**
     * Auto-fixes messy WhatsApp messages: removes invisible chars, chat timestamps/sender names,
     * markdown formatting, unicode/word fractions (½, half, dedh, dhai, pao), and inline noise.
     */
    fun normalizeWhatsAppText(rawText: String): String {
        var text = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(invisibleCharsRegex, "")
            .replace("½", "0.5 ")
            .replace("¼", "0.25 ")
            .replace("¾", "0.75 ")
            .replace(Regex("""\b1/2\b"""), "0.5")
            .replace(Regex("""\b1/4\b"""), "0.25")
            .replace(Regex("""\b3/4\b"""), "0.75")
            .replace(Regex("""\bhalf\s*(kg|kilo|l|ltr|litre|liter)\b""", RegexOption.IGNORE_CASE), "0.5 $1")
            .replace(Regex("""\bdedh\s*(kg|kilo|l|ltr|litre|liter)\b""", RegexOption.IGNORE_CASE), "1.5 $1")
            .replace(Regex("""\bdhai\s*(kg|kilo|l|ltr|litre|liter)\b""", RegexOption.IGNORE_CASE), "2.5 $1")
            .replace(Regex("""\b(?:1\s*)?(?:pao|paav)\b""", RegexOption.IGNORE_CASE), "250 g")
            .replace(Regex("""(\d)\s*[-–]\s*(kg|g|gm|l|ml)\b""", RegexOption.IGNORE_CASE), "$1 $2")
            .replace(Regex("""(\d)(kg|gms?|ml|pkts?)\b""", RegexOption.IGNORE_CASE), "$1 $2")
            .trim()
        // Strip leading WhatsApp markdown around headings/lines
        text = text.lines().joinToString("\n") { line ->
            line.replace(waBracketHeaderRegex, "")
                .replace(waDashHeaderRegex, "")
                .replace(markdownWrapRegex, "")
                .trim()
        }
        return text.trim()
    }

    /**
     * Parses WhatsApp / SMS / clipboard text with automatic cleanup, typo correction,
     * section/inline market tagging (e.g. Sarai, Mandi), and duplicate merging.
     */
    fun parseListTextWithReport(
        rawText: String,
        lastQuantities: Map<String, String> = emptyMap(),
        lastPlaces: Map<String, String> = emptyMap(),
        knownPlaceNames: List<String> = emptyList()
    ): GroceryParseReport {
        val fixes = linkedSetOf<String>()
        val rawHasHeader = rawText.lines().any { waBracketHeaderRegex.containsMatchIn(it.trim()) || waDashHeaderRegex.containsMatchIn(it.trim()) }
        val rawHasFractions = rawText.any { it == '½' || it == '¼' || it == '¾' } ||
            Regex("""\b(?:1/2|1/4|3/4|half|dedh|dhai|pao|paav)\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawText)
        val rawHasMarkdown = rawText.contains('*') || rawText.contains('_') || rawText.contains('~') || invisibleCharsRegex.containsMatchIn(rawText)

        if (rawHasHeader) fixes.add("stripped WhatsApp sender/timestamps")
        if (rawHasMarkdown) fixes.add("cleaned formatting")
        if (rawHasFractions) fixes.add("converted fractions/words to numbers")

        val cleaned = normalizeWhatsAppText(rawText)
        if (cleaned.isBlank()) {
            return GroceryParseReport(emptyList(), "", fixes.toList(), 0)
        }

        val knownPlacesLower = (SUGGESTED_MARKET_PLACES + knownPlaceNames + lastPlaces.values)
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()

        var activeSectionPlace = ""
        val parsedLines = mutableListOf<String>()
        val parsedItems = mutableListOf<GroceryChecklistItem>()
        var taggedFromText = 0
        var typoFixedCount = 0

        for (rawLine in cleaned.lines()) {
            val stripped = rawLine
                .replace(leadingBulletRegex, "")
                .replace(rupeeNoiseRegex, "")
                .trim()
            if (stripped.isBlank()) continue
            if (waForwardLineRegex.matches(stripped)) {
                fixes.add("removed list header")
                continue
            }

            // Detect market section header like "Sarai:" or "Mandi items:"
            val headerMatch = sectionHeaderPlaceRegex.matchEntire(stripped)
            if (headerMatch != null) {
                val candidatePlace = headerMatch.groupValues[1].trim()
                if (candidatePlace.lowercase() in knownPlacesLower || candidatePlace.equals(DEFAULT_MASALA_PLACE, ignoreCase = true)) {
                    activeSectionPlace = normalizePlaceLabel(candidatePlace)
                    fixes.add("grouped section → $activeSectionPlace")
                    continue
                }
            }

            // Split multiple items separated by commas, semicolons, "+", "&", or " and "
            val segments = stripped
                .split(Regex("""\s*(?:[,;+]|&|\band\b)\s*""", RegexOption.IGNORE_CASE))
                .map { it.replace(leadingBulletRegex, "").trim() }
                .filter { it.length >= 2 }

            for (seg in segments) {
                // Extract inline place tags (@ Sarai, from Sarai, (Sarai))
                var working = seg
                var inlinePlace = ""

                trailingAtPlaceRegex.find(working)?.let { m ->
                    inlinePlace = normalizePlaceLabel(m.groupValues[1])
                    working = working.removeRange(m.range).trim()
                }
                if (inlinePlace.isBlank()) {
                    trailingFromPlaceRegex.find(working)?.let { m ->
                        val candidate = m.groupValues[1].trim()
                        val candLower = candidate.lowercase()
                        val looksLikeTime = Regex("""^\d+(?::\d+)?\s*(?:a\.?m\.?|p\.?m\.?)$""").matches(candLower)
                        if (!looksLikeTime && candLower !in ignoredPlaceWords && candidate.length >= 2) {
                            inlinePlace = normalizePlaceLabel(candidate)
                            working = working.removeRange(m.range).trim()
                        }
                    }
                }
                if (inlinePlace.isBlank()) {
                    trailingParenPlaceRegex.find(working)?.let { m ->
                        inlinePlace = normalizePlaceLabel(m.groupValues[1])
                        working = working.removeRange(m.range).trim()
                    }
                }

                // Strip leading spoken filler ("just", "please", "buy", "add", etc.)
                var strippedFiller = true
                while (strippedFiller) {
                    val next = working.replace(leadingFillerRegex, "").trim()
                    strippedFiller = next != working
                    if (strippedFiller) {
                        working = next
                        fixes.add("cleaned voice filler words")
                    }
                }

                // Strip stray trailing punctuation
                working = working.trim('-', ':', ',', '.', '!', '?', ' ')
                if (working.length < 2) continue

                var itemName: String
                var qty: String? = null
                var unit: String? = null

                val mPrefix = qtyUnitPrefixRegex.matchEntire(working)
                val mSuffix = if (mPrefix == null) qtyUnitSuffixRegex.matchEntire(working) else null
                val mXPrefix = if (mPrefix == null && mSuffix == null) xPrefixRegex.matchEntire(working) else null
                val mXSuffix = if (mPrefix == null && mSuffix == null && mXPrefix == null) xSuffixRegex.matchEntire(working) else null
                val mNumPrefix = if (mPrefix == null && mSuffix == null && mXPrefix == null && mXSuffix == null) numberPrefixOnlyRegex.matchEntire(working) else null
                val mNumSuffix = if (mPrefix == null && mSuffix == null && mXPrefix == null && mXSuffix == null && mNumPrefix == null) numberSuffixOnlyRegex.matchEntire(working) else null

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
                        itemName = working
                    }
                }

                val cleanedName = itemName.trim().trim('-', ':', ',', '.').replace(Regex("\\s+"), " ")
                if (cleanedName.isBlank()) continue
                val fixedSpelling = applyHinglishTypos(cleanedName.lowercase())
                if (fixedSpelling != cleanedName.lowercase()) {
                    typoFixedCount++
                }
                val catalogHit = findCatalogMatch(cleanedName)
                val finalName = catalogHit?.name ?: cleanedName.replaceFirstChar { it.uppercase() }
                val rememberedQty = decodeLastQty(lastQuantities[keyFor(finalName)])
                val rememberedPlace = placeForItem(lastPlaces, finalName).orEmpty()

                val finalQty = qty ?: rememberedQty?.first ?: if (catalogHit == null) "1" else ""
                val finalUnit = unit ?: rememberedQty?.second?.ifBlank { null } ?: catalogHit?.suggestedUnit ?: "pcs"
                val finalCategory = catalogHit?.category ?: "Other"
                val finalPlace = inlinePlace.ifBlank { activeSectionPlace }.ifBlank { rememberedPlace }
                if (inlinePlace.isNotBlank() || activeSectionPlace.isNotBlank()) taggedFromText++

                val linePreview = buildString {
                    append(finalName)
                    if (finalQty.isNotBlank()) append(" - $finalQty $finalUnit")
                    if (finalPlace.isNotBlank()) append(" @$finalPlace")
                }
                parsedLines.add(linePreview)

                parsedItems.add(
                    GroceryChecklistItem(
                        id = UUID.randomUUID().toString(),
                        name = finalName,
                        quantity = finalQty,
                        unit = finalUnit,
                        category = finalCategory,
                        isChecked = false,
                        preferredPlace = finalPlace
                    )
                )
            }
        }

        // Merge duplicates cleanly (add quantities when units match)
        val merged = LinkedHashMap<String, GroceryChecklistItem>()
        var duplicateCount = 0
        for (item in parsedItems) {
            val k = item.name.lowercase()
            val prev = merged[k]
            if (prev == null) {
                merged[k] = item
            } else {
                duplicateCount++
                val q1 = prev.quantity.toDoubleOrNull()
                val q2 = item.quantity.toDoubleOrNull()
                val mergedQty = when {
                    q1 != null && q2 != null && (prev.unit.equals(item.unit, ignoreCase = true) || prev.unit.isBlank() || item.unit.isBlank()) ->
                        formatNumber(q1 + q2)
                    prev.quantity.isBlank() -> item.quantity
                    else -> prev.quantity
                }
                val mergedUnit = prev.unit.ifBlank { item.unit }
                val mergedPlace = item.preferredPlace.ifBlank { prev.preferredPlace }
                merged[k] = prev.copy(quantity = mergedQty, unit = mergedUnit, preferredPlace = mergedPlace)
            }
        }

        if (typoFixedCount > 0) fixes.add("fixed $typoFixedCount spelling/Hinglish term(s)")
        if (duplicateCount > 0) fixes.add("merged $duplicateCount duplicate(s)")
        if (taggedFromText > 0) fixes.add("tagged $taggedFromText item(s) with market")

        return GroceryParseReport(
            items = merged.values.toList(),
            cleanedText = parsedLines.joinToString("\n"),
            autoFixes = fixes.toList(),
            mergedDuplicates = duplicateCount
        )
    }

    /**
     * Parses WhatsApp / SMS / clipboard text into checklist items.
     * Priority: explicit quantity in text > remembered last quantity > blank for catalog items
     * (unknown extra items without quantity default to 1 pcs).
     */
    fun parseListText(
        rawText: String,
        lastQuantities: Map<String, String> = emptyMap(),
        lastPlaces: Map<String, String> = emptyMap(),
        knownPlaceNames: List<String> = emptyList()
    ): List<GroceryChecklistItem> =
        parseListTextWithReport(rawText, lastQuantities, lastPlaces, knownPlaceNames).items

    fun formatForShare(
        title: String,
        items: List<GroceryChecklistItem>,
        filterPlace: String? = null
    ): String {
        val visibleItems = if (!filterPlace.isNullOrBlank()) {
            if (filterPlace.equals(ANY_STORE_LABEL, ignoreCase = true)) {
                items.filter { it.preferredPlace.isBlank() }
            } else {
                items.filter { it.preferredPlace.equals(filterPlace, ignoreCase = true) }
            }
        } else {
            items
        }
        val baseTitle = title.trim().ifBlank { "Grocery List" }
        val header = if (!filterPlace.isNullOrBlank()) "$baseTitle · $filterPlace" else baseTitle
        if (visibleItems.isEmpty()) return header

        val hasMarketTags = filterPlace.isNullOrBlank() && visibleItems.any { it.preferredPlace.isNotBlank() }
        return if (hasMarketTags) {
            val grouped = groupItemsByPlace(visibleItems)
            buildString {
                appendLine("*$header*")
                grouped.forEach { (place, list) ->
                    appendLine()
                    appendLine("_${place}_")
                    list.forEach { item ->
                        val mark = if (item.isChecked) "✓" else "☐"
                        val suffix = item.qtyLabel.takeIf { it.isNotBlank() }?.let { " - $it" }.orEmpty()
                        appendLine("$mark ${item.name}$suffix")
                    }
                }
            }.trim()
        } else {
            val grouped = visibleItems.groupBy { it.category.ifBlank { "Other" } }
            buildString {
                appendLine("*$header*")
                val order = (CATEGORIES.drop(1) + grouped.keys).distinct()
                order.forEach { cat ->
                    val list = grouped[cat].orEmpty()
                    if (list.isNotEmpty()) {
                        appendLine()
                        appendLine("_${cat}_")
                        list.forEach { item ->
                            val mark = if (item.isChecked) "✓" else "☐"
                            val suffix = item.qtyLabel.takeIf { it.isNotBlank() }?.let { " - $it" }.orEmpty()
                            appendLine("$mark ${item.name}$suffix")
                        }
                    }
                }
            }.trim()
        }
    }
}
