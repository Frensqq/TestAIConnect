package com.example.testaiconnect.Domain

import android.content.Context
import com.example.netlib.di.HvostNetLib
import com.example.netlib.domain.models.AuthRequest
import com.example.netlib.domain.models.UpdateAppointment
import com.example.testaiconnect.data.ServiceClassifier

class BookingUseCase(
    private val library: HvostNetLib,
    context: Context
) {
    private val appContext = context.applicationContext
    private var classifier: ServiceClassifier? = null

    suspend fun login() = library.authRepository.auth(
        AuthRequest(identity = "demo@hvost.local", password = "Demo2027!")
    )

    suspend fun getServices() = library.catalogRepository.getService(sort = "sort")
    suspend fun getPets() = library.petRepository.getPets()
    suspend fun getDoctors(serviceId: String) = library.catalogRepository.doctorsForService(serviceId)
    suspend fun getSlots(doctorId: String, date: String) = library.appointmentRepository.getSlots(doctorId, date)

    suspend fun book(petId: String, doctorId: String, serviceId: String, start: String) =
        library.appointmentRepository.postAppointments(
            UpdateAppointment(
                pet = petId,
                doctor = doctorId,
                service = serviceId,
                start = start,
                comment = ""
            )
        )

    fun classify(text: String): Pair<String, Float>? {
        val model = classifier ?: ServiceClassifier(appContext).also { classifier = it }
        return model.classify(text)
    }

    fun close() {
        classifier?.close()
        classifier = null
    }
}
