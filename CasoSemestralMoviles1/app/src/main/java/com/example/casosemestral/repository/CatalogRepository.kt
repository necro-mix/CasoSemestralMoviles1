package com.example.casosemestral.repository

import com.example.casosemestral.data.Product
import com.example.casosemestral.data.Program
import com.example.casosemestral.data.SuccessStory
import com.example.casosemestral.network.DjangoApiService
import com.example.casosemestral.network.HistoriaExitoDto
import com.example.casosemestral.network.ProductoDto
import com.example.casosemestral.network.ProgramaDto
import retrofit2.Response

/**
 * Repositorio genérico de contenido de solo lectura.
 * [load] es igual para todos; cada subclase define de dónde lee y cómo convierte los datos.
 *
 * @param D tipo que entrega la API
 * @param M modelo que usa la app
 */
abstract class CatalogRepository<D, M>(onError: (Throwable, String) -> Unit) : BaseRepository(onError) {

    protected abstract suspend fun fetch(): Response<List<D>>

    protected abstract fun toModel(dto: D): M

    suspend fun load(): ApiResult<List<M>> =
        request("cargar", { fetch() }) { items -> items.map { toModel(it) } }
}

class ProductRepository(
    private val api: DjangoApiService,
    onError: (Throwable, String) -> Unit
) : CatalogRepository<ProductoDto, Product>(onError) {

    override val name = "ProductRepository"

    override suspend fun fetch() = api.getProductos()

    override fun toModel(dto: ProductoDto) = Product(
        id = dto.id,
        name = dto.nombre,
        price = dto.precio,
        category = dto.categoria,
        description = dto.descripcion,
        impactNote = dto.notaImpacto,
        isPopular = dto.esPopular
    )
}

class ProgramRepository(
    private val api: DjangoApiService,
    onError: (Throwable, String) -> Unit
) : CatalogRepository<ProgramaDto, Program>(onError) {

    override val name = "ProgramRepository"

    override suspend fun fetch() = api.getProgramas()

    override fun toModel(dto: ProgramaDto) = Program(
        id = dto.id,
        title = dto.titulo,
        category = dto.categoria,
        description = dto.descripcion,
        targetAudience = dto.publicoObjetivo,
        duration = dto.duracion,
        badge = dto.insignia
    )
}

class StoryRepository(
    private val api: DjangoApiService,
    onError: (Throwable, String) -> Unit
) : CatalogRepository<HistoriaExitoDto, SuccessStory>(onError) {

    override val name = "StoryRepository"

    override suspend fun fetch() = api.getHistoriasExito()

    override fun toModel(dto: HistoriaExitoDto) = SuccessStory(
        id = dto.id,
        title = dto.titulo,
        protagonist = dto.protagonista,
        quote = dto.cita,
        storyText = dto.textoHistoria,
        impactBadge = dto.insigniaImpacto,
        year = dto.anio
    )
}
