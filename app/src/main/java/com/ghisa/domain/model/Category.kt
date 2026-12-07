package com.ghisa.domain.model

enum class Category {
    CHEST, BACK, LEGS, SHOULDERS, ARMS, CORE, OTHER
}

fun Category.displayLabel(): String =
    name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
