package com.khan366kos

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.stream.Stream

class OllamaClient(
    private val baseUrl: String = "http://localhost:11434",
    private val model: String = "qwen3.6:35b"
) {
    private val http = HttpClient.newHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    fun chat(messages: List<Message>): String {
        val requestBody = json.encodeToString(ChatRequest(model = model, messages = messages, stream = true))
        val request = HttpRequest.newBuilder()
            .uri(URI.create("$baseUrl/api/chat"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
            .build()

        val response = http.send(request, HttpResponse.BodyHandlers.ofLines())
        return streamAndDisplay(response.body())
    }

    private fun streamAndDisplay(lines: Stream<String>): String {
        val accumulated = StringBuilder()
        var state = State.BEFORE_THINK
        var printedUpTo = 0

        lines.forEach { line ->
            if (line.isBlank()) return@forEach
            val token = runCatching { json.decodeFromString<StreamChunk>(line) }
                .getOrNull()?.message?.content ?: return@forEach
            accumulated.append(token)
            val text = accumulated.toString()

            when (state) {
                State.BEFORE_THINK -> {
                    val thinkIdx = text.indexOf("<think>")
                    if (thinkIdx >= 0) {
                        if (thinkIdx > printedUpTo) {
                            print(text.substring(printedUpTo, thinkIdx))
                            System.out.flush()
                        }
                        print("(размышляю...)")
                        System.out.flush()
                        state = State.IN_THINK
                    } else {
                        print(text.substring(printedUpTo))
                        System.out.flush()
                        printedUpTo = text.length
                    }
                }
                State.IN_THINK -> {
                    val endIdx = text.indexOf("</think>")
                    if (endIdx >= 0) {
                        state = State.IN_RESPONSE
                        printedUpTo = endIdx + "</think>".length
                        while (printedUpTo < text.length && text[printedUpTo] == '\n') printedUpTo++
                        if (printedUpTo < text.length) {
                            println()
                            print(text.substring(printedUpTo))
                            System.out.flush()
                            printedUpTo = text.length
                        }
                    }
                }
                State.IN_RESPONSE -> {
                    print(token)
                    System.out.flush()
                    printedUpTo = text.length
                }
            }
        }

        println()
        return accumulated.replace(Regex("<think>[\\s\\S]*?</think>"), "").trim()
    }

    private enum class State { BEFORE_THINK, IN_THINK, IN_RESPONSE }
}