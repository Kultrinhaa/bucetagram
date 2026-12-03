package com.kultri.bucetagram.model

data class ActiveSession(
    val id: Long,
    val title: String,
    val subtitle: String,
    val location: String,
    val lastActive: String,
    val isCurrent: Boolean,
)
