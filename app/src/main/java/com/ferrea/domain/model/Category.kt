package com.ferrea.domain.model

import com.ferrea.domain.text.Words
import com.ferrea.domain.text.Phrase

enum class Category {
    CHEST, BACK, LEGS, SHOULDERS, ARMS, CORE, OTHER
}

/** The name shown on screen, in the app language. */
fun Category.displayLabel(): String = Words(
    when (this) {
        Category.CHEST -> Phrase.CATEGORY_CHEST
        Category.BACK -> Phrase.CATEGORY_BACK
        Category.LEGS -> Phrase.CATEGORY_LEGS
        Category.SHOULDERS -> Phrase.CATEGORY_SHOULDERS
        Category.ARMS -> Phrase.CATEGORY_ARMS
        Category.CORE -> Phrase.CATEGORY_CORE
        Category.OTHER -> Phrase.CATEGORY_OTHER
    }
)
