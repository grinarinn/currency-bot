package rates

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * Даёт курсы остальной программе и кэширует их
 *
 * ЦБ обновляет курсы раз в день, поэтому нет смысла ходить на сервер
 * при каждом сообщении: свежие курсы храним [cacheTime], архивные — навсегда
 * (курс за прошедшую дату уже не изменится)
 */
class RatesService(
    private val client: CbrRatesClient,
    private val cacheTime: Duration = Duration.ofMinutes(10)
) {
    private var latest: ExchangeRates? = null
    private var loadedAt: Instant = Instant.MIN
    private val archive = HashMap<LocalDate, ExchangeRates?>()

    /** @throws RatesException если загрузить курсы не удалось и в кэше ничего нет */
    @Synchronized
    fun latest(): ExchangeRates {
        val cached = latest
        if (cached != null && Duration.between(loadedAt, Instant.now()) < cacheTime) {
            return cached
        }
        return try {
            client.fetchLatest().also {
                latest = it
                loadedAt = Instant.now()
            }
        } catch (e: RatesException) {
            // сервер недоступен — лучше показать вчерашние данные, чем ничего
            cached ?: throw e
        }
    }

    /** @return курсы на дату или null, если в этот день курс не устанавливался */
    @Synchronized
    fun onDate(date: LocalDate): ExchangeRates? =
        if (archive.containsKey(date)) archive[date]
        else client.fetchOnDate(date).also { archive[date] = it }
}
