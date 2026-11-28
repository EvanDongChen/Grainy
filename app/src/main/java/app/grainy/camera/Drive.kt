package app.grainy.camera

/** How the shutter fires, like the drive dial on a film body. */
enum class Drive(val label: String, val hint: String) {
    Single("SINGLE", "ONE FRAME PER PRESS"),
    Burst("BURST", "HOLD THE SHUTTER TO KEEP FIRING"),
    Timer("TIMER", "TAP TIMER AGAIN FOR 3 OR 10 SECONDS"),
    Double("DOUBLE", "TWO FRAMES ON ONE PICTURE"),
}
