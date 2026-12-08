package config

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties

/**
 * Настройки бота. Токен в коде не хранится (его нельзя выкладывать в Git),
 * поэтому беру его из переменной окружения или из локального файла bot.properties,
 * который добавлен в .gitignore
 */
class BotConfig(val token: String) {

    companion object {
        private const val ENV_NAME = "TELEGRAM_BOT_TOKEN"
        private const val PROPERTY_NAME = "token"

        /**
         * @throws ConfigException если токен не найден ни в окружении, ни в файле
         */
        fun load(file: Path = Path.of("bot.properties")): BotConfig {
            // 1) переменная окружения — удобно, если бот запускается на сервере
            System.getenv(ENV_NAME)?.trim()?.takeIf { it.isNotEmpty() }?.let { return BotConfig(it) }

            // 2) файл bot.properties в папке проекта со строкой token=...
            if (!Files.isRegularFile(file)) {
                throw ConfigException(
                    "Не найден токен бота. Создайте файл ${file.toAbsolutePath()} со строкой\n" +
                            "$PROPERTY_NAME=ВАШ_ТОКЕН_ОТ_BOTFATHER\n" +
                            "или задайте переменную окружения $ENV_NAME."
                )
            }
            val properties = Properties()
            try {
                Files.newBufferedReader(file).use { properties.load(it) }
            } catch (e: IOException) {
                throw ConfigException("Не удалось прочитать ${file.fileName}: ${e.message}")
            }
            val token = properties.getProperty(PROPERTY_NAME)?.trim()
            if (token.isNullOrEmpty()) {
                throw ConfigException("В файле ${file.fileName} нет строки $PROPERTY_NAME=...")
            }
            return BotConfig(token)
        }
    }
}

class ConfigException(message: String) : Exception(message)
