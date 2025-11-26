package com.example.spendtracker.domain.model

enum class CategoryType {
    INCOME, EXPENSE
}

data class Category(
    val id: Long = 0,
    val name: String,
    val type: CategoryType,
    val budgetLimit: Double? = null,
    val icon: String? = null
)
