package com.connor.presenter.data

/** A published deck as reported by GET /present/decks (no key). */
data class DeckInfo(
    val slug: String,
    val title: String,
    val active: Boolean,
)

/** Result of GET /present/active - which deck has a live display right now. */
data class ActiveDeck(
    val slug: String?,
    val title: String?,
    val hasDisplay: Boolean,
)

/** Realtime slide state pushed from the display via the /ws hub. */
data class DeckState(
    val h: Int = 0,
    val v: Int = 0,
    val f: Int = 0,
    val total: Int = 0,
    val notes: String = "",
    val paused: Boolean = false,
    val overview: Boolean = false,
)

enum class ConnState { DISCONNECTED, CONNECTING, CONNECTED, FAILED }
