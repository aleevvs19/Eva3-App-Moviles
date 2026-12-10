package cl.duoc.evaluacion2.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "contenidos_locales")
data class ContenidoLocal(
    @PrimaryKey
    val id: Long,
    val asignaturaId: String,
    val unidad: String,
    val descripcionOA: String,
    val explicacion: String,
    val tituloActividad: String,
    val archivoNombre: String?,
    val archivoTipo: String?,
    val archivoVersion: String?,
    val rutaLocal: String?,
    val preguntasJson: String,
    val resultados: String,
    val completado: Boolean
)

data class PreguntaLocal(
    val id: Long,
    val texto: String,
    val opcionA: String,
    val opcionB: String,
    val opcionC: String
)

fun serializarPreguntas(lista: List<PreguntaLocal>): String {
    val array = JSONArray()
    lista.forEach {
        array.put(
            JSONObject()
                .put("id", it.id)
                .put("texto", it.texto)
                .put("a", it.opcionA)
                .put("b", it.opcionB)
                .put("c", it.opcionC)
        )
    }
    return array.toString()
}

fun ContenidoLocal.listaPreguntas(): List<PreguntaLocal> {
    return try {
        val array = JSONArray(preguntasJson)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            PreguntaLocal(
                id = o.getLong("id"),
                texto = o.getString("texto"),
                opcionA = o.getString("a"),
                opcionB = o.getString("b"),
                opcionC = o.getString("c")
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
}

// Formato guardado: "idPregunta:1,idPregunta:0" (1 = acertó, 0 = falló)
fun ContenidoLocal.mapaResultados(): Map<Long, Boolean> {
    return resultados.split(",").mapNotNull { par ->
        val partes = par.split(":")
        val id = partes.getOrNull(0)?.toLongOrNull()
        val valor = partes.getOrNull(1)
        if (id != null && valor != null) id to (valor == "1") else null
    }.toMap()
}

@Dao
interface ContenidoLocalDao {

    @Query("SELECT * FROM contenidos_locales ORDER BY asignaturaId, id")
    suspend fun todos(): List<ContenidoLocal>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(contenido: ContenidoLocal)

    @Query("DELETE FROM contenidos_locales WHERE id = :id")
    suspend fun borrar(id: Long)
}