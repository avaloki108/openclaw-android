package com.hollidayhq.openclaw.ui.navigation

sealed class Screen(val route: String, val label: String, val icon: String) {
    data object Dashboard : Screen("dashboard", "Dashboard", "dashboard")
    data object Chat : Screen("chat", "Chat", "chat")
    data object Sessions : Screen("sessions", "Sessions", "list")
    data object Config : Screen("config", "Config", "settings")
    data object Logs : Screen("logs", "Logs", "terminal")
    data object Skills : Screen("skills", "Skills", "extension")
    data object Settings : Screen("settings", "Settings", "tune")
}
