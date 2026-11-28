package com.expense.app.ui

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class UiMessage(
    val text: String,
    val isError: Boolean = false,
)

class MessageBus {
    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    fun show(text: String) {
        _messages.tryEmit(UiMessage(text))
    }

    fun error(text: String) {
        _messages.tryEmit(UiMessage(text, isError = true))
    }
}
