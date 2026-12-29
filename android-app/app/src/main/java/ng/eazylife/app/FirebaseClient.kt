package ng.eazylife.app

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth

object FirebaseClient {
    @Volatile private var initialized = false

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return
        FirebaseApp.initializeApp(context)
        FirebaseAppCheck.getInstance().also { AppCheckInstaller.install(it) }
        initialized = true
    }

    fun firestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    fun auth(): FirebaseAuth = FirebaseAuth.getInstance()
}
