package com.connor.presenter.ui

/** Back-stack destinations. The app auto-controls the active deck from Home. */
sealed class Screen {
    /** Polls /present/active and drives the live deck (or shows the empty state). */
    object Home : Screen()

    /** Edit api/present base URLs + controller token. */
    object Settings : Screen()
}
