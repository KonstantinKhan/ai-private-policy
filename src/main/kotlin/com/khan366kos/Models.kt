package com.khan366kos

import kotlinx.serialization.Serializable

@Serializable
data class Message(val role: String, val content: String)

@Serializable
data class ChatRequest(val model: String, val messages: List<Message>, val stream: Boolean = true)

@Serializable
data class ChatResponse(val message: Message)

@Serializable
data class StreamChunk(val message: Message? = null, val done: Boolean = false)