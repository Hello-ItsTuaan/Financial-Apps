package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object IconCatalog {
    fun iconFor(name: String): ImageVector = when (name) {
        "payments" -> Icons.Rounded.Payments
        "account_balance" -> Icons.Rounded.AccountBalance
        "smartphone" -> Icons.Rounded.Smartphone
        "credit_card" -> Icons.Rounded.CreditCard
        "savings" -> Icons.Rounded.Savings
        "restaurant" -> Icons.Rounded.Restaurant
        "home" -> Icons.Rounded.Home
        "directions_car" -> Icons.Rounded.DirectionsCar
        "shopping_bag" -> Icons.Rounded.ShoppingBag
        "sports_esports" -> Icons.Rounded.SportsEsports
        "favorite" -> Icons.Rounded.Favorite
        "school" -> Icons.Rounded.School
        "volunteer_activism" -> Icons.Rounded.VolunteerActivism
        "flight" -> Icons.Rounded.Flight
        "trending_up" -> Icons.AutoMirrored.Rounded.TrendingUp
        "receipt_long" -> Icons.AutoMirrored.Rounded.ReceiptLong
        "work" -> Icons.Rounded.Work
        "storefront" -> Icons.Rounded.Storefront
        "attach_money" -> Icons.Rounded.AttachMoney
        else -> Icons.Rounded.Category
    }

    fun parseColor(hex: String, fallback: Color = Color(0xFF059669)): Color {
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            fallback
        }
    }
}
