package com.aashish.healthtrack.data.local

data class FoodPreset(
    val name: String,
    val servingLabel: String,
    val caloriesKcal: Int
)

object FoodPresets {
    val items: List<FoodPreset> = listOf(
        FoodPreset("Idli", "2 pcs", 150),
        FoodPreset("Dosa", "1 plain", 170),
        FoodPreset("Pongal", "1 bowl", 250),
        FoodPreset("Dal", "1 bowl", 180),
        FoodPreset("Steamed Rice", "1 cup", 200),
        FoodPreset("Roti / Chapati", "1 pc", 100),
        FoodPreset("Boiled Egg", "1 pc", 75),
        FoodPreset("Chicken Curry", "1 bowl", 280),
        FoodPreset("Chicken Biryani", "1 plate", 450),
        FoodPreset("Paneer", "100g", 265),
        FoodPreset("Curd", "1 bowl", 100),
        FoodPreset("Banana", "1 medium", 105),
        FoodPreset("Tea / Coffee", "1 cup", 60)
    )
}
