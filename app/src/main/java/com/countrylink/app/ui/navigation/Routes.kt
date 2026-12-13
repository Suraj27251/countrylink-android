package com.countrylink.app.ui.navigation

import android.net.Uri

object Routes {
    const val LOGIN = "login"
    const val CONVERSATIONS = "conversations"
    const val CHAT = "chat/{conversationId}?name={name}&phone={phone}"

    fun chat(conversationId: Long, name: String?, phone: String?): String =
        "chat/$conversationId?name=${Uri.encode(name.orEmpty())}&phone=${Uri.encode(phone.orEmpty())}"
}
