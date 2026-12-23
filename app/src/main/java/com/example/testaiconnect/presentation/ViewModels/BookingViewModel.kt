package com.example.testaiconnect.presentation.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.example.netlib.domain.models.Doctor
import com.example.netlib.domain.models.NetworkResult
import com.example.netlib.domain.models.Pet
import com.example.netlib.domain.models.Service
import com.example.netlib.domain.models.Slot
import com.example.testaiconnect.Domain.BookingUseCase
import com.example.testaiconnect.presentation.state.BookingState
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class BookingViewModel(private val useCase: BookingUseCase) : ViewModel() {
    private var _state by mutableStateOf(BookingState())
    val state: BookingState get() = _state
    private var classifyJob: Job? = null
    private val classifyMutex = Mutex()
    private val serviceNames = mapOf(
        "exam" to "Осмотр",
        "vaccine" to "Вакцинация",
        "grooming" to "Груминг",
        "tests" to "Анализы",
        "dental" to "Стоматология"
    )

    private fun updateState(update: BookingState.() -> BookingState) {
        _state = _state.update()
    }

    init {
        loadData()
    }

    fun onTextChanged(text: String) {
        updateState { copy(text = text, suggestedService = null, suggestedServiceName = null, probability = 0f, message = "") }
        classifyJob?.cancel()
        if (text.isNotBlank()) {
            classifyJob = viewModelScope.launch {
                delay(400)
                classify(text)
            }
        }
    }

    private suspend fun classify(text: String) {
        if (text.isBlank()) return
        try {
            val result = withContext(Dispatchers.Default) {
                classifyMutex.withLock { useCase.classify(text) }
            }
            if (_state.text != text) return
            val service = result?.let { pair -> _state.services.firstOrNull { it.code == pair.first } }
            updateState { if (result != null && service != null) {
                copy(suggestedService = service, suggestedServiceName = service.name, probability = result.second, message = "")
            } else if (result != null) {
                copy(
                    suggestedService = null,
                    suggestedServiceName = serviceNames[result.first] ?: result.first,
                    probability = result.second,
                    message = ""
                )
            } else {
                copy(suggestedService = null, suggestedServiceName = null, message = "Подсказка не найдена.")
            } }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            updateState { copy(suggestedService = null, suggestedServiceName = null, message = "Модель недоступна.") }
        }
    }

    fun onSelectService(service: Service) {
        updateState { copy(
            selectedService = service,
            doctors = emptyList(),
            selectedDoctor = null,
            slots = emptyList(),
            selectedSlot = null
        ) }
    }

    fun onChangeAutoState(state: Boolean){
        updateState { copy(
            autoChange = state
        )
        }
    }


    fun onSelectPet(pet: Pet) {
        updateState { copy(selectedPet = pet) }
    }

    fun onNext() = viewModelScope.launch {
        val serviceId = _state.selectedService?.id ?: return@launch
        if (_state.selectedPet == null) return@launch
        updateState { copy(isLoading = true, message = "") }
        val result = useCase.getDoctors(serviceId)
        updateState { if (result is NetworkResult.Success) {
            copy(
                doctors = result.data.items,
                selectedDoctor = null,
                slots = emptyList(),
                selectedSlot = null,
                isLoading = false,
                message = if (result.data.items.isEmpty()) "Врачи не найдены." else ""
            )
        } else {
            copy(isLoading = false, message = errorMessage(result))
        } }
    }

    fun onSelectDoctor(doctor: Doctor) {
        updateState { copy(selectedDoctor = doctor, slots = emptyList(), selectedSlot = null) }
    }

    fun onDateChanged(date: String) {
        updateState { copy(date = date, slots = emptyList(), selectedSlot = null) }
    }

    fun onLoadSlots() = viewModelScope.launch {
        val doctorId = _state.selectedDoctor?.id ?: return@launch
        updateState { copy(isLoading = true, message = "") }
        val result = useCase.getSlots(doctorId, _state.date)
        updateState { if (result is NetworkResult.Success) {
            val slots = result.data.slots.filter { it.free }
            copy(
                slots = slots,
                selectedSlot = null,
                isLoading = false,
                message = if (slots.isEmpty()) "Свободного времени нет." else ""
            )
        } else {
            copy(isLoading = false, message = errorMessage(result))
        } }
    }

    fun onSelectSlot(slot: Slot) {
        updateState { copy(selectedSlot = slot) }
    }

    fun onBook() = viewModelScope.launch {
        val petId = _state.selectedPet?.id ?: return@launch
        val doctorId = _state.selectedDoctor?.id ?: return@launch
        val serviceId = _state.selectedService?.id ?: return@launch
        val start = _state.selectedSlot?.start ?: return@launch
        updateState { copy(isLoading = true, message = "") }
        val result = useCase.book(petId, doctorId, serviceId, start)
        updateState { if (result is NetworkResult.Success) {
            copy(isLoading = false, message = "Запись создана.")
        } else {
            copy(isLoading = false, message = errorMessage(result))
        } }
    }

    private fun loadData() = viewModelScope.launch {
        updateState { copy(isLoading = true) }
        val login = useCase.login()
        if (login !is NetworkResult.Success) {
            updateState { copy(isLoading = false, message = errorMessage(login)) }
            return@launch
        }

        val servicesResult = useCase.getServices()
        val petsResult = useCase.getPets()
        val services = (servicesResult as? NetworkResult.Success)?.data?.items.orEmpty()
        val pets = (petsResult as? NetworkResult.Success)?.data?.items.orEmpty()
        val error = if (servicesResult !is NetworkResult.Success) errorMessage(servicesResult)
        else if (petsResult !is NetworkResult.Success) errorMessage(petsResult) else ""

        updateState { copy(services = services, pets = pets, isLoading = false, message = error) }
    }

    private fun errorMessage(result: NetworkResult<*>): String = when (result) {
        is NetworkResult.Success -> ""
        is NetworkResult.Error -> result.errorResponse.message
        is NetworkResult.ErrorSerialization -> result.message ?: "Ошибка ответа"
        NetworkResult.NoInternet -> "Нет подключения к интернету"
        NetworkResult.Timeout -> "Время ожидания сервера истекло"
    }

    override fun onCleared() {
        useCase.close()
        super.onCleared()
    }
}
