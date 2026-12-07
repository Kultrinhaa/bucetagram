package com.kultri.bucetagram.model

data class ContactsState(
    val contacts: List<GlobalContactResult> = emptyList(),
    val isLoading: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
)
