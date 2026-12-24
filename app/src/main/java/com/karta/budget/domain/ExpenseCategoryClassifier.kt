package com.karta.budget.domain

import com.karta.budget.domain.model.ExpenseCategory
import java.util.Locale

/**
 * 100% on-device 3-tier expense category classifier:
 * 1. Exact case-insensitive match against the user's past Room expense titles.
 * 2. Multi-word & special-character PH-tailored phrase matching (checked before single words).
 * 3. Whole-word token matching across all [ExpenseCategory] values.
 * 4. Fallback to [ExpenseCategory.OTHER] when no match is found.
 */
object ExpenseCategoryClassifier {

    private val phraseRules: List<Pair<String, ExpenseCategory>> = listOf(
        // Groceries phrases & special-character tokens
        "robinsons supermarket" to ExpenseCategory.GROCERIES,
        "sm supermarket" to ExpenseCategory.GROCERIES,
        "pancit canton" to ExpenseCategory.GROCERIES,
        "uncle john" to ExpenseCategory.GROCERIES,
        "7-eleven" to ExpenseCategory.GROCERIES,
        "s&r" to ExpenseCategory.GROCERIES,

        // Food & Dining phrases & special-character tokens
        "grab food" to ExpenseCategory.FOOD,
        "milk tea" to ExpenseCategory.FOOD,
        "kwek kwek" to ExpenseCategory.FOOD,
        "ice cream" to ExpenseCategory.FOOD,
        "halo-halo" to ExpenseCategory.FOOD,
        "mang inasal" to ExpenseCategory.FOOD,
        "pizza hut" to ExpenseCategory.FOOD,
        "army navy" to ExpenseCategory.FOOD,
        "pickup coffee" to ExpenseCategory.FOOD,
        "tim hortons" to ExpenseCategory.FOOD,
        "red ribbon" to ExpenseCategory.FOOD,
        "bo's" to ExpenseCategory.FOOD,

        // Transport phrases
        "oil change" to ExpenseCategory.TRANSPORT,
        "move it" to ExpenseCategory.TRANSPORT,
        "uv express" to ExpenseCategory.TRANSPORT,
        "beep card" to ExpenseCategory.TRANSPORT,
        "cebu pacific" to ExpenseCategory.TRANSPORT,

        // Entertainment phrases
        "escape room" to ExpenseCategory.ENTERTAINMENT,
        "theme park" to ExpenseCategory.ENTERTAINMENT,
        "sm cinema" to ExpenseCategory.ENTERTAINMENT,
        "ayala cinema" to ExpenseCategory.ENTERTAINMENT,
        "top up" to ExpenseCategory.ENTERTAINMENT,
        "comp shop" to ExpenseCategory.ENTERTAINMENT,
        "net cafe" to ExpenseCategory.ENTERTAINMENT,

        // Utilities phrases
        "water bill" to ExpenseCategory.UTILITIES,
        "manila water" to ExpenseCategory.UTILITIES,
        "assoc dues" to ExpenseCategory.UTILITIES,
        "drinking water" to ExpenseCategory.UTILITIES,

        // Subscriptions phrases
        "yt premium" to ExpenseCategory.SUBSCRIPTIONS,
        "disney+" to ExpenseCategory.SUBSCRIPTIONS,
        "amazon prime" to ExpenseCategory.SUBSCRIPTIONS,
        "apple music" to ExpenseCategory.SUBSCRIPTIONS,
        "google one" to ExpenseCategory.SUBSCRIPTIONS,
        "microsoft 365" to ExpenseCategory.SUBSCRIPTIONS,
        "office 365" to ExpenseCategory.SUBSCRIPTIONS,

        // Health phrases
        "mercury drug" to ExpenseCategory.HEALTH,
        "rose pharmacy" to ExpenseCategory.HEALTH,
        "blood test" to ExpenseCategory.HEALTH,
        "anytime fitness" to ExpenseCategory.HEALTH,

        // Shopping phrases
        "tiktok shop" to ExpenseCategory.SHOPPING,
        "h&m" to ExpenseCategory.SHOPPING,
        "ace hardware" to ExpenseCategory.SHOPPING,
        "mr diy" to ExpenseCategory.SHOPPING
    )

    private val tokenCategories: Map<String, ExpenseCategory> = buildMap {
        fun addAll(category: ExpenseCategory, vararg words: String) {
            words.forEach { put(it, category) }
        }

        addAll(
            ExpenseCategory.GROCERIES,
            "mango", "mangga", "banana", "saging", "apple", "orange", "calamansi",
            "kamatis", "sibuyas", "bawang", "patatas", "gulay", "prutas",
            "veggie", "veggies", "vegetables", "fruit", "fruits", "meat",
            "pork", "baboy", "liempo", "kasim", "beef", "baka", "chicken",
            "manok", "fish", "isda", "bangus", "tilapia", "galunggong", "hipon",
            "shrimp", "hotdog", "tocino", "longganisa", "rice", "bigas", "egg",
            "eggs", "itlog", "milk", "gatas", "bread", "tinapay", "sugar",
            "asukal", "salt", "asin", "toyo", "suka", "oil", "mantika",
            "noodles", "sardines", "tuna", "canned", "palengke", "talipapa",
            "market", "supermarket", "grocery", "groceries", "puregold",
            "savemore", "snr", "landers", "waltermart", "alfa", "alfamart",
            "dali", "711"
        )

        addAll(
            ExpenseCategory.FOOD,
            "breakfast", "lunch", "dinner", "merienda", "almusal", "tanghalian",
            "hapunan", "coffee", "kape", "milktea", "boba", "matcha", "juice",
            "shake", "soda", "softdrinks", "water", "drink", "drinks", "snack",
            "snacks", "meal", "food", "eat", "dine", "adobo", "sinigang",
            "silog", "tapsilog", "sisig", "lechon", "inasal", "lugaw", "mami",
            "bulalo", "pancit", "lumpia", "bbq", "isaw", "burger", "pizza",
            "pasta", "ramen", "samgyup", "samgyupsal", "sushi", "wings", "cake",
            "donut", "dessert", "jollibee", "mcdo", "mcdonalds", "chowking",
            "kfc", "greenwich", "shakey", "popeyes", "starbucks", "zus",
            "goldilocks", "carinderia", "eatery", "karinderya", "resto",
            "restaurant", "cafe", "bakery", "foodpanda", "grabfood"
        )

        addAll(
            ExpenseCategory.TRANSPORT,
            "gas", "gasoline", "diesel", "fuel", "shell", "petron", "caltex",
            "seaoil", "unioil", "total", "cleanfuel", "phoenix", "parking",
            "toll", "rfid", "autosweep", "easytrip", "carwash", "vulcanize",
            "vulcanizing", "maintenance", "tires", "grab", "grabcar", "angkas",
            "joyride", "moveit", "indrive", "taxi", "uber", "jeep", "jeepney",
            "ejeep", "bus", "fx", "uv", "lrt", "mrt", "pnr", "beep",
            "tricycle", "trike", "habal", "fare", "pamasahe", "commute",
            "ferry", "flight", "airfare", "pal"
        )

        addAll(
            ExpenseCategory.ENTERTAINMENT,
            "bar", "club", "pub", "lounge", "ktv", "karaoke", "videoke",
            "billiards", "bowling", "arcade", "timezone", "resort", "beach",
            "pool", "staycation", "hotel", "airbnb", "concert", "gig",
            "festival", "ticket", "tickets", "event", "museum", "zoo", "movie",
            "movies", "cinema", "sine", "imax", "popcorn", "game", "games",
            "gaming", "steam", "ps5", "playstation", "xbox", "nintendo",
            "switch", "mlbb", "valorant", "robux", "roblox", "genshin",
            "topup", "dias", "diamonds"
        )

        addAll(
            ExpenseCategory.UTILITIES,
            "meralco", "electric", "electricity", "kuryente", "maynilad",
            "tubig", "pldt", "globe", "converge", "smart", "dito", "tnt", "tm",
            "gomo", "wifi", "internet", "broadband", "load", "promo", "data",
            "postpaid", "prepaid", "bill", "bills", "rent", "upa", "condo",
            "hoa", "lpg", "gasul", "solane", "laundry", "labada", "mineral"
        )

        addAll(
            ExpenseCategory.SUBSCRIPTIONS,
            "netflix", "spotify", "youtube", "disney", "hbo", "max", "prime",
            "crunchyroll", "icloud", "dropbox", "chatgpt", "claude", "gemini",
            "canva", "adobe", "notion", "capcut", "vpn", "subscription", "subs",
            "membership", "patreon"
        )

        addAll(
            ExpenseCategory.HEALTH,
            "medicine", "meds", "gamot", "vitamins", "supplement", "biogesic",
            "neozep", "pharmacy", "botika", "watsons", "southstar", "generika",
            "tgp", "doctor", "checkup", "consultation", "clinic", "hospital",
            "er", "dental", "dentist", "braces", "lab", "xray", "vaccine",
            "gym", "fitness", "af", "whey", "protein", "creatine", "massage",
            "spa", "facial", "salon", "barber", "haircut", "gupit"
        )

        addAll(
            ExpenseCategory.SHOPPING,
            "shopee", "lazada", "tiktok", "zalora", "shein", "temu", "uniqlo",
            "zara", "bench", "penshoppe", "nike", "adidas", "puma", "vans",
            "converse", "crocs", "handyman", "miniso", "daiso", "shirt",
            "tshirt", "pants", "jeans", "shorts", "dress", "shoes", "sapatos",
            "bag", "wallet", "clothes", "damit", "jacket", "hoodie",
            "underwear", "socks", "watch", "glasses", "salamin", "perfume",
            "pabango", "makeup", "skincare", "sunscreen", "lotion", "shampoo",
            "soap", "sabon", "gadget", "phone", "charger", "cable",
            "powerbank", "earbuds", "headphones", "keyboard", "mouse",
            "appliance", "furniture", "hardware", "gift", "regalo", "plastic",
            "packaging"
        )
    }

    suspend fun suggestCategory(
        title: String,
        lookupHistoryCategory: suspend (String) -> ExpenseCategory?
    ): ExpenseCategory {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return ExpenseCategory.OTHER

        // Tier 1: User's own historical categorization for the exact title
        lookupHistoryCategory(trimmed)?.let { return it }

        // Tier 2 & 3: PH-tailored phrase & whole-word keyword matching
        return suggestFromKeywords(trimmed)
    }

    fun suggestFromKeywords(title: String): ExpenseCategory {
        val normalized = title.trim()
            .lowercase(Locale.US)
            .replace(Regex("\\s+"), " ")
        if (normalized.isEmpty()) return ExpenseCategory.OTHER

        // Multi-word & special-char phrases checked first with whole-phrase boundaries
        for ((phrase, category) in phraseRules) {
            val pattern = Regex("(?<![a-z0-9])${Regex.escape(phrase)}(?![a-z0-9])")
            if (pattern.containsMatchIn(normalized)) {
                return category
            }
        }

        // Whole-word token matching
        val tokens = normalized.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        for (token in tokens) {
            tokenCategories[token]?.let { return it }
        }

        return ExpenseCategory.OTHER
    }
}
