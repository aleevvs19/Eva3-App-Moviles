package cl.duoc.evaluacion2.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "contenidos_locales")
data class ContenidoLocal(
    @PrimaryKey
    val id: Long,
    val asignaturaId: String,
    val unidad: String,
    val descripcionOA: String,
    val explicacion: String,
    val tituloActividad: String,
    val pregunta: String,
    val opcionA: String?,
    val opcionB: String?,
    val opcionC: String?,
    val archivoNombre: String?,
    val archivoTipo: String?,
    val archivoVersion: String?,
    val rutaLocal: String?,
    val completado: Boolean,
    val acerto: Boolean?
)

@Dao
interface ContenidoLocalDao {

    @Query("SELECT * FROM contenidos_locales ORDER BY asignaturaId, id")
    suspend fun todos(): List<ContenidoLocal>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(contenido: ContenidoLocal)

    @Query("DELETE FROM contenidos_locales WHERE id = :id")
    suspend fun borrar(id: Long)
}