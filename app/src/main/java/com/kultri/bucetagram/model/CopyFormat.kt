package com.kultri.bucetagram.model

enum class CopyFormat {
    Plain,
    Timeline,
    Brackets,
    Custom,
}

object CopyStyles {
    const val TIMELINE = "{sender}, [{date}, {time}]\n{reply}\n{body}"
    const val BRACKETS = "{sender} [ {date_dots}, {time} ]\n{reply_full}\n{body}"
    const val CUSTOM_DEFAULT = "{sender}:\n{body}"
}
