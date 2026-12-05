package com.finanza.presentation.navigation

object FinanzaRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val RESET_PASSWORD = "reset_password/{email}"
    fun resetPassword(email: String): String = "reset_password/${java.net.URLEncoder.encode(email, "UTF-8")}"

    // Rutas principales con barra inferior (Inicio, Movimientos, +, Productos, Más)
    const val DASHBOARD = "dashboard"
    const val MOVEMENTS = "movements"
    const val PRODUCTS = "products"
    const val MORE_OPTIONS = "more_options"

    // Rutas financieras y de cuenta accesibles desde Dashboard, Productos, Más opciones y FAB
    const val USER_PROFILE = "user_profile"
    const val STATISTICS = "statistics"
    const val BUDGETS = "budgets"
    const val QUICK_REGISTER = "quick_register"
    const val ACCOUNTS = "accounts"
    const val TRANSFERS = "transfers"
    const val PAY = "pay"
    const val CREDITS = "credits"
    const val SAVINGS = "savings"
    const val RECURRING = "recurring"
    const val NOTIFICATIONS = "notifications"
    const val NOTIFICATION_SETTINGS = "notification_settings"
    const val CATEGORIES = "categories"
    const val CALENDAR = "calendar"
    const val INSIGHTS = "insights"
    const val PERSONAL_DEBTS = "personal_debts"
}
