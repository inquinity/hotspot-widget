package com.altmansoftwaredesign.hotspotwidget.model

/** How an attempt to turn the hotspot on or off ended. */
enum class ToggleResult {
    DONE,

    /** Android won't let this app change the hotspot, so trying again won't help. */
    REFUSED,

    FAILED
}
