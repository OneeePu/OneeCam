package com.onecam.sapphiren

enum class Lens(val label: String) {
    Back("1x"),
    UltraWide("0.5x"),
    Front("Front"),
}

enum class CaptureMode(val label: String) {
    Photo("PHOTO"),
    Video("VIDEO"),
    Portrait("PORTRAIT"),
    Night("NIGHT"),
    Macro("MACRO"),
    SlowMo("SLO-MO"),
    Raw("RAW"),
}
