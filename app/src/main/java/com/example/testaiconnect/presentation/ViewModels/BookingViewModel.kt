package com.example.testaiconnect.presentation.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.netlib.domain.models.Doctor
import com.example.netlib.domain.models.NetworkResult
import com.example.netlib.domain.models.Pet
import com.example.netlib.domain.models.Service
import com.example.netlib.domain.models.Slot
import com.example.testaiconnect.Domain.BookingUseCase
import com.example.testaiconnect.presentation.state.BookingState
import kotlinx.coroutines.launch

class BookingViewModel(private val useCase: BookingUseCase) : ViewModel() {
    private var _state by mutableStateOf(BookingState())
    val state: BookingState get() = _state

    init {
        loadData()
    }

    fun onTextChanged(text: String) {
        _state = _state.copy(text = text, suggestedService = null, probability = 0f, message = "")
    }

    fun onClassify() {
        try {
            val result = useCase.classify(_state.text)
            val service = result?.let { pair -> _state.services.firstOrNull { it.code == pair.first } }
            _state = if (result != null && service != null) {
                _state.copy(suggestedService = service, probability = result.second, message = "")
            } else {
                _state.copy(suggestedService = null, message = "Подсказка не найдена. Выберите услугу вручную.")
            }
        } catch (_: Exception) {
            _state = _state.copy(suggestedService = null, message = "Модель недоступна. Выберите услугу вручную.")
        }
    }

    fun onSelectService(service: Service) {
        _state = _state.copy(
            selectedService = service,
            doctors = emptyList(),
            selectedDoctor = null,
            slots = emptyList(),
            selectedSlot = null
        )
    }

    fun onSelectSuggestedService() {
        _state.suggestedService?.let(::onSelectService)
    }

    fun onSelectPet(pet: Pet) {
        _state = _state.copy(selectedPet = pet)
    }

    fun onNext() = viewModelScope.launch {
        val serviceId = _state.selectedService?.id ?: return@launch
        if (_state.selectedPet == null) return@launch
        _state = _state.copy(isLoading = true, message = "")
        val result = useCase.getDoctors(serviceId)
        _state = if (result is NetworkResult.Success) {
            _state.copy(
                doctors = result.data.items,
                selectedDoctor = null,
                slots = emptyList(),
                selectedSlot = null,
                isLoading = false,
                message = if (result.data.items.isEmpty()) "Врачи для услуги не найдены." else ""
            )
        } else {
            _state.copy(isLoading = false, message = errorMessage(result))
        }
    }

    fun onSelectDoctor(doctor: Doctor) {
        _state = _state.copy(selectedDoctor = doctor, slots = emptyList(), selectedSlot = null)
    }

    fun onDateChanged(date: String) {
        _state = _state.copy(date = date, slots = emptyList(), selectedSlot = null)
    }

    fun onLoadSlots() = viewModelScope.launch {
        val doctorId = _state.selectedDoctor?.id ?: return@launch
        _state = _state.copy(isLoading = true, message = "")
        val result = useCase.getSlots(doctorId, _state.date)
        _state = if (result is NetworkResult.Success) {
            val slots = result.data.slots.filter { it.free }
            _state.copy(
                slots = slots,
                selectedSlot = null,
                isLoading = false,
                message = if (slots.isEmpty()) "Свободного времени нет." else ""
            )
        } else {
            _state.copy(isLoading = false, message = errorMessage(result))
        }
    }

    fun onSelectSlot(slot: Slot) {
        _state = _state.copy(selectedSlot = slot)
    }

    fun onBook() = viewModelScope.launch {
        val petId = _state.selectedPet?.id ?: return@launch
        val doctorId = _state.selectedDoctor?.id ?: return@launch
        val serviceId = _state.selectedService?.id ?: return@launch
        val start = _state.selectedSlot?.start ?: return@launch
        _state = _state.copy(isLoading = true, message = "")
        val result = useCase.book(petId, doctorId, serviceId, start)
        _state = if (result is NetworkResult.Success) {
            _state.copy(isLoading = false, message = "Запись создана.")
        } else {
            _state.copy(isLoading = false, message = errorMessage(result))
        }
    }

    private fun loadData() = viewModelScope.launch {
        _state = _state.copy(isLoading = true)
        val login = useCase.login()
        if (login !is NetworkResult.Success) {
            _state = _state.copy(isLoading = false, message = errorMessage(login))
            return@launch
        }

        val servicesResult = useCase.getServices()
        val petsResult = useCase.getPets()
        val services = (servicesResult as? NetworkResult.Success)?.data?.items.orEmpty()
        val pets = (petsResult as? NetworkResult.Success)?.data?.items.orEmpty()
        val error = if (servicesResult !is NetworkResult.Success) errorMessage(servicesResult)
        else if (petsResult !is NetworkResult.Success) errorMessage(petsResult) else ""

        _state = _state.copy(services = services, pets = pets, isLoading = false, message = error)
    }

    private fun errorMessage(result: NetworkResult<*>): String = when (result) {
        is NetworkResult.Success -> ""
        is NetworkResult.Error -> result.errorResponse.message
        is NetworkResult.ErrorSerialization -> result.message ?: "Ошибка ответа сервера"
        NetworkResult.NoInternet -> "Нет подключения к интернету"
        NetworkResult.Timeout -> "Время ожидания сервера истекло"
    }

    override fun onCleared() {
        useCase.close()
        super.onCleared()
    }
}
