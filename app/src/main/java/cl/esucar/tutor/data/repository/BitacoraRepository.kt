package cl.esucar.tutor.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import cl.esucar.tutor.data.local.BitacoraDb
import cl.esucar.tutor.data.local.SesionStore
import cl.esucar.tutor.data.local.BitacoraDb.Companion.CREADO
import cl.esucar.tutor.data.local.BitacoraDb.Companion.ETAPA
import cl.esucar.tutor.data.local.BitacoraDb.Companion.ID
import cl.esucar.tutor.data.local.BitacoraDb.Companion.TABLA
import cl.esucar.tutor.data.local.BitacoraDb.Companion.TEXTO
import cl.esucar.tutor.domain.model.Avance
import cl.esucar.tutor.domain.repository.BitacoraStore

/**
 * CRUD SQLite de la bitácora. El archivo se resuelve en cada operación según la sesión activa
 * (bitacora_<últimos 16 caracteres del archivo de la cuenta>.db), así cambiar de cuenta cambia de base
 * sin reconstruir el repositorio. El nombre es corto para no superar el límite de rutas de Windows en las pruebas.
 * Usa ContentValues y argumentos «?»; nunca concatena datos del usuario en SQL.
 */
class BitacoraRepository(
    private val context: Context,
    private val fixedDataFile: String? = null,
    private val reloj: () -> Long = System::currentTimeMillis
) : BitacoraStore {
    private val nombreDb get() = "bitacora_${(fixedDataFile ?: SesionStore(context).dataFile).takeLast(16)}.db"

    private fun <T> conBase(bloque: (SQLiteDatabase) -> T): T =
        BitacoraDb(context, nombreDb).use { helper -> bloque(helper.writableDatabase) }

    override fun listar(etapa: String): List<Avance> = conBase { db ->
        db.query(TABLA, null, "$ETAPA = ?", arrayOf(etapa), null, null, "$CREADO DESC, $ID DESC").use { c ->
            buildList {
                while (c.moveToNext()) add(Avance(
                    id = c.getLong(c.getColumnIndexOrThrow(ID)),
                    etapa = c.getString(c.getColumnIndexOrThrow(ETAPA)),
                    texto = c.getString(c.getColumnIndexOrThrow(TEXTO)),
                    creado = c.getLong(c.getColumnIndexOrThrow(CREADO))
                ))
            }
        }
    }

    override fun agregar(etapa: String, texto: String): Long = conBase { db ->
        db.insertOrThrow(TABLA, null, ContentValues().apply {
            put(ETAPA, etapa); put(TEXTO, texto.trim()); put(CREADO, reloj())
        })
    }

    override fun eliminar(id: Long): Boolean = conBase { db ->
        db.delete(TABLA, "$ID = ?", arrayOf(id.toString())) == 1
    }
}
