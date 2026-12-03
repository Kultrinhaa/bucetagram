package com.kultri.bucetagram.model

enum class UserNameFormat {
    FirstName,
    Username,
    FullName,
}

sealed interface HeaderTitleMode {
    data object Brand : HeaderTitleMode

    data class UserName(val format: UserNameFormat) : HeaderTitleMode

    data object SectionOnly : HeaderTitleMode
}
