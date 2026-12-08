package bot

import java.util.concurrent.ConcurrentHashMap

/**
 * Настройки пользователей: список избранных валют для каждого чата
 * Хранится в памяти, пока бот запущен
 */
class UserSettings(private val defaultFavorites: List<String> = listOf("USD", "EUR", "CNY")) {

    // ConcurrentHashMap — безопасна, даже если к ней обратятся из разных потоков
    private val favorites = ConcurrentHashMap<Long, List<String>>()

    fun favoritesOf(chatId: Long): List<String> = favorites[chatId] ?: defaultFavorites

    fun setFavorites(chatId: Long, codes: List<String>) {
        favorites[chatId] = codes.map { it.uppercase() }.distinct()
    }
}
