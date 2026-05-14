# Loupe for Android

A lightweight, in-app debugging SDK for Android — network inspector, request composer, console logs, analytics events, and insights dashboard. Built with Kotlin and Jetpack Compose.

Feature parity with [Loupe for iOS](https://github.com/nickthedick11/loupe).

## Features

- **Network Inspector** — Captures all OkHttp traffic with request/response headers, bodies, timing, and status codes
- **Request Composer** — Postman-like interface to fire custom requests with URL, method, headers, and body
- **cURL Import** — Paste a curl command to auto-fill the compose form
- **Console Logs** — In-app log viewer with level filtering and search
- **Analytics Events** — Track and view analytics events from any provider, grouped by screen
- **Insights Dashboard** — Quick-glance stats: success rate, p95 latency, bandwidth, top hosts, slowest requests
- **Search & Filtering** — Filter by URL, method, status code, domain; sort by newest/slowest/largest
- **Request Pinning** — Star important requests for quick access
- **JSON Tree Viewer** — Syntax-highlighted, collapsible JSON bodies
- **Dark/Light Theme** — Porcelain/ink/sapphire palette with system-aware theming

## Setup

### 1. Add the dependency

Add JitPack to your project-level `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

Then add Loupe to your app-level `build.gradle.kts`:

```kotlin
dependencies {
    debugImplementation("com.github.usmanmazharr:loupe-android:1.0.2")
}
```

[![](https://jitpack.io/v/usmanmazharr/loupe-android.svg)](https://jitpack.io/#usmanmazharr/loupe-android)

### 2. Initialize in your Application class

```kotlin
class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Loupe.start(this, LoupeConfiguration.debug)
    }
}
```

### 3. Add the OkHttp interceptor

```kotlin
val client = OkHttpClient.Builder()
    .addInterceptor(LoupeInterceptor())
    .build()
```

### 4. Open the Loupe UI

**Option A — Activity (from anywhere):**
```kotlin
Loupe.show(context)
```

**Option B — Composable (inline):**
```kotlin
var showLoupe by remember { mutableStateOf(false) }

if (showLoupe) {
    LoupeView(onDismiss = { showLoupe = false })
}
```

### 5. (Optional) Log messages and analytics events

```kotlin
// Console logs
Loupe.log("User tapped checkout", level = LogMessage.Level.INFO)

// Analytics events
Loupe.trackEvent("PurchaseCompleted", provider = "Firebase",
    properties = mapOf("amount" to "49.99", "currency" to "USD"))

// Screen tracking
Loupe.setCurrentScreen("Checkout")
```

## Configuration

```kotlin
val config = LoupeConfiguration(
    maxLogCount = 500,
    isEnabled = true,
    allowedHosts = setOf("api.myapp.com"),
    ignoredHosts = setOf("analytics.google.com"),
    sensitiveHeaders = mutableSetOf("Authorization", "Cookie"),
    sensitiveBodyKeys = mutableSetOf("password", "token"),
    shakeGestureEnabled = true,
    autoScreenTracking = true
)
Loupe.start(app, config)
```

## Architecture

```
loupe/src/main/kotlin/com/loupe/sdk/
├── core/           LoupeConfiguration
├── models/         NetworkEntry, AnalyticsEvent, LogMessage, RequestFilter
├── managers/       LogManager, SecurityManager, LogMessageStore, AnalyticsEventStore, ScreenTracker
├── interceptor/    LoupeInterceptor (OkHttp)
├── formatters/     CURLParser, CURLGenerator, JSONFormatter
├── ui/
│   ├── theme/      LoupeTheme, LoupeColors (porcelain/ink/sapphire)
│   ├── screens/    LoupeScreen, RequestDetail, Compose, Console, Insights, Analytics, Filter
│   └── components/ MethodBadge, StatusBadge, SectionTitle
└── Loupe.kt        SDK entry point
```

## Requirements

- Android API 24+ (Android 7.0)
- Kotlin 1.9+
- Jetpack Compose
- OkHttp 4.x (for network interception)

## License

MIT
