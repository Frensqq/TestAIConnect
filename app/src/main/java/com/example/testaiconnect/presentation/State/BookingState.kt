package com.example.testaiconnect.presentation.state

import com.example.netlib.domain.models.Doctor
import com.example.netlib.domain.models.Pet
import com.example.netlib.domain.models.Service
import com.example.netlib.domain.models.Slot
data class BookingState(
    val isLoading: Boolean = false,
    val message: String = "",
    val text: String = "",
    val services: List<Service> = emptyList(),
    val autoChange: Boolean = true,
    val pets: List<Pet> = emptyList(),
    val doctors: List<Doctor> = emptyList(),
    val slots: List<Slot> = emptyList(),
    val suggestedService: Service? = null,
    val suggestedServiceName: String? = null,
    val probability: Float = 0f,
    val selectedService: Service? = null,
    val selectedPet: Pet? = null,
    val selectedDoctor: Doctor? = null,
    val selectedSlot: Slot? = null,
    val date: String = ""
)
