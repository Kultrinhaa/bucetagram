package com.kultri.bucetagram.model

sealed interface AuthState {
    data object Starting : AuthState
    data object WaitPhone : AuthState
    data class WaitOtherDeviceConfirmation(val link: String) : AuthState
    data class WaitCode(
        val phoneNumber: String,
        val codeLength: Int,
        val resendTimeout: Int,
        val isCall: Boolean,
    ) : AuthState
    data class WaitPassword(val hint: String?) : AuthState
    data object Ready : AuthState
    data class Unsupported(val name: String) : AuthState
    data object Closed : AuthState
}
