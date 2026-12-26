package com.afaneca.myfin.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Cottage
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Diversity2
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.HolidayVillage
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Kitesurfing
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Surfing
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Villa
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.unit.dp

private val categoryIcons = mapOf(
    "category" to Icons.Filled.Category,
    "home" to Icons.Filled.Home,
    "rent" to Icons.Filled.Apartment,
    "groceries" to Icons.Filled.LocalGroceryStore,
    "restaurant" to Icons.Filled.Restaurant,
    "fast_food" to Icons.Filled.Fastfood,
    "coffee" to Icons.Filled.LocalCafe,
    "travel" to Icons.Filled.Flight,
    "car" to Icons.Filled.DirectionsCar,
    "health" to Icons.Filled.LocalHospital,
    "fitness" to Icons.Filled.FitnessCenter,
    "sports" to Icons.Filled.SportsSoccer,
    "debts" to Icons.Filled.CreditCard,
    "banking" to Icons.Filled.AccountBalance,
    "cash" to Icons.Filled.AccountBalanceWallet,
    "investments" to Icons.AutoMirrored.Filled.TrendingUp,
    "education" to Icons.Filled.School,
    "parking" to Icons.Filled.LocalParking,
    "freelancing" to Icons.Filled.Work,
    "taxes" to Icons.AutoMirrored.Filled.ReceiptLong,
    "auto_maintenance" to Icons.Filled.CarRepair,
    "repairs" to Icons.Filled.Build,
    "home_repairs" to Icons.Filled.HomeRepairService,
    "fines" to Icons.Filled.Gavel,
    "tolls" to Icons.Filled.Toll,
    "gifts" to Icons.Filled.CardGiftcard,
    "charity" to Icons.Filled.VolunteerActivism,
    "pets" to Icons.Filled.Pets,
    "entertainment" to Icons.Filled.Movie,
    "music" to Icons.Filled.MusicNote,
    "games" to Icons.Filled.SportsEsports,
    "hotel" to Icons.Filled.Hotel,
    "public_transport" to Icons.Filled.Train,
    "utilities" to Icons.Filled.WaterDrop,
    "internet" to Icons.Filled.Wifi,
    "subscriptions" to Icons.Filled.Subscriptions,
    "phone" to Icons.Filled.Phone,
    "fuel" to Icons.Filled.LocalGasStation,
    "pharmacy" to Icons.Filled.LocalPharmacy,
    "childcare" to Icons.Filled.ChildCare,
    "shopping" to Icons.Filled.ShoppingCart,
    "clothing" to Icons.Filled.Checkroom,
    "salary" to Icons.Filled.Payments,
    "insurance" to Icons.Filled.Shield,
    "personal_care" to Icons.Filled.Spa,
    "books" to Icons.AutoMirrored.Filled.MenuBook,
    "electronics" to Icons.Filled.Devices,
    "streaming" to Icons.Filled.LiveTv,
    "events" to Icons.Filled.Event,
    "tickets" to Icons.Filled.ConfirmationNumber,
    "laundry" to Icons.Filled.LocalLaundryService,
    "bar" to Icons.Filled.LocalBar,
    "bakery" to Icons.Filled.BakeryDining,
    "business" to Icons.Filled.BusinessCenter,
    "compost" to Icons.Filled.Park,
    "recycling" to Icons.Filled.Recycling,
    "pedal_bike" to Icons.Filled.PedalBike,
    "two_wheeler" to Icons.Filled.TwoWheeler,
    "beach" to Icons.Filled.BeachAccess,
    "waves" to Icons.Filled.Waves,
    "pool" to Icons.Filled.Pool,
    "surfing" to Icons.Filled.Surfing,
    "holiday_village" to Icons.Filled.HolidayVillage,
    "umbrella" to Icons.Filled.Umbrella,
    "cottage" to Icons.Filled.Cottage,
    "villa" to Icons.Filled.Villa,
    "kitesurfing" to Icons.Filled.Kitesurfing,
    "wc" to Icons.Filled.Wc,
    "diversity" to Icons.Filled.Diversity2,
    "people" to Icons.Filled.People,
    "family" to Icons.Filled.FamilyRestroom,
    "luggage" to Icons.Filled.Luggage,
)

internal val supportedCategoryIconKeys: List<String> = categoryIcons.keys.toList()

internal fun categoryIconForKey(iconKey: String?): ImageVector {
    return categoryIcons[iconKey] ?: Icons.Filled.Category
}

/** The goal-only target icon. Goals can also use every category icon; categories can't use this one. */
internal const val GOAL_ICON_KEY = "goal"

internal val supportedGoalIconKeys: List<String> = listOf(GOAL_ICON_KEY) + supportedCategoryIconKeys

internal fun goalIconForKey(iconKey: String?): ImageVector {
    if (iconKey == null || iconKey == GOAL_ICON_KEY) return Icons.Filled.TrackChanges
    return categoryIcons[iconKey] ?: Icons.Filled.TrackChanges
}

@Composable
fun CategoryIconBadge(
    iconKey: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(40.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = MaterialTheme.shapes.small,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = categoryIconForKey(iconKey),
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
