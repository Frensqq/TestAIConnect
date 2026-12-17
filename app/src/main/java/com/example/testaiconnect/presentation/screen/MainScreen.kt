package com.example.testaiconnect.presentation.screen

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testaiconnect.presentation.UI.Dimensions
import com.example.testaiconnect.presentation.viewmodels.BookingViewModel
import java.util.Locale

@Composable
fun MainScreen(viewModel: BookingViewModel) {
    val state = viewModel.state

    LaunchedEffect(state.date, state.selectedDoctor) {
        if (state.selectedDoctor != null && state.date.length == 10) {
            viewModel.onLoadSlots()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimensions.Padding.default),
        verticalArrangement = Arrangement.spacedBy(Dimensions.Padding.min)
    ) {
        Text("Запись к ветеринару", fontSize = 24.sp)
        Text("Выберите питомца")
        Chips {
            state.pets.forEach { pet ->
                FilterChip(state.selectedPet == pet, { viewModel.onSelectPet(pet) }, label = { Text(pet.name) })
            }
        }

        OutlinedTextField(
            value = state.text,
            onValueChange = viewModel::onTextChanged,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Что хотите сделать?") },
        )
        Button(
            onClick = {
                viewModel.onClassify()
            },
            enabled = state.text.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Подобрать услугу") }

        state.suggestedService?.let { service ->
            Text("Результат подбора: ${service.name} · ${String.format(Locale.forLanguageTag("ru"), "%.1f", state.probability * 100)} %")
            Button(onClick = {viewModel.onSelectSuggestedService()}) { Text("Подтвердить выбор") }
        }

        Text("Или выберите услугу вручную")
        Chips {
            state.services.forEach { service ->
                FilterChip(
                    state.selectedService == service,
                    { viewModel.onSelectService(service) },
                    label = { Text(service.name) }
                )
            }
        }

        if (state.selectedService!=null){
            Text("Услуга: ${state.selectedService.name}")
        }

        Button(
            onClick = { viewModel.onNext() },
            enabled = !state.isLoading && state.selectedPet != null && state.selectedService != null && state.selectedDoctor == null,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Далее") }

        if (state.doctors.isNotEmpty()) {
            Text("Выберите врача")
            Chips {
                state.doctors.forEach { doctor ->
                    FilterChip(
                        state.selectedDoctor == doctor,
                        {
                            viewModel.onSelectDoctor(doctor)
                        },
                        label = { Text("${doctor.name} · ${doctor.specialty}") }
                    )
                }
            }
        }

        if(state.selectedDoctor != null) {
            OutlinedTextField(
                value = state.date,
                onValueChange = { newDate ->
                    viewModel.onDateChanged(newDate)
                },
                label = { Text("Дата") },
                placeholder = { Text("ГГГГ-ММ-ДД") },
                modifier = Modifier.fillMaxWidth()
            )
            Chips {
                state.slots.forEach { slot ->
                    FilterChip(
                        state.selectedSlot == slot,
                        { viewModel.onSelectSlot(slot) },
                        label = { Text(slot.time) }
                    )
                }
            }
            Button(
                onClick = { viewModel.onBook() },
                enabled = !state.isLoading && state.selectedSlot != null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Записаться") }
        }


        if (state.isLoading) Text("Загрузка…")
        if (state.message.isNotBlank()) Text(state.message)
    }
}

@Composable
private fun Chips(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}
