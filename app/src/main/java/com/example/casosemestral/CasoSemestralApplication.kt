package com.example.casosemestral

import android.app.Application
import com.example.casosemestral.data.RegistrationRepository
import com.example.casosemestral.data.local.CorpalivDatabase

class CasoSemestralApplication : Application() {
    lateinit var registrationRepository: RegistrationRepository
        private set

    override fun onCreate() {
        super.onCreate()
        registrationRepository = RegistrationRepository(
            CorpalivDatabase.getInstance(this).registrationDao()
        )
    }
}
