package com.example.testaiconnect.presentation.screen

import android.app.DatePickerDialog
import android.content.Context
import android.content.res.Resources
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.testaiconnect.presentation.UI.Dimensions
import com.example.testaiconnect.presentation.viewmodels.BookingViewModel

@Composable
fun MainScreen(viewModel: BookingViewModel) {
    val state = viewModel.state
    val context = LocalContext.current
    val calendar = remember { Calendar.getInstance() }



    LaunchedEffect(state.date, state.selectedDoctor) {
        if (state.selectedDoctor != null && state.date.isNotBlank()) {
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

        if (state.doctors.isNotEmpty()) {
            Text("Выберите врача")
            Chips {
                state.doctors.forEach { doctor ->
                    ChipsBox(state.selectedDoctor == doctor, { viewModel.onSelectDoctor(doctor) }, "${doctor.name} · ${doctor.specialty}")
                }
            }
        }

        if(state.selectedDoctor != null) {
            Text("Дата")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimensions.Padding.min),
                modifier = Modifier.background(MaterialTheme.colorScheme.primary)
                    .padding(Dimensions.Padding.min)
                    .clickable {

                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            val selected = Calendar.getInstance().apply {
                                set(year, month, day)
                            }
                            val formatted = SimpleDateFormat(
                                "yyyy-MM-dd",
                                Locale.US
                            ).format(selected.time).uppercase(Locale.US)

                            viewModel.onDateChanged(formatted)
                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }
            ) {
                Text(if (state.date.isBlank()) "Выберите дату" else state.date, color = Color.White)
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
