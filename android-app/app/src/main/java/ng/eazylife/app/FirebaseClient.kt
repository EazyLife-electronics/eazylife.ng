package ng.eazylife.app

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseClient {
    @Volatile private var initialized = false

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return
        FirebaseApp.initializeApp(context)
        val appCheck = FirebaseAppCheck.getInstance()
        AppCheckInstaller.install(appCheck) else {
            appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
        }
        initialized = true
    }

    fun firestore(): FirebaseFirestore = FirebaseFirestore.getInstance()
}
