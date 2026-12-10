package cl.duoc.evaluacion2.remote

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Streaming

data class LoginRequest(
    val correo: String,
    val password: String,
    val perfil: String
)

data class LoginResponse(
    val token: String,
    val perfil: String,
    val nombre: String
)

data class PreguntaDto(
    val id: Long?,
    val orden: Int?,
    val texto: String,
    val opcionA: String,
    val opcionB: String,
    val opcionC: String,
    val respuestaCorrecta: String?,
    val explicacion: String?
)

data class PreguntaRequest(
    val texto: String,
    val opcionA: String,
    val opcionB: String,
    val opcionC: String,
    val respuestaCorrecta: String,
    val explicacion: String?
)

data class ContenidoDto(
    val id: Long,
    val asignaturaId: String,
    val unidad: String,
    val codigoOA: String?,
    val descripcionOA: String,
    val explicacion: String,
    val tituloActividad: String,
    val pregunta: String,
    val estado: String,
    val observacion: String?,
    val autorCorreo: String?,
    val autorPerfil: String?,
    val actualizado: String?,
    val archivoNombre: String?,
    val archivoTipo: String?,
    val archivoRuta: String?,
    val opcionA: String?,
    val opcionB: String?,
    val opcionC: String?,
    val respuestaCorrecta: String?,
    val preguntas: List<PreguntaDto>? = null
)

data class ContenidoRequest(
    val asignaturaId: String,
    val unidad: String,
    val codigoOA: String,
    val descripcionOA: String,
    val explicacion: String,
    val tituloActividad: String,
    val pregunta: String,
    val opcionA: String? = null,
    val opcionB: String? = null,
    val opcionC: String? = null,
    val respuestaCorrecta: String? = null,
    val preguntas: List<PreguntaRequest>? = null
)

data class CambioEstadoRequest(
    val accion: String,
    val observacion: String?
)

data class RespuestaRequest(
    val opcion: String,
    val preguntaId: Long? = null
)

data class RespuestaResultado(
    val correcta: Boolean,
    val respuestaCorrecta: String,
    val explicacion: String? = null
)

data class AsignacionDto(
    val contenidoId: Long,
    val disponibleDesde: String,
    val maxIntentos: Int
)

data class AsignacionRequest(
    val disponibleDesde: String,
    val maxIntentos: Int
)

interface ApiService {

    @POST("api/auth/login")
    suspend fun login(@Body datos: LoginRequest): LoginResponse

    @GET("api/contenidos")
    suspend fun contenidos(): List<ContenidoDto>

    @POST("api/contenidos")
    suspend fun crearContenido(@Body datos: ContenidoRequest): ContenidoDto

    @PUT("api/contenidos/{id}")
    suspend fun editarContenido(
        @Path("id") id: Long,
        @Body datos: ContenidoRequest
    ): ContenidoDto

    @PUT("api/contenidos/{id}/estado")
    suspend fun cambiarEstado(
        @Path("id") id: Long,
        @Body datos: CambioEstadoRequest
    ): ContenidoDto

    @Multipart
    @POST("api/contenidos/{id}/archivo")
    suspend fun subirArchivo(
        @Path("id") id: Long,
        @Part archivo: MultipartBody.Part
    ): ContenidoDto

    @POST("api/contenidos/{id}/responder")
    suspend fun responder(
        @Path("id") id: Long,
        @Body datos: RespuestaRequest
    ): RespuestaResultado

    @GET("api/asignaciones")
    suspend fun asignaciones(): List<AsignacionDto>

    @PUT("api/asignaciones/{contenidoId}")
    suspend fun asignar(
        @Path("contenidoId") contenidoId: Long,
        @Body datos: AsignacionRequest
    ): AsignacionDto

    @Streaming
    @GET("api/contenidos/{id}/archivo")
    suspend fun descargarArchivo(@Path("id") id: Long): ResponseBody
}