import app.CurrencyBot
import bot.Command
import bot.CommandRouter
import bot.RatesFormatter
import bot.UserSettings
import bot.commands.ConvertCommand
import bot.commands.DateCommand
import bot.commands.FavoritesCommand
import bot.commands.HelpCommand
import bot.commands.ListCommand
import bot.commands.MyRatesCommand
import bot.commands.RateCommand
import bot.commands.RatesCommand
import bot.commands.StartCommand
import config.BotConfig
import config.ConfigException
import rates.CbrRatesClient
import rates.CurrencyConverter
import rates.RatesService
import telegram.TelegramClient

/**
 * мэйн)
 */
fun main() {
    val config = try {
        BotConfig.load()
    } catch (e: ConfigException) {
        println(e.message)
        return
    }

    val rates = RatesService(CbrRatesClient())
    val formatter = RatesFormatter()
    val settings = UserSettings()

    val commands = mutableListOf<Command>()
    commands += listOf(
        StartCommand(),
        HelpCommand { commands },
        RatesCommand(rates, formatter),
        RateCommand(rates, formatter),
        ConvertCommand(rates, CurrencyConverter(), formatter),
        MyRatesCommand(settings, rates, formatter),
        FavoritesCommand(settings, rates),
        DateCommand(rates, formatter),
        ListCommand(rates)
    )

    val bot = CurrencyBot(TelegramClient(config.token), CommandRouter(commands))
    // при остановке программы аккуратно завершаем цикл
    Runtime.getRuntime().addShutdownHook(Thread { bot.stop() })
    bot.run()
}
