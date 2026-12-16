package com.example.casosemestral.repository

import com.example.casosemestral.data.ExchangeRates
import com.example.casosemestral.network.PublicApiService

/** Tasas de cambio de la API externa, separada del backend propio. */
class ExchangeRateRepository(
    private val api: PublicApiService,
    onError: (Throwable, String) -> Unit
) : BaseRepository(onError) {

    override val name = "ExchangeRateRepository"

    suspend fun load(): ApiResult<ExchangeRates> =
        request("cargar", { api.getTasasCambio() }) { dto ->
            ExchangeRates(
                usdPerClp = requireNotNull(dto.rates?.get("USD")) { "La API no entregó la tasa USD" },
                eurPerClp = requireNotNull(dto.rates?.get("EUR")) { "La API no entregó la tasa EUR" },
                updatedAt = dto.actualizado.orEmpty()
            )
        }
}
