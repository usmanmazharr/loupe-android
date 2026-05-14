package com.loupe.sdk.core

data class LoupeConfiguration(
    var maxLogCount: Int = 500,
    var isEnabled: Boolean = true,
    var allowedHosts: Set<String> = emptySet(),
    var ignoredHosts: Set<String> = emptySet(),
    var ignoredPathComponents: List<String> = emptyList(),
    var maxBodySize: Int = 1_024 * 1_024,
    var sensitiveHeaders: MutableSet<String> = mutableSetOf(
        "Authorization", "Cookie", "Set-Cookie", "X-Api-Key",
        "X-Auth-Token", "X-Access-Token", "Proxy-Authorization"
    ),
    var sensitiveBodyKeys: MutableSet<String> = mutableSetOf(
        "password", "token", "secret", "api_key", "apiKey",
        "access_token", "accessToken", "refresh_token", "refreshToken",
        "credit_card", "creditCard", "cvv", "ssn"
    ),
    var maskingString: String = "••••••••",
    var shakeGestureEnabled: Boolean = true,
    var floatingButtonEnabled: Boolean = false,
    var autoScreenTracking: Boolean = true
) {
    companion object {
        val debug: LoupeConfiguration
            get() = LoupeConfiguration(
                isEnabled = true,
                shakeGestureEnabled = true
            )

        val disabled: LoupeConfiguration
            get() = LoupeConfiguration(
                isEnabled = false,
                shakeGestureEnabled = false,
                floatingButtonEnabled = false
            )
    }
}
