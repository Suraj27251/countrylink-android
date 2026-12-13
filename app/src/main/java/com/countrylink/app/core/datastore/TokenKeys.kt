package com.countrylink.app.core.datastore

import androidx.datastore.preferences.core.stringPreferencesKey

internal val ACCESS_TOKEN = stringPreferencesKey("access_token")
internal val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
internal val DEVICE_ID = stringPreferencesKey("device_id")
internal val USER_JSON = stringPreferencesKey("user_json")
internal val PUSH_TOKEN = stringPreferencesKey("push_token")
internal val REMEMBER_DEVICE = androidx.datastore.preferences.core.booleanPreferencesKey("remember_device")
