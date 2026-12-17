package com.example.testaiconnect.data

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ServiceClassifier(context: Context) : AutoCloseable {

    private val interpreter: Interpreter
    private val labels: List<String>
    private val preprocessor = TextPreprocessor(context)

    init {
        val modelBytes = context.assets
            .open("model.tflite")
            .use { it.readBytes() }

        val modelBuffer = ByteBuffer.allocateDirect(modelBytes.size)
            .order(ByteOrder.nativeOrder())
            .apply {
                put(modelBytes)
                rewind()
            }

        interpreter = Interpreter(modelBuffer)

        labels = context.assets
            .open("labels.txt")
            .bufferedReader()
            .readLines()
    }

    fun classify(text: String): Pair<String, Float>? {
        if (text.isBlank()) return null

        val input = preprocessor.process(text)
        val output = Array(1) { FloatArray(5) }

        interpreter.run(input, output)

        val probabilities = output[0]
        val maxIndex = probabilities.indices.maxByOrNull {
            probabilities[it]
        } ?: return null

        val probability = probabilities[maxIndex]

        if (probability < 0.60f) return null

        return labels[maxIndex] to probability
    }

    override fun close() {
        interpreter.close()
    }
}
