package telegram

import com.google.gson.annotations.SerializedName

/*
 * Классы повторяют JSON, который присылает и принимает Telegram Bot API
 * Telegram пишет поля через подчёркивание (update_id), а в Kotlin принят camelCase,
 * поэтому имена связываем аннотацией @SerializedName
 * Поля входящих объектов nullable: если Telegram чего-то не пришлёт, будет null, а не падение
 */

/** Общая обёртка ответа: {"ok": true, "result": ...} или {"ok": false, "description": "..."} */
internal class ApiResponse<T>(
    val ok: Boolean = false,
    val result: T? = null,
    val description: String? = null,
    @SerializedName("error_code") val errorCode: Int? = null
)

/** Одно событие: новое сообщение, правка сообщения и т.п. Нас интересуют только сообщения */
data class Update(
    @SerializedName("update_id") val updateId: Long = 0,
    val message: Message? = null
)

data class Message(
    @SerializedName("message_id") val messageId: Long = 0,
    val from: User? = null,
    val chat: Chat? = null,
    /** Текст есть не всегда: у стикеров, фото и голосовых его нет. */
    val text: String? = null
)

data class User(
    val id: Long = 0,
    @SerializedName("is_bot") val isBot: Boolean = false,
    @SerializedName("first_name") val firstName: String? = null,
    val username: String? = null
)

data class Chat(val id: Long = 0)

/** Информация о самом боте  */
internal data class BotInfo(val username: String? = null)

/** Тело запроса sendMessage. Null-поля Gson в JSON не пишет */
internal data class SendMessageRequest(
    @SerializedName("chat_id") val chatId: Long,
    val text: String,
    @SerializedName("reply_markup") val replyMarkup: ReplyKeyboardMarkup? = null
)

/** Клавиатура с кнопками под полем ввода. При нажатии кнопки боту приходит её текст */
data class ReplyKeyboardMarkup(
    val keyboard: List<List<KeyboardButton>>,
    @SerializedName("resize_keyboard") val resizeKeyboard: Boolean = true
)

data class KeyboardButton(val text: String)
