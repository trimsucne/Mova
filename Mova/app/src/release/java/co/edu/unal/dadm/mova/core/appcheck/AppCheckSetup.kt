package co.edu.unal.dadm.mova.core.appcheck

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Build release: App Check con Play Integrity. Requiere registrar la app en la consola de Firebase
 * (App Check → Play Integrity) con la huella SHA-256 del certificado de firma.
 */
object AppCheckSetup {
    fun install() {
        Firebase.appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
    }
}
