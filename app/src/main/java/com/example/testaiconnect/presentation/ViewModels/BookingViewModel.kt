package com.example.testaiconnect.presentation.viewmodels

import androidx.compose.runtime.mutableStateOf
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
    private val _state = mutableStateOf(BookingState())
    val state: BookingState get() = _state.value
    private var classifyJob: Job? = null
    private val classifyMutex = Mutex()
    private val serviceNames = mapOf(
        "exam" to "Осмотр",
        "vaccine" to "Вакцинация",
        "grooming" to "Груминг",
        "tests" to "Анализы",
        "dental" to "Стоматология"
    )

    fun updateState(newState: BookingState) {
        _state.value = newState
    }

    init {
        loadData()
    }

    fun onTextChanged(text: String) {
        updateState(state.copy(text = text, suggestedService = null, suggestedServiceName = null, probability = 0f, message = ""))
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
            if (state.text != text) return
            val service = result?.let { pair -> state.services.firstOrNull { it.code == pair.first } }
            val newState = if (result != null && service != null) {
                state.copy(suggestedService = service, suggestedServiceName = service.name, probability = result.second, message = "")
            } else if (result != null) {
                state.copy(
                    suggestedService = null,
                    suggestedServiceName = serviceNames[result.first] ?: result.first,
                    probability = result.second,
                    message = ""
                )
            } else {
                state.copy(suggestedService = null, suggestedServiceName = null, message = "Подсказка не найдена.")
            }
            updateState(newState)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            updateState(state.copy(suggestedService = null, suggestedServiceName = null, message = "Модель недоступна."))
        }
    }

    fun onSelectService(service: Service) {
        updateState(state.copy(
            selectedService = service,
            doctors = emptyList(),
            selectedDoctor = null,
            slots = emptyList(),
            selectedSlot = null,
            isLoading = true,
            message = ""
        ))
        loadDoctors(service.id)
    }

    fun onChangeAutoState(autoChange: Boolean) {
        updateState(state.copy(
            autoChange = autoChange
        ))
    }


    fun onSelectPet(pet: Pet) {
        updateState(state.copy(selectedPet = pet))
    }

    private fun loadDoctors(serviceId: String) = viewModelScope.launch {

        val result = useCase.getDoctors(serviceId)
        val newState = if (result is NetworkResult.Success) {
            state.copy(
                doctors = result.data.items,
                selectedDoctor = null,
                slots = emptyList(),
                selectedSlot = null,
                isLoading = false,
                message = if (result.data.items.isEmpty()) "Врачи не найдены." else ""
            )
        } else {
            state.copy(isLoading = false, message = errorMessage(result))
        }
        updateState(newState)
    }

    fun onSelectDoctor(doctor: Doctor) {
        updateState(state.copy(selectedDoctor = doctor, slots = emptyList(), selectedSlot = null))
    }

    fun onDateChanged(date: String) {
        updateState(state.copy(date = date, slots = emptyList(), selectedSlot = null))
    }

    fun onLoadSlots() = viewModelScope.launch {
        updateState(state.copy(isLoading = true, message = ""))
        val result = useCase.getSlots(state.selectedDoctor?.id ?:"", state.date)
        val newState = if (result is NetworkResult.Success) {
            val slots = result.data.slots.filter { it.free }
            state.copy(
                slots = slots,
                selectedSlot = null,
                isLoading = false,
                message = if (slots.isEmpty()) "Свободного времени нет." else ""
            )
        } else {
            state.copy(isLoading = false, message = errorMessage(result))
        }
        updateState(newState)
    }

    fun onSelectSlot(slot: Slot) {
        updateState(state.copy(selectedSlot = slot))
    }

    fun onBook() = viewModelScope.launch {
        val petId = state.selectedPet?.id ?: return@launch
        val doctorId = state.selectedDoctor?.id ?: return@launch
        val serviceId = state.selectedService?.id ?: return@launch
        val start = state.selectedSlot?.start ?: return@launch
        updateState(state.copy(isLoading = true, message = ""))
        val result = useCase.book(petId, doctorId, serviceId, start)
        val newState = if (result is NetworkResult.Success) {
            state.copy(isLoading = false, message = "Запись создана.")
        } else {
            state.copy(isLoading = false, message = errorMessage(result))
        }
        updateState(newState)
    }

    private fun loadData() = viewModelScope.launch {
        updateState(state.copy(isLoading = true))
        val login = useCase.login()
        if (login !is NetworkResult.Success) {
            updateState(state.copy(isLoading = false, message = errorMessage(login)))
            return@launch
        }

        val servicesResult = useCase.getServices()
        val petsResult = useCase.getPets()
        val services = (servicesResult as? NetworkResult.Success)?.data?.items.orEmpty()
        val pets = (petsResult as? NetworkResult.Success)?.data?.items.orEmpty()
        val error = if (servicesResult !is NetworkResult.Success) errorMessage(servicesResult)
        else if (petsResult !is NetworkResult.Success) errorMessage(petsResult) else ""

        updateState(state.copy(services = services, pets = pets, isLoading = false, message = error))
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
