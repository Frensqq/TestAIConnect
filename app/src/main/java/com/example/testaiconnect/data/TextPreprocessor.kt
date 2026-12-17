package com.example.testaiconnect.data

import android.content.Context

class TextPreprocessor(context: Context) {

    private val vocabulary: Map<String, Int> =
        context.assets.open("vocab.txt")
            .bufferedReader()
            .useLines { lines ->
                lines.mapIndexed { index, word ->
                    word to index
                }.toMap()
            }

    fun process(text: String): Array<IntArray> {
        val tokens = text
            .lowercase()
            .replace('ё', 'е')
            .split(Regex("[^а-яa-z0-9]+"))
            .filter { it.isNotEmpty() }
            .map { it.take(5) }

        val indexes = tokens
            .map { vocabulary[it] ?: 1 }
            .take(32)

        val input = IntArray(32)

        indexes.forEachIndexed { index, value ->
            input[index] = value
        }

        return arrayOf(input)
    }
}
