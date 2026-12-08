package telegram

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.reflect.TypeToken
import java.io.IOException
import java.lang.reflect.Type
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration

/**
 * Работа с Telegram Bot API напрямую через HTTP
 * Знает только, как получить новые сообщения и как отправить ответ
 * Что отвечать — решает не он, а CommandRouter
 */
class TelegramClient(
    token: String,
    apiUrl: String = "https://api.telegram.org",
    private val gson: Gson = Gson()
) {

    private val baseUrl = "$apiUrl/bot$token"

    private val http: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build()

    /** Проверяет токен и возвращает имя бота. */
    fun getBotName(): String {
        val info: BotInfo = call("getMe", null, object : TypeToken<ApiResponse<BotInfo>>() {}.type)
        return info.username ?: "bot"
    }

    /**
     * Long polling: запрос "висит" до [timeoutSec] секунд, пока не придут новые сообщения
     * [offset] — номер первого ещё не обработанного события, так Telegram понимает,
     * что предыдущие мы уже получили и повторно их присылать не нужно
     */
    fun getUpdates(offset: Long, timeoutSec: Int = 30): List<Update> {
        val body = mapOf("offset" to offset, "timeout" to timeoutSec, "allowed_updates" to listOf("message"))
        return call(
            "getUpdates", body,
            object : TypeToken<ApiResponse<List<Update>>>() {}.type,
            requestTimeout = Duration.ofSeconds(timeoutSec + 15L)
        )
    }

    fun sendMessage(chatId: Long, text: String, keyboard: ReplyKeyboardMarkup? = null) {
        // у Telegram ограничение 4096 символов на сообщение — длинный текст обрезаем
        val safeText = if (text.length > MAX_TEXT) text.take(MAX_TEXT - 1) + "…" else text
        call<Any>("sendMessage", SendMessageRequest(chatId, safeText, keyboard),
            object : TypeToken<ApiResponse<Any>>() {}.type)
    }

    /**
     * Общий метод для всех запросов: POST с JSON-телом, разбор ответа
     * @throws TelegramException при ошибке сети или если Telegram ответил ok=false
     */
    private fun <T> call(
        method: String,
        body: Any?,
        responseType: Type,
        requestTimeout: Duration = Duration.ofSeconds(20)
    ): T {
        val request = HttpRequest.newBuilder(URI.create("$baseUrl/$method"))
            .timeout(requestTimeout)
            .header("Content-Type", "application/json; charset=utf-8")
            .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body ?: emptyMap<String, Any>()), StandardCharsets.UTF_8))
            .build()

        val response = try {
            http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        } catch (e: IOException) {
            // в текст ошибки не попадает адрес запроса: в нём токен
            throw TelegramException("нет связи с Telegram (${e.javaClass.simpleName})", e)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw TelegramException("запрос прерван", e)
        }

        val parsed: ApiResponse<T> = try {
            gson.fromJson(response.body(), responseType)
        } catch (e: JsonSyntaxException) {
            null
        } ?: throw TelegramException("непонятный ответ Telegram (код ${response.statusCode()})")

        if (!parsed.ok) {
            val code = parsed.errorCode ?: response.statusCode()
            throw TelegramException("Telegram вернул ошибку $code: ${parsed.description ?: "без описания"}", code = code)
        }
        @Suppress("UNCHECKED_CAST")
        return parsed.result ?: (Unit as T)
    }

    private companion object {
        const val MAX_TEXT = 4096
    }
}

/** Ошибка при обращении к Telegram. [code] — HTTP-код ошибки, если он известен (401 — неверный токен) */
class TelegramException(message: String, cause: Throwable? = null, val code: Int? = null) :
    Exception(message, cause)
