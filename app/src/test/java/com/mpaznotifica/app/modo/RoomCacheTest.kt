package com.mpaznotifica.app.modo

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mpaznotifica.app.data.MockData
import com.mpaznotifica.app.data.local.AppDatabase
import com.mpaznotifica.app.data.repository.FuenteLocal
import com.mpaznotifica.app.data.repository.ModoEnMemoria
import com.mpaznotifica.app.data.repository.RoomCache
import com.mpaznotifica.app.data.repository.SelectorFuente
import com.mpaznotifica.app.model.CanalDespacho
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class RoomCacheTest {
    private lateinit var contexto: Context
    private lateinit var db: AppDatabase
    private lateinit var cache: RoomCache
    private val nombre = "room-local-test-${UUID.randomUUID()}.db"
    private val comunicado = MockData.comunicados.first().copy(
        id = "REGISTRO-LOCAL",
        adjuntoPdfNombre = "aviso.pdf",
        fechaHora = "2026-11-20 09:00:00"
    )
    private val envios = MockData.envios.filter { it.comunicacionId == "C1" }.map {
        it.copy(id = "PRUEBA-${it.id}", comunicacionId = comunicado.id)
    }

    @Before
    fun abrirBaseAislada() {
        contexto = RuntimeEnvironment.getApplication()
        db = Room.databaseBuilder(contexto, AppDatabase::class.java, nombre)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    AppDatabase.crearProteccion(db)
                }
            })
            .build()
        cache = RoomCache(db)
    }

    @After
    fun cerrarBaseAislada() {
        db.close()
        contexto.deleteDatabase(nombre)
    }

    @Test
    fun siembraLasRelacionesDeReferenciaYLaBitacoraUnaSolaVez() = runBlocking {
        val repositorio = SelectorFuente(ModoEnMemoria(inicialLocal = true), FuenteLocal(cache))
        repositorio.asegurarDatosIniciales()
        repositorio.asegurarDatosIniciales()
        RoomCache(db).asegurarDatosIniciales()

        assertEquals(MockData.usuarios.toSet(), repositorio.usuarios.first().toSet())
        assertEquals(MockData.talleres.toSet(), repositorio.talleres.first().toSet())
        assertEquals(MockData.estudiantes.toSet(), repositorio.estudiantes.first().toSet())
        assertEquals(MockData.apoderados.toSet(), repositorio.apoderados.first().toSet())
        assertEquals(MockData.comunicados.sortedByDescending { it.fechaHora }, repositorio.comunicaciones.first())
        assertEquals(MockData.envios.toSet(), repositorio.envios.first().toSet())
        assertEquals(MockData.usuarios.size, db.usuarioDao().contar())
        assertEquals(MockData.usuarios.first(), repositorio.buscarUsuario("  INSPECTORIA@MPAZNOTIFICA.CL "))
        assertNull(repositorio.buscarUsuario("inexistente@ejemplo.cl"))
    }

    @Test
    fun conservaElComunicadoLosEnviosYElCanalAlReabrirElArchivo() = runBlocking {
        cache.asegurarDatosIniciales()
        cache.guardarRegistro(comunicado, envios)
        assertTrue(cache.guardarCanal("AP1", CanalDespacho.WHATSAPP))
        assertFalse(cache.guardarCanal("AP-INEXISTENTE", CanalDespacho.EMAIL))
        db.close()

        db = Room.databaseBuilder(contexto, AppDatabase::class.java, nombre).build()
        cache = RoomCache(db)
        cache.asegurarDatosIniciales()

        assertEquals(comunicado, cache.comunicaciones.first().single { it.id == comunicado.id })
        assertEquals(envios.toSet(), cache.envios.first().filter { it.comunicacionId == comunicado.id }.toSet())
        val apoderado = MockData.apoderados.first { it.id == "AP1" }
        assertEquals(apoderado.copy(canalPreferente = CanalDespacho.WHATSAPP),
            cache.apoderados.first().single { it.id == apoderado.id })
        verificarProteccionBitacora()
    }

    @Test
    fun unEnvioConApoderadoInexistenteRevierteElComunicadoYLosOtrosEnvios() = runBlocking {
        cache.asegurarDatosIniciales()
        val filaInvalida = envios.last().copy(apoderadoId = "AP-INEXISTENTE")
        val error = runCatching { cache.guardarRegistro(comunicado, envios.dropLast(1) + filaInvalida) }
            .exceptionOrNull()

        assertTrue("Se esperaba una violación de clave foránea y se obtuvo $error", error is SQLiteConstraintException)
        assertEquals(MockData.comunicados.toSet(), cache.comunicaciones.first().toSet())
        assertEquals(MockData.envios.toSet(), cache.envios.first().toSet())
    }

    @Test
    fun bitacoraBloqueaCambiosYRestablecerReponeDatosSinDejarlaDesprotegida() = runBlocking {
        cache.asegurarDatosIniciales()
        cache.guardarRegistro(comunicado, envios)
        assertTrue(cache.guardarCanal("AP1", CanalDespacho.SMS))
        verificarProteccionBitacora()

        cache.restablecer()

        assertEquals(MockData.comunicados.toSet(), cache.comunicaciones.first().toSet())
        assertEquals(MockData.envios.toSet(), cache.envios.first().toSet())
        assertEquals(MockData.apoderados.toSet(), cache.apoderados.first().toSet())
        verificarProteccionBitacora()
    }

    @Test
    fun siFallaRestablecerLaTransaccionConservaDatosYDisparadores() = runBlocking {
        cache.asegurarDatosIniciales()
        cache.guardarRegistro(comunicado, envios)
        assertTrue(cache.guardarCanal("AP1", CanalDespacho.SMS))
        db.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER impedir_resiembra BEFORE INSERT ON comunicaciones
            WHEN NEW.id = 'C1'
            BEGIN SELECT RAISE(ABORT, 'Fallo de prueba al reponer la bitácora'); END
            """.trimIndent()
        )

        val error = runCatching { cache.restablecer() }.exceptionOrNull()

        assertTrue(error is SQLiteConstraintException)
        assertTrue(error?.message.orEmpty().contains("Fallo de prueba al reponer la bitácora"))
        assertEquals((MockData.comunicados + comunicado).toSet(), cache.comunicaciones.first().toSet())
        assertEquals((MockData.envios + envios).toSet(), cache.envios.first().toSet())
        assertEquals(CanalDespacho.SMS, cache.apoderados.first().single { it.id == "AP1" }.canalPreferente)
        verificarProteccionBitacora()
    }

    private fun verificarProteccionBitacora() {
        val sqlite = db.openHelper.writableDatabase
        val operaciones = listOf(
            "UPDATE comunicaciones SET asunto = 'Editado' WHERE id = 'C1'",
            "DELETE FROM comunicaciones WHERE id = 'C1'",
            "UPDATE envios SET detalle = 'Editado' WHERE id = 'EV1'",
            "DELETE FROM envios WHERE id = 'EV1'"
        )
        for (operacion in operaciones) {
            val error = assertThrows(SQLiteConstraintException::class.java) { sqlite.execSQL(operacion) }
            assertTrue(error.message.orEmpty().contains("RN-02"))
        }
    }
}
