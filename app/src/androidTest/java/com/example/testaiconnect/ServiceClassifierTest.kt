package com.example.testaiconnect

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.testaiconnect.data.ServiceClassifier
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ServiceClassifierTest {

    private lateinit var classifier: ServiceClassifier

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        classifier = ServiceClassifier(context)
    }

    @After
    fun tearDown() {
        classifier.close()
    }


    @Test
    fun nonCorrectTextReturnsNull() {
        assertNull(classifier.classify("Хочу записаться завтра"))
    }


    @Test
    fun vaccinationTextReturnsVaccine() {
        val result = classifier.classify("Щенку нужна первая прививка")

        assertNotNull("Щенку нужна первая прививка", result)
        assertEquals("vaccine", result?.first)
        assertEquals(0.998f, result?.second ?: 0f, 0.001f)
    }

    @Test
    fun groomingTextReturnsGrooming() {
        val result = classifier.classify("Хочу подстричь когти собаке")

        assertNotNull("Хочу подстричь когти собаке", result)
        assertEquals("grooming", result?.first)
        assertEquals(0.987f, result?.second ?: 0f, 0.001f)
    }

    @Test
    fun bloodTestTextReturnsTests() {
        val result = classifier.classify("Кошке нужно сдать анализ крови")

        assertNotNull("Кошке нужно сдать анализ крови", result)
        assertEquals("tests", result?.first)
        assertEquals(1f, result?.second ?: 0f, 0.001f)
    }

    @Test
    fun toothPainTextReturnsDental() {
        val result = classifier.classify("У кота зубной камень")

        assertNotNull("У кота зубной камень", result)
        assertEquals("dental", result?.first)
        assertEquals(0.994f, result?.second ?: 0f, 0.001f)
    }

    @Test
    fun examinationTextReturnsExam() {
        val result = classifier.classify("Запишите кота на плановый осмотр")

        assertNotNull("Запишите кота на плановый осмотр", result)
        assertEquals("exam", result?.first)
        assertEquals(0.999f, result?.second ?: 0f, 0.001f)


    }
}
