package com.example.testaiconnect.data

import android.content.Context
import com.example.testaiconnect.Domain.ServiceClassification
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ServiceClassifier(context: Context) : ServiceClassification {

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

    override fun classify(text: String): Pair<String, Float>? {
        if (text.isBlank()) return null

        val input = preprocessor.process(text)
        val outputSize = interpreter.getOutputTensor(0).shape().last()
        val output = Array(1) { FloatArray(outputSize) }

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
