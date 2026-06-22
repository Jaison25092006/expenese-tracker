package com.example.personalexpensetracker.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
object DashboardRoute : NavKey

@Serializable
object AddTransactionRoute : NavKey

@Serializable
data class EditTransactionRoute(val transactionId: Long) : NavKey

@Serializable
object HistoryRoute : NavKey

@Serializable
object AnalyticsRoute : NavKey

@Serializable
object SettingsRoute : NavKey
