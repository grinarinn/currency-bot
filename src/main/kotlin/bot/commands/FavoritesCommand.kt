package bot.commands

import bot.Command
import bot.CommandContext
import bot.UsageException
import bot.UserSettings
import rates.RatesService

/** Настройка своего списка валют для кнопки «Мои валюты» */
class FavoritesCommand(
    private val settings: UserSettings,
    private val rates: RatesService
) : Command {

    override val names = setOf("/fav", "fav", "избранное")
    override val help = "/fav USD EUR GBP — выбрать свои валюты (до $MAX_FAVORITES)"

    override fun execute(context: CommandContext): String {
        if (context.args.isEmpty()) {
            val current = settings.favoritesOf(context.chatId).joinToString(" ")
            return "Сейчас ваши валюты: $current\nЧтобы изменить, напишите, например: /fav USD EUR GBP"
        }

        val codes = context.args.map { it.uppercase().trim(',', ';') }.filter { it.isNotEmpty() }.distinct()
        if (codes.size > MAX_FAVORITES) {
            throw UsageException("Можно выбрать не больше $MAX_FAVORITES валют.")
        }
        // проверяем, что такие валюты вообще есть у ЦБ
        val today = rates.latest()
        val unknown = codes.filter { today.find(it) == null }
        if (unknown.isNotEmpty()) {
            throw UsageException("Не знаю валюты: ${unknown.joinToString()}. Список кодов — /list")
        }

        settings.setFavorites(context.chatId, codes)
        return "Готово! Ваши валюты: ${codes.joinToString(" ")}\nСмотреть курсы — кнопка «⭐ Мои валюты»."
    }

    private companion object {
        const val MAX_FAVORITES = 10
    }
}
