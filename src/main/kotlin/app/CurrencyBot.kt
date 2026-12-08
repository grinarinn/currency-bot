package app

import bot.CommandRouter
import telegram.Keyboards
import telegram.Message
import telegram.TelegramClient
import telegram.TelegramException
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Главный цикл бота: получить новые сообщения -> обработать -> ответить -> снова ждать
 *
 * Сам ничего не считает: ответы готовит [CommandRouter], а с Telegram общается [TelegramClient]
 * Ошибка в одном сообщении или временный обрыв сети бота не останавливают
 */
class CurrencyBot(
    private val telegram: TelegramClient,
    private val router: CommandRouter
) {
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm:ss")

    @Volatile
    private var running = true

    fun run() {
        val botName = try {
            telegram.getBotName()
        } catch (e: TelegramException) {
            if (e.code == UNAUTHORIZED) {
                log("Telegram не принял токен. Проверьте токен в bot.properties.")
            } else {
                log("Не удалось подключиться к Telegram: ${e.message}")
            }
            return
        }
        log("Бот @$botName запущен. Остановить — красный квадрат в IDEA или Ctrl+C.")

        var offset = 0L
        while (running) {
            val updates = try {
                telegram.getUpdates(offset)
            } catch (e: TelegramException) {
                log("Ошибка получения сообщений: ${e.message}. Повтор через $RETRY_SECONDS с.")
                pause()
                continue
            }
            for (update in updates) {
                // следующий запрос начнём со следующего события — это "подтверждение" получения
                offset = update.updateId + 1
                update.message?.let { handle(it) }
            }
        }
    }

    fun stop() {
        running = false
    }

    private fun handle(message: Message) {
        val chatId = message.chat?.id ?: return
        // сообщения от других ботов игнорируем, чтобы боты не отвечали друг другу бесконечно
        if (message.from?.isBot == true) return

        val text = message.text
        val reply = try {
            if (text == null) {
                "Я понимаю только текст 🙂 Напишите /help."
            } else {
                log("[$chatId] ${message.from?.firstName ?: "?"}: $text")
                router.handle(chatId, message.from?.firstName, text)
            }
        } catch (e: Exception) {
            // непредвиденная ошибка в одной команде не должна ронять бота
            log("Ошибка при обработке «$text»: $e")
            "Что-то пошло не так. Попробуйте ещё раз или напишите /help."
        }

        try {
            telegram.sendMessage(chatId, reply, Keyboards.mainMenu)
        } catch (e: TelegramException) {
            log("Не удалось отправить ответ в чат $chatId: ${e.message}")
        }
    }

    private fun pause() {
        try {
            Thread.sleep(RETRY_SECONDS * 1000L)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            running = false
        }
    }

    private fun log(text: String) = println("${LocalTime.now().format(timeFormat)} $text")

    private companion object {
        const val UNAUTHORIZED = 401
        const val RETRY_SECONDS = 5
    }
}
