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
    fun nonCorrectTextReturnNull() {
        assertNull(classifier.classify("Хочу записаться завтра"))
    }


    @Test
    fun vaccinationTextReturnVaccine() {
        val probability = checkClassification("Щенку нужна первая прививка", "vaccine")
        assertEquals(0.998f, probability, 0.001f)
    }

    @Test
    fun groomingTextReturnGrooming() {
        val probability = checkClassification("Хочу подстричь когти собаке", "grooming")
        assertEquals(0.987f, probability, 0.001f)
    }

    @Test
    fun bloodTestTextReturnTests() {
        val probability = checkClassification("Кошке нужно сдать анализ крови", "tests")
        assertEquals(1f, probability, 0.001f)
    }

    @Test
    fun toothPainTextReturnDental() {
        val probability = checkClassification("У кота зубной камень", "dental")
        assertEquals(0.994f, probability, 0.001f)
    }

    @Test
    fun examinationTextReturnExam() {
        val probability = checkClassification("Запишите кота на плановый осмотр", "exam")
        assertEquals(0.999f, probability, 0.001f)
    }

    private fun checkClassification(text: String, category: String): Float {
        val result = classifier.classify(text)
        assertEquals(category, result?.first)
        return result?.second ?: 0f
    }
}
