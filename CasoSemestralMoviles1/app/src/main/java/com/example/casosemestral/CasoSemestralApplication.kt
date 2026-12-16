package com.example.casosemestral

import android.app.Application
import android.util.Log
import com.example.casosemestral.util.CrashLogger

class CasoSemestralApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Guarda un informe y deja que Android cierre la app con normalidad.
        // Si no se delega al handler original, el hilo principal muere y la app queda congelada.
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("CrashPrevention", "Error no controlado: ${throwable.localizedMessage}", throwable)

            // guardar log crasheo
            CrashLogger.saveCrashLog(applicationContext, throwable, "GlobalUncaughtHandler")
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
