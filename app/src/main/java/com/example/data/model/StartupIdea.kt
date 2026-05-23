package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "startup_ideas")
data class StartupIdea(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val industry: String,
    val targetMarket: String,
    val competitors: String,
    val viabilityScore: Int = 0,
    val marketTrend: String = "",
    val swotStrengths: String = "",
    val swotWeaknesses: String = "",
    val swotOpportunities: String = "",
    val swotThreats: String = "",
    val refinementSuggestions: String = "",
    val isAnalyzed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
