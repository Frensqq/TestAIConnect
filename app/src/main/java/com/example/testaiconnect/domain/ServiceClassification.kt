package com.example.testaiconnect.Domain

interface ServiceClassification : AutoCloseable {
    fun classify(text: String): Pair<String, Float>?
}
