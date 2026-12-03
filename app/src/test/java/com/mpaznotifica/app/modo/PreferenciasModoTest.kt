package com.mpaznotifica.app.modo

import android.content.Context
import com.mpaznotifica.app.data.repository.PreferenciasModo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class PreferenciasModoTest {
    private val contexto: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun restablecerPreferenciasDePrueba() {
        contexto.getSharedPreferences("mpaz_servidor", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun unCambioSePublicaYUnaNuevaInstanciaRecuperaLaEleccionGuardada() {
        val preferencias = PreferenciasModo(contexto, inicialLocal = true, servidorHabilitado = true)
        assertTrue(preferencias.modoLocal.value)

        preferencias.cambiar(false)

        assertFalse(preferencias.esLocal())
        assertFalse(preferencias.modoLocal.value)
        val nueva = PreferenciasModo(contexto, inicialLocal = true, servidorHabilitado = true)
        assertFalse(nueva.modoLocal.value)
    }

    @Test
    fun servidorDeshabilitadoIgnoraLaEleccionAntiguaYRechazaCambiosDeModo() {
        val anterior = PreferenciasModo(contexto, inicialLocal = true, servidorHabilitado = true)
        anterior.cambiar(false)

        val local = PreferenciasModo(contexto, inicialLocal = false, servidorHabilitado = false)
        local.cambiar(false)
        local.cambiar(true)

        assertTrue(local.esLocal())
        assertTrue(local.modoLocal.value)
        assertFalse(anterior.esLocal())
    }

    @Test
    fun unNuevoValorInicialReemplazaUnaEleccionGuardadaConLaConfiguracionAnterior() {
        PreferenciasModo(contexto, inicialLocal = false, servidorHabilitado = true).cambiar(false)

        val preferencias = PreferenciasModo(contexto, inicialLocal = true, servidorHabilitado = true)

        assertTrue(preferencias.esLocal())
        assertTrue(preferencias.modoLocal.value)
    }
}
