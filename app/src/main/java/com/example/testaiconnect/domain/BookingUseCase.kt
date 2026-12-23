package com.example.testaiconnect.Domain

import com.example.netlib.di.HvostNetLib
import com.example.netlib.domain.models.AuthRequest
import com.example.netlib.domain.models.UpdateAppointment

class BookingUseCase(
    private val library: HvostNetLib,
    classifierFactory: () -> ServiceClassification
) {
    private val classifierDelegate = lazy(classifierFactory)
    private val classifier by classifierDelegate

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

    fun classify(text: String): Pair<String, Float>? = classifier.classify(text)

    fun close() {
        if (classifierDelegate.isInitialized()) classifier.close()
    }
}
