package com.example.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object OnlineRoute

@Serializable
object FavoritesRoute

@Serializable
object ProfileRoute

@Serializable
data class CategoryRoute(val categoryKey: String)

@Serializable
data class ToolRoute(val toolId: String)
