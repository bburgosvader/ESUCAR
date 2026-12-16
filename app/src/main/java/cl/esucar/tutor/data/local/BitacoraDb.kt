package cl.esucar.tutor.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Base SQLite de la bitácora de avances. Cada cuenta local tiene su propio archivo .db. */
class BitacoraDb(context: Context, nombreArchivo: String) : SQLiteOpenHelper(context, nombreArchivo, null, VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE $TABLA (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $ETAPA TEXT NOT NULL,
                $TEXTO TEXT NOT NULL,
                $CREADO INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_${TABLA}_$ETAPA ON $TABLA($ETAPA)")
    }

    /** Versión 1: sin migraciones. Si cambia el esquema, subir VERSION y agregar aquí el ALTER TABLE. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    companion object {
        const val VERSION = 1
        const val TABLA = "avances"
        const val ID = "id"
        const val ETAPA = "etapa"
        const val TEXTO = "texto"
        const val CREADO = "creado"
    }
}
