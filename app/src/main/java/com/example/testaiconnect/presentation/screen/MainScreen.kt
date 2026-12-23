package com.example.testaiconnect.presentation.screen

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testaiconnect.presentation.UI.Dimensions
import com.example.testaiconnect.presentation.viewmodels.BookingViewModel

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun MainScreen(viewModel: BookingViewModel) {
    val state = viewModel.state
    var showDatePicker by remember { mutableStateOf(false) }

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
                ChipsBox(state.selectedPet == pet, { viewModel.onSelectPet(pet) }, pet.name)
            }
        }

        OutlinedTextField(
            value = state.text,
            onValueChange = {viewModel.onTextChanged(it)},
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Что хотите сделать?") },
        )

        if (state.suggestedServiceName != null){
            Text("Подобранная услуга - ${state.suggestedServiceName}",
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            if (state.suggestedService == null) {
                Text("Для записи нужен загруженный каталог услуг.")
            }
        }


        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(onClick = {
                state.suggestedService?.let(viewModel::onSelectService)
                viewModel.onChangeAutoState(true)
            }, enabled = state.suggestedService != null

            ) {
                Text("Подходит")
            }

            Button(onClick = {
                viewModel.onChangeAutoState(!state.autoChange)
            }) {
                Text("Выбрать в ручную")
            }
        }

        if (!state.autoChange) {
            Chips {
                state.services.forEach { service ->
                    ChipsBox(
                        state.selectedService == service,
                        { viewModel.onSelectService(service) },
                        service.name
                    )
                }
            }
        }

        if (state.selectedService!=null){
            Text("Выбранная услуга: ${state.selectedService.name}")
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
                    ChipsBox(state.selectedDoctor == doctor, { viewModel.onSelectDoctor(doctor) }, "${doctor.name} · ${doctor.specialty}")
                }
            }
        }

        if(state.selectedDoctor != null) {
            if (showDatePicker) {
                val datePickerState = rememberDatePickerState(
                    initialSelectedDateMillis = dateToMillis(state.date)
                )
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                viewModel.onDateChanged(millisToDate(millis))
                            }
                            showDatePicker = false
                        }) {
                            Text("Выбрать")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) {
                            Text("Отмена")
                        }
                    }
                ) {
                    DatePicker(state = datePickerState)
                }
            }

            Button(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.date.isBlank()) "Выбрать дату" else state.date)
            }
            Chips {

                state.slots.forEach { slot ->


                    ChipsBox(state.selectedSlot == slot, { viewModel.onSelectSlot(slot) }, slot.time)
                }
            }
            Button(
                onClick = { viewModel.onBook() },
                enabled = !state.isLoading && state.selectedSlot != null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Записаться") }
        }


        if (state.isLoading) Text("Загрузка")
        if (state.message.isNotBlank()) Text(state.message)
    }
}

private fun dateToMillis(date: String): Long? {
    return runCatching {
        LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }.getOrNull()
}

private fun millisToDate(millis: Long): String {
    return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
}

@Composable
private fun ChipsBox(selected: Boolean, onClick: () -> Unit, text: String) {
    val background = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary

    Box(
        modifier = Modifier
            .background(background, RoundedCornerShape(Dimensions.Rounded.min))
            .clickable(onClick = onClick)
            .padding(Dimensions.Padding.min)
    ) {
        Text(text, color = content)
    }
}

@Composable
private fun Chips(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.Rounded.min),
        content = content
    )
}
