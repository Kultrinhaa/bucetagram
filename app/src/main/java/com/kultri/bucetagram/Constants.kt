package com.kultri.bucetagram

object Constants {
    val telegramApiId: Int = BuildConfig.TELEGRAM_API_ID
    val telegramApiHash: String = BuildConfig.TELEGRAM_API_HASH

    val hasTelegramCredentials: Boolean
        get() = telegramApiId != 0 && telegramApiHash.isNotBlank()
}
