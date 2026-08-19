package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Commute
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object TopicIconHelper {

    data class IconItem(
        val key: String,
        val label: String,
        val icon: ImageVector
    )

    val availableIcons: List<IconItem> = listOf(
        IconItem("restaurant", "Restaurant", Icons.Filled.Restaurant),
        IconItem("fastfood", "Fast Food", Icons.Filled.Fastfood),
        IconItem("coffee", "Coffee", Icons.Filled.Coffee),
        IconItem("shopping_cart", "Groceries", Icons.Filled.ShoppingCart),
        IconItem("shopping_bag", "Shopping", Icons.Filled.ShoppingBag),
        IconItem("commute", "Commute", Icons.Filled.Commute),
        IconItem("directions_car", "Car", Icons.Filled.DirectionsCar),
        IconItem("local_gas_station", "Gas", Icons.Filled.LocalGasStation),
        IconItem("receipt", "Receipt", Icons.Filled.Receipt),
        IconItem("receipt_long", "Bills", Icons.Filled.ReceiptLong),
        IconItem("home", "Housing", Icons.Filled.Home),
        IconItem("movie", "Entertainment", Icons.Filled.Movie),
        IconItem("sports_esports", "Gaming", Icons.Filled.SportsEsports),
        IconItem("fitness_center", "Fitness", Icons.Filled.FitnessCenter),
        IconItem("medical_services", "Medical", Icons.Filled.MedicalServices),
        IconItem("school", "Education", Icons.Filled.School),
        IconItem("spa", "Personal Care", Icons.Filled.Spa),
        IconItem("flight", "Travel", Icons.Filled.Flight),
        IconItem("pets", "Pets", Icons.Filled.Pets),
        IconItem("phone_android", "Phone", Icons.Filled.PhoneAndroid),
        IconItem("wifi", "Internet", Icons.Filled.Wifi),
        IconItem("celebration", "Gift/Event", Icons.Filled.Celebration),
        IconItem("credit_card", "Subscriptions", Icons.Filled.CreditCard),
        IconItem("account_balance", "Banking", Icons.Filled.AccountBalance),
        IconItem("work", "Business", Icons.Filled.Work),
        IconItem("build", "Maintenance", Icons.Filled.Build),
        IconItem("category", "Other", Icons.Filled.Category)
    )

    val availableColors: List<String> = listOf(
        "#FF5722", // Deep Orange
        "#E91E63", // Pink
        "#9C27B0", // Purple
        "#673AB7", // Deep Purple
        "#3F51B5", // Indigo
        "#2196F3", // Blue
        "#00BCD4", // Cyan
        "#009688", // Teal
        "#4CAF50", // Green
        "#8BC34A", // Light Green
        "#FF9800", // Orange
        "#795548", // Brown
        "#607D8B", // Blue Grey
        "#F44336"  // Red
    )

    fun getIcon(key: String): ImageVector {
        return availableIcons.firstOrNull { it.key.equals(key, ignoreCase = true) }?.icon
            ?: Icons.Filled.Category
    }

    fun parseColor(hex: String, fallback: Color = Color(0xFF673AB7)): Color {
        return try {
            val cleanHex = hex.removePrefix("#")
            if (cleanHex.length == 6) {
                val colorLong = cleanHex.toLong(16) or 0x00000000FF000000L
                Color(colorLong)
            } else if (cleanHex.length == 8) {
                Color(cleanHex.toLong(16))
            } else {
                fallback
            }
        } catch (e: Exception) {
            fallback
        }
    }

    fun getEmojiForIcon(key: String): String {
        return when (key.lowercase()) {
            "restaurant", "fastfood" -> "🍔"
            "coffee" -> "☕"
            "shopping_cart" -> "🛒"
            "shopping_bag" -> "🛍️"
            "commute", "directions_car" -> "🚗"
            "local_gas_station" -> "⛽"
            "receipt", "receipt_long" -> "🧾"
            "home" -> "🏠"
            "movie" -> "🎬"
            "sports_esports" -> "🎮"
            "fitness_center" -> "💪"
            "medical_services" -> "💊"
            "school" -> "📚"
            "spa" -> "✨"
            "flight" -> "✈️"
            "pets" -> "🐾"
            "phone_android" -> "📱"
            "wifi" -> "📶"
            "celebration" -> "🎉"
            "credit_card" -> "💳"
            "account_balance" -> "🏦"
            "work" -> "💼"
            "build" -> "🔧"
            else -> "📌"
        }
    }
}
