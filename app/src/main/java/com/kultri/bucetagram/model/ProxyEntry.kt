package com.kultri.bucetagram.model

enum class ProxyKind {
    Socks5,
    Http,
    Mtproto,
}

data class ProxyEntry(
    val id: Int,
    val server: String,
    val port: Int,
    val kind: ProxyKind,
    val isEnabled: Boolean,
)

data class ProxyDraft(
    val kind: ProxyKind = ProxyKind.Socks5,
    val server: String = "",
    val port: String = "",
    val username: String = "",
    val password: String = "",
    val secret: String = "",
)
