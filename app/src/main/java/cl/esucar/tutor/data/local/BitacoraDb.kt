package cl.esucar.tutor.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Base SQLite LOCAL que guarda en caché la bitácora recibida de avances-service.
 * Cada cuenta tiene su propio archivo .db. El id es el mismo que asigna el servidor.
 */
class BitacoraDb(context: Context, nombreArchivo: String) : SQLiteOpenHelper(context, nombreArchivo, null, VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE $TABLA (
                $ID INTEGER PRIMARY KEY,
                $ETAPA TEXT NOT NULL,
                $TEXTO TEXT NOT NULL,
                $CREADO INTEGER NOT NULL,
                $AUTOR TEXT NOT NULL DEFAULT '',
                $COMENTARIO TEXT NOT NULL DEFAULT '',
                $REVISOR TEXT NOT NULL DEFAULT ''
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_${TABLA}_$ETAPA ON $TABLA($ETAPA)")
    }

    /** v1 → v2: la bitácora pasa a ser caché del servidor; se agregan autor, comentario y revisor. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLA ADD COLUMN $AUTOR TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE $TABLA ADD COLUMN $COMENTARIO TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE $TABLA ADD COLUMN $REVISOR TEXT NOT NULL DEFAULT ''")
        }
    }

    companion object {
        const val VERSION = 2
        const val TABLA = "avances"
        const val ID = "id"
        const val ETAPA = "etapa"
        const val TEXTO = "texto"
        const val CREADO = "creado"
        const val AUTOR = "autor"
        const val COMENTARIO = "comentario"
        const val REVISOR = "revisor"
    }
}
