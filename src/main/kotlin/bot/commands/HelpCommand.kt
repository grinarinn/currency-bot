package bot.commands

import bot.Command
import bot.CommandContext
import telegram.Keyboards

/**
 * Справка. Список команд собирается из их собственных описаний,
 * поэтому при добавлении новой команды справку править не нужно
 */
class HelpCommand(private val allCommands: () -> List<Command>) : Command {

    override val names = setOf("/help", "help", "помощь", Keyboards.HELP.lowercase())
    override val help = "/help — список команд"

    override fun execute(context: CommandContext): String {
        val lines = allCommands().joinToString("\n") { "• ${it.help}" }
        return "Команды бота:\n$lines\n\nМожно писать и без слэша: «usd», «100 usd в eur»."
    }
}
