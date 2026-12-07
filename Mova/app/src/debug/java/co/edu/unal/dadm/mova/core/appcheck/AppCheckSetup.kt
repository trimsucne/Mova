package co.edu.unal.dadm.mova.core.appcheck

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Build debug: proveedor de depuración de App Check. Al primer arranque imprime en Logcat
 * (etiqueta DebugAppCheckProvider) un token que hay que registrar en la consola de Firebase:
 * App Check → Apps → Mova → Administrar tokens de depuración.
 */
object AppCheckSetup {
    fun install() {
        Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }
}
