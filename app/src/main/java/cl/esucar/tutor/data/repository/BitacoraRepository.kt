package cl.esucar.tutor.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import cl.esucar.tutor.data.local.BitacoraDb
import cl.esucar.tutor.data.local.BitacoraDb.Companion.AUTOR
import cl.esucar.tutor.data.local.BitacoraDb.Companion.COMENTARIO
import cl.esucar.tutor.data.local.BitacoraDb.Companion.CREADO
import cl.esucar.tutor.data.local.BitacoraDb.Companion.ETAPA
import cl.esucar.tutor.data.local.BitacoraDb.Companion.ID
import cl.esucar.tutor.data.local.BitacoraDb.Companion.REVISOR
import cl.esucar.tutor.data.local.BitacoraDb.Companion.TABLA
import cl.esucar.tutor.data.local.BitacoraDb.Companion.TEXTO
import cl.esucar.tutor.data.local.SesionStore
import cl.esucar.tutor.domain.model.Avance
import cl.esucar.tutor.domain.repository.BitacoraStore

/**
 * Caché SQLite de la bitácora. El archivo se resuelve en cada operación según la sesión activa
 * (bitacora_<últimos 16 caracteres del archivo de la cuenta>.db), así cambiar de cuenta cambia de base.
 * Usa ContentValues y argumentos «?»; nunca concatena datos del usuario en SQL.
 */
class BitacoraRepository(
    private val context: Context,
    private val fixedDataFile: String? = null,
) : BitacoraStore {
    private val nombreDb get() = "bitacora_${(fixedDataFile ?: SesionStore(context).dataFile).takeLast(16)}.db"

    private fun <T> conBase(bloque: (SQLiteDatabase) -> T): T =
        BitacoraDb(context, nombreDb).use { helper -> bloque(helper.writableDatabase) }

    private fun valores(a: Avance) = ContentValues().apply {
        put(ID, a.id); put(ETAPA, a.etapa); put(TEXTO, a.texto); put(CREADO, a.creado)
        put(AUTOR, a.autorNombre); put(COMENTARIO, a.comentario); put(REVISOR, a.revisor)
    }

    override fun listar(etapa: String): List<Avance> = conBase { db ->
        db.query(TABLA, null, "$ETAPA = ?", arrayOf(etapa), null, null, "$CREADO DESC, $ID DESC").use { c ->
            buildList {
                while (c.moveToNext()) add(Avance(
                    id = c.getLong(c.getColumnIndexOrThrow(ID)),
                    etapa = c.getString(c.getColumnIndexOrThrow(ETAPA)),
                    texto = c.getString(c.getColumnIndexOrThrow(TEXTO)),
                    creado = c.getLong(c.getColumnIndexOrThrow(CREADO)),
                    autorNombre = c.getString(c.getColumnIndexOrThrow(AUTOR)),
                    comentario = c.getString(c.getColumnIndexOrThrow(COMENTARIO)),
                    revisor = c.getString(c.getColumnIndexOrThrow(REVISOR)),
                ))
            }
        }
    }

    override fun reemplazar(etapa: String, avances: List<Avance>) = conBase { db ->
        db.beginTransaction()
        try {
            db.delete(TABLA, "$ETAPA = ?", arrayOf(etapa))
            avances.forEach { db.insertWithOnConflict(TABLA, null, valores(it), SQLiteDatabase.CONFLICT_REPLACE) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    override fun guardar(avance: Avance) = conBase { db ->
        db.insertWithOnConflict(TABLA, null, valores(avance), SQLiteDatabase.CONFLICT_REPLACE)
        Unit
    }

    override fun eliminar(id: Long): Boolean = conBase { db ->
        db.delete(TABLA, "$ID = ?", arrayOf(id.toString())) == 1
    }
}
