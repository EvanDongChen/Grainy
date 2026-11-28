package app.grainy.film

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The film shelf, grouped by category in the order the tabs show them.
 * Every stock comes loaded in its own camera.
 */
val FilmStocks = listOf(
    // ── Colour negative ─────────────────────────────────────────────
    FilmStock(
        id = "golden", name = "Golden", iso = 200, notes = "WARM · SOFT · FINE GRAIN",
        category = FilmCategory.Colour, body = Color(0xFFE8A33D), band = Color(0xFF2B1D12),
        camera = CameraBody(
            model = "SUNNY 35", kind = "AUTOFOCUS COMPACT", material = Material.Plastic,
            color = Color(0xFF231B15), accent = Color(0xFFE8A33D), finder = Finder.PointShoot,
            shutter = Color(0xFFF2EADB), shutterRing = Color(0xFFF2EADB),
        ),
        look = FilmLook(
            exposure = 0.05f, contrast = 0.35f, saturation = 1.05f, fade = 0.22f,
            warmth = 0.45f, tint = 0.05f,
            shadowTint = Rgb(0.46f, 0.47f, 0.55f), highlightTint = Rgb(0.64f, 0.53f, 0.38f), split = 0.6f,
            grain = 0.18f, grainSize = 1.6f, vignette = 0.35f, halation = 0.15f, bloom = 0.15f,
            aberration = 0.2f,
        ),
    ),
    FilmStock(
        id = "pacific", name = "Pacific", iso = 160, notes = "PASTEL · COOL · AIRY",
        category = FilmCategory.Colour, body = Color(0xFF7FB3AE), band = Color(0xFF12302E),
        camera = CameraBody(
            model = "TIDE MINI", kind = "POCKET CAMERA", material = Material.Plastic,
            color = Color(0xFF16221F), accent = Color(0xFF8CC3BD), finder = Finder.Compact,
            corner = 44.dp, shutter = Color(0xFFDCEDEA), shutterRing = Color(0xFF8CC3BD),
        ),
        look = FilmLook(
            exposure = 0.12f, contrast = 0.2f, saturation = 0.85f, fade = 0.35f,
            warmth = -0.1f, tint = -0.05f,
            shadowTint = Rgb(0.38f, 0.55f, 0.58f), highlightTint = Rgb(0.6f, 0.5f, 0.45f), split = 0.7f,
            grain = 0.14f, grainSize = 1.4f, vignette = 0.25f, halation = 0.05f, bloom = 0.25f,
            aberration = 0.1f,
        ),
    ),
    FilmStock(
        id = "velour", name = "Velour", iso = 400, notes = "PORTRAIT · SKIN · GENTLE",
        category = FilmCategory.Colour, body = Color(0xFFE9C9B4), band = Color(0xFF5A2E2A),
        camera = CameraBody(
            model = "VELOUR AF", kind = "PORTRAIT COMPACT", material = Material.Plastic,
            color = Color(0xFF2A2220), accent = Color(0xFFEDC3AE), finder = Finder.PointShoot,
            corner = 32.dp, shutter = Color(0xFFEDC3AE), shutterRing = Color(0xFFF2E4DA),
        ),
        look = FilmLook(
            exposure = 0.1f, contrast = 0.22f, saturation = 0.92f, fade = 0.18f,
            warmth = 0.2f, tint = 0.08f,
            shadowTint = Rgb(0.47f, 0.48f, 0.53f), highlightTint = Rgb(0.6f, 0.52f, 0.46f), split = 0.45f,
            grain = 0.12f, grainSize = 1.3f, vignette = 0.22f, halation = 0.08f, bloom = 0.2f,
            aberration = 0.08f,
        ),
    ),
    FilmStock(
        id = "verdant", name = "Verdant", iso = 400, notes = "EVERYDAY · GREEN · PUNCHY",
        category = FilmCategory.Colour, body = Color(0xFF2F8F5B), band = Color(0xFFEDE7D9),
        camera = CameraBody(
            model = "TREK 35 ZOOM", kind = "ZOOM COMPACT", material = Material.Plastic,
            color = Color(0xFF1B1E1C), accent = Color(0xFF5FC48A), finder = Finder.PointShoot,
            corner = 20.dp, shutter = Color(0xFFD9DDD6), shutterRing = Color(0xFF5FC48A),
        ),
        look = FilmLook(
            exposure = 0f, contrast = 0.45f, saturation = 1.15f, fade = 0.1f,
            warmth = 0.05f, tint = -0.2f,
            shadowTint = Rgb(0.42f, 0.54f, 0.5f), highlightTint = Rgb(0.55f, 0.53f, 0.45f), split = 0.5f,
            grain = 0.2f, grainSize = 1.6f, vignette = 0.3f, halation = 0.1f, bloom = 0.1f,
            aberration = 0.15f,
        ),
    ),
    FilmStock(
        id = "saffron", name = "Saffron", iso = 100, notes = "SEVENTIES · RICH REDS",
        category = FilmCategory.Colour, body = Color(0xFFD9822B), band = Color(0xFF3B1F0F),
        camera = CameraBody(
            model = "SAFFRON 70", kind = "SINGLE LENS REFLEX", material = Material.Leather,
            color = Color(0xFF2B1C13), accent = Color(0xFFE39A4C), finder = Finder.Slr,
            corner = 12.dp, bezel = 3.dp, shutter = Color(0xFFCBC2B5), shutterRing = Color(0xFFE39A4C),
        ),
        look = FilmLook(
            exposure = -0.05f, contrast = 0.5f, saturation = 1.2f, fade = 0.15f,
            warmth = 0.6f, tint = 0.12f,
            shadowTint = Rgb(0.5f, 0.44f, 0.42f), highlightTint = Rgb(0.66f, 0.52f, 0.34f), split = 0.6f,
            grain = 0.16f, grainSize = 1.5f, vignette = 0.45f, halation = 0.2f, bloom = 0.1f,
            aberration = 0.12f,
        ),
    ),
    FilmStock(
        id = "harbour", name = "Harbour", iso = 800, notes = "NIGHT · NEON · HEAVY GRAIN",
        category = FilmCategory.Colour, body = Color(0xFF263E73), band = Color(0xFFF26D5B),
        camera = CameraBody(
            model = "NIGHTOWL", kind = "FAST LENS RANGEFINDER", material = Material.Metal,
            color = Color(0xFF17181C), accent = Color(0xFFF26D5B), finder = Finder.Rangefinder,
            corner = 10.dp, bezel = 2.dp, shutter = Color(0xFFF26D5B), shutterRing = Color(0xFFB8BCC8),
        ),
        look = FilmLook(
            exposure = 0.1f, contrast = 0.4f, saturation = 1.05f, fade = 0.12f,
            warmth = -0.15f, tint = 0.1f,
            shadowTint = Rgb(0.36f, 0.48f, 0.62f), highlightTint = Rgb(0.64f, 0.5f, 0.42f), split = 0.75f,
            grain = 0.36f, grainSize = 2.1f, vignette = 0.4f, halation = 0.55f, bloom = 0.35f,
            aberration = 0.25f,
        ),
    ),
    FilmStock(
        id = "attic", name = "Attic", iso = 200, notes = "EXPIRED · MAGENTA · FADED",
        category = FilmCategory.Colour, body = Color(0xFFB98AA6), band = Color(0xFF2D1B26),
        camera = CameraBody(
            model = "ATTIC FIND", kind = "OLD COMPACT · 1987", material = Material.Plastic,
            color = Color(0xFF241D22), accent = Color(0xFFD7A6C4), finder = Finder.Compact,
            corner = 36.dp, shutter = Color(0xFFE8DCE2), shutterRing = Color(0xFFD7A6C4),
        ),
        look = FilmLook(
            exposure = 0.2f, contrast = 0.18f, saturation = 0.72f, fade = 0.5f,
            warmth = 0.1f, tint = 0.4f,
            shadowTint = Rgb(0.52f, 0.42f, 0.55f), highlightTint = Rgb(0.62f, 0.54f, 0.44f), split = 0.7f,
            grain = 0.34f, grainSize = 2f, vignette = 0.5f, halation = 0.12f, bloom = 0.3f,
            leak = 0.25f, aberration = 0.2f,
        ),
    ),

    // ── Black & white ───────────────────────────────────────────────
    FilmStock(
        id = "noir", name = "Noir", iso = 400, notes = "BLACK & WHITE · PUNCHY",
        category = FilmCategory.Mono, body = Color(0xFFE9E4DA), band = Color(0xFF111111),
        camera = CameraBody(
            model = "RANGE M", kind = "RANGEFINDER", material = Material.Leather,
            color = Color(0xFF151515), accent = Color(0xFFE9E4DA), finder = Finder.Rangefinder,
            corner = 8.dp, bezel = 3.dp, shutter = Color(0xFFD4D4D2), shutterRing = Color(0xFFE9E4DA),
        ),
        look = FilmLook(
            mono = 1f, contrast = 0.75f, fade = 0.08f,
            shadowTint = Rgb(0.48f, 0.5f, 0.53f), highlightTint = Rgb(0.53f, 0.51f, 0.48f), split = 0.3f,
            grain = 0.38f, grainSize = 1.9f, vignette = 0.5f, bloom = 0.1f,
        ),
    ),
    FilmStock(
        id = "silver", name = "Silver", iso = 100, notes = "FINE GRAIN · SMOOTH TONES",
        category = FilmCategory.Mono, body = Color(0xFFC9CCD1), band = Color(0xFF23262B),
        camera = CameraBody(
            model = "SILVER M2", kind = "CHROME RANGEFINDER", material = Material.Metal,
            color = Color(0xFF2A2C30), accent = Color(0xFFD5D8DD), finder = Finder.Rangefinder,
            corner = 8.dp, bezel = 3.dp, shutter = Color(0xFFE0E2E6), shutterRing = Color(0xFF9EA3AB),
        ),
        look = FilmLook(
            mono = 1f, exposure = 0.05f, contrast = 0.4f, fade = 0.06f,
            shadowTint = Rgb(0.49f, 0.5f, 0.52f), highlightTint = Rgb(0.51f, 0.5f, 0.49f), split = 0.2f,
            grain = 0.12f, grainSize = 1.2f, vignette = 0.3f, bloom = 0.08f,
        ),
    ),
    FilmStock(
        id = "grit", name = "Grit", iso = 3200, notes = "PUSHED · CRUSHED · STREET",
        category = FilmCategory.Mono, body = Color(0xFF1E1E1E), band = Color(0xFFF2D03B),
        camera = CameraBody(
            model = "STREET 28", kind = "WIDE SNAPSHOT", material = Material.Metal,
            color = Color(0xFF121212), accent = Color(0xFFF2D03B), finder = Finder.Compact,
            corner = 16.dp, bezel = 2.dp, shutter = Color(0xFF2A2A2A), shutterRing = Color(0xFFF2D03B),
        ),
        look = FilmLook(
            mono = 1f, exposure = 0.1f, contrast = 0.95f, fade = 0.04f,
            grain = 0.6f, grainSize = 2.6f, vignette = 0.6f, bloom = 0.15f, aberration = 0.1f,
        ),
    ),
    FilmStock(
        id = "sepia", name = "Sepia", iso = 125, notes = "TONED PRINT · ANTIQUE",
        category = FilmCategory.Mono, body = Color(0xFFB08356), band = Color(0xFF2E1E10),
        camera = CameraBody(
            model = "PARLOUR No.2", kind = "FOLDING CAMERA", material = Material.Leather,
            color = Color(0xFF241A12), accent = Color(0xFFCFA576), finder = Finder.Rangefinder,
            corner = 6.dp, bezel = 4.dp, shutter = Color(0xFFCFA576), shutterRing = Color(0xFF8E6B47),
        ),
        look = FilmLook(
            mono = 1f, exposure = 0.08f, contrast = 0.45f, fade = 0.28f,
            shadowTint = Rgb(0.46f, 0.4f, 0.34f), highlightTint = Rgb(0.66f, 0.56f, 0.42f), split = 1f,
            grain = 0.22f, grainSize = 1.7f, vignette = 0.65f, bloom = 0.2f,
        ),
    ),
    FilmStock(
        id = "ghost", name = "Ghost", iso = 200, notes = "INFRARED · GLOWING · DREAMY",
        category = FilmCategory.Mono, body = Color(0xFF3A1416), band = Color(0xFFE8E2D8),
        camera = CameraBody(
            model = "SPECTRE IR", kind = "FILTERED SLR", material = Material.Leather,
            color = Color(0xFF161214), accent = Color(0xFFD9584E), finder = Finder.Slr,
            corner = 12.dp, bezel = 3.dp, shutter = Color(0xFF1E1A1C), shutterRing = Color(0xFFD9584E),
        ),
        look = FilmLook(
            mono = 1f, exposure = 0.25f, contrast = 0.7f, fade = 0.05f,
            grain = 0.3f, grainSize = 2f, vignette = 0.55f, halation = 0.3f, bloom = 0.85f,
        ),
    ),

    // ── Slide ───────────────────────────────────────────────────────
    FilmStock(
        id = "chroma", name = "Chroma", iso = 50, notes = "SLIDE · VIVID · CRISP",
        category = FilmCategory.Slide, body = Color(0xFF3A5BD9), band = Color(0xFFF5D547),
        camera = CameraBody(
            model = "CHROMA SLR", kind = "SINGLE LENS REFLEX", material = Material.Leather,
            color = Color(0xFF111319), accent = Color(0xFF8EA4FF), finder = Finder.Slr,
            corner = 12.dp, bezel = 3.dp, shutter = Color(0xFF1C1C21), shutterRing = Color(0xFFD9D9DE),
        ),
        look = FilmLook(
            exposure = -0.1f, contrast = 0.6f, saturation = 1.4f,
            warmth = 0.1f, tint = 0.08f,
            shadowTint = Rgb(0.45f, 0.45f, 0.6f), highlightTint = Rgb(0.55f, 0.5f, 0.45f), split = 0.35f,
            grain = 0.07f, grainSize = 1.2f, vignette = 0.3f, halation = 0.05f, bloom = 0.1f,
        ),
    ),
    FilmStock(
        id = "vista", name = "Vista", iso = 64, notes = "DEEP SKIES · WARM REDS",
        category = FilmCategory.Slide, body = Color(0xFFD8B43C), band = Color(0xFFB3261E),
        camera = CameraBody(
            model = "VISTA RF", kind = "TRAVEL RANGEFINDER", material = Material.Metal,
            color = Color(0xFF1F1D1A), accent = Color(0xFFE5C25A), finder = Finder.Rangefinder,
            corner = 10.dp, bezel = 2.dp, shutter = Color(0xFFB3261E), shutterRing = Color(0xFFE5C25A),
        ),
        look = FilmLook(
            exposure = -0.15f, contrast = 0.65f, saturation = 1.3f, fade = 0.04f,
            warmth = 0.3f, tint = 0.05f,
            shadowTint = Rgb(0.44f, 0.46f, 0.6f), highlightTint = Rgb(0.6f, 0.52f, 0.42f), split = 0.55f,
            grain = 0.09f, grainSize = 1.3f, vignette = 0.38f, halation = 0.08f, bloom = 0.05f,
        ),
    ),
    FilmStock(
        id = "cross", name = "Cross", iso = 100, notes = "CROSS-PROCESSED · ACID",
        category = FilmCategory.Slide, body = Color(0xFF29B6C9), band = Color(0xFFF3E14A),
        camera = CameraBody(
            model = "CROSSWIRE", kind = "PLASTIC LENS 35", material = Material.Plastic,
            color = Color(0xFF14262A), accent = Color(0xFF4FD4E6), finder = Finder.Compact,
            corner = 28.dp, bezel = 4.dp, shutter = Color(0xFFF3E14A), shutterRing = Color(0xFF4FD4E6),
        ),
        look = FilmLook(
            exposure = 0.05f, contrast = 0.7f, saturation = 1.35f, fade = 0.08f,
            warmth = 0.15f, tint = -0.25f,
            shadowTint = Rgb(0.3f, 0.55f, 0.66f), highlightTint = Rgb(0.7f, 0.66f, 0.3f), split = 1f,
            grain = 0.2f, grainSize = 1.7f, vignette = 0.55f, halation = 0.1f, bloom = 0.15f,
            aberration = 0.4f,
        ),
    ),

    // ── Cine ────────────────────────────────────────────────────────
    FilmStock(
        id = "cine", name = "Cine", iso = 800, notes = "TUNGSTEN · HALATION",
        category = FilmCategory.Cine, body = Color(0xFFC8463C), band = Color(0xFF1A0E0C),
        camera = CameraBody(
            model = "SUPER 8", kind = "CINE · 24 FPS", material = Material.Metal,
            color = Color(0xFF1E1D20), accent = Color(0xFFE0574B), finder = Finder.Cine,
            corner = 14.dp, bezel = 2.dp, shutter = Color(0xFFD8453A), shutterRing = Color(0xFFE0574B),
        ),
        look = FilmLook(
            contrast = 0.45f, saturation = 0.95f, fade = 0.15f,
            warmth = -0.55f, tint = 0.05f,
            shadowTint = Rgb(0.35f, 0.5f, 0.6f), highlightTint = Rgb(0.6f, 0.5f, 0.42f), split = 0.55f,
            grain = 0.3f, grainSize = 2.0f, vignette = 0.4f, halation = 0.85f, bloom = 0.3f,
            aberration = 0.35f,
        ),
    ),
    FilmStock(
        id = "daylight", name = "Daylight", iso = 250, notes = "TEAL & ORANGE · CINEMATIC",
        category = FilmCategory.Cine, body = Color(0xFF2E6F7E), band = Color(0xFFE88A3A),
        camera = CameraBody(
            model = "CINE 16", kind = "SIXTEEN MILLIMETRE", material = Material.Metal,
            color = Color(0xFF1A1F21), accent = Color(0xFFE88A3A), finder = Finder.Cine,
            corner = 12.dp, bezel = 2.dp, shutter = Color(0xFFE88A3A), shutterRing = Color(0xFF7FB5C2),
        ),
        look = FilmLook(
            exposure = 0f, contrast = 0.4f, saturation = 1f, fade = 0.12f,
            warmth = 0.1f, tint = 0f,
            shadowTint = Rgb(0.32f, 0.52f, 0.6f), highlightTint = Rgb(0.68f, 0.52f, 0.36f), split = 0.9f,
            grain = 0.2f, grainSize = 1.6f, vignette = 0.35f, halation = 0.35f, bloom = 0.15f,
            aberration = 0.15f,
        ),
    ),
    FilmStock(
        id = "bypass", name = "Bypass", iso = 500, notes = "BLEACH BYPASS · STEELY",
        category = FilmCategory.Cine, body = Color(0xFF6E7378), band = Color(0xFF0F1113),
        camera = CameraBody(
            model = "BYPASS 35", kind = "STUDIO CINE", material = Material.Metal,
            color = Color(0xFF1B1C1E), accent = Color(0xFFAEB4BA), finder = Finder.Cine,
            corner = 8.dp, bezel = 3.dp, shutter = Color(0xFFAEB4BA), shutterRing = Color(0xFF5D6268),
        ),
        look = FilmLook(
            exposure = -0.05f, contrast = 0.9f, saturation = 0.45f, fade = 0.05f,
            warmth = -0.1f,
            shadowTint = Rgb(0.44f, 0.5f, 0.54f), highlightTint = Rgb(0.54f, 0.52f, 0.48f), split = 0.4f,
            grain = 0.28f, grainSize = 1.8f, vignette = 0.5f, halation = 0.15f, bloom = 0.1f,
        ),
    ),

    // ── Instant ─────────────────────────────────────────────────────
    FilmStock(
        id = "instant", name = "Instant", iso = 600, notes = "FADED · DREAMY",
        category = FilmCategory.Instant, body = Color(0xFFF2E6CC), band = Color(0xFFE2574C),
        camera = CameraBody(
            model = "INSTANT 600", kind = "SQUARE PRINTS", material = Material.Plastic,
            color = Color(0xFF1D1C1B), accent = Color(0xFFE2574C), finder = Finder.Instant,
            aspect = 1f, corner = 18.dp, shutter = Color(0xFFE2574C), shutterRing = Color(0xFFF2E6CC),
            instant = true,
        ),
        look = FilmLook(
            exposure = 0.15f, contrast = 0.15f, saturation = 0.75f, fade = 0.45f,
            warmth = 0.2f, tint = -0.15f,
            shadowTint = Rgb(0.4f, 0.55f, 0.5f), highlightTint = Rgb(0.6f, 0.55f, 0.45f), split = 0.65f,
            grain = 0.12f, grainSize = 1.5f, vignette = 0.6f, halation = 0.1f, bloom = 0.35f,
            aberration = 0.15f,
        ),
    ),
    FilmStock(
        id = "ash", name = "Ash", iso = 640, notes = "MONOCHROME INSTANT",
        category = FilmCategory.Instant, body = Color(0xFF3B3B3B), band = Color(0xFFF0ECE4),
        camera = CameraBody(
            model = "INSTANT SX", kind = "FOLDING INSTANT", material = Material.Leather,
            color = Color(0xFF1A1A1A), accent = Color(0xFFD8D4CC), finder = Finder.Instant,
            aspect = 1f, corner = 14.dp, bezel = 2.dp, shutter = Color(0xFFD8D4CC), shutterRing = Color(0xFF8A8680),
            instant = true,
        ),
        look = FilmLook(
            mono = 1f, exposure = 0.15f, contrast = 0.3f, fade = 0.32f,
            shadowTint = Rgb(0.48f, 0.5f, 0.54f), highlightTint = Rgb(0.53f, 0.51f, 0.48f), split = 0.5f,
            grain = 0.1f, grainSize = 1.4f, vignette = 0.6f, bloom = 0.35f,
        ),
    ),
    FilmStock(
        id = "sunburnt", name = "Sunburnt", iso = 600, notes = "EXPIRED INSTANT · ORANGE",
        category = FilmCategory.Instant, body = Color(0xFFF0A35E), band = Color(0xFF4A2412),
        camera = CameraBody(
            model = "RAINBOW 1000", kind = "STRIPED INSTANT", material = Material.Plastic,
            color = Color(0xFF221C18), accent = Color(0xFFF0A35E), finder = Finder.Instant,
            aspect = 1f, corner = 22.dp, shutter = Color(0xFFF0A35E), shutterRing = Color(0xFFF6E3CB),
            instant = true,
        ),
        look = FilmLook(
            exposure = 0.25f, contrast = 0.2f, saturation = 0.7f, fade = 0.55f,
            warmth = 0.7f, tint = 0.1f,
            shadowTint = Rgb(0.55f, 0.45f, 0.38f), highlightTint = Rgb(0.68f, 0.55f, 0.36f), split = 0.8f,
            grain = 0.18f, grainSize = 1.7f, vignette = 0.7f, halation = 0.2f, bloom = 0.45f,
            leak = 0.2f, aberration = 0.2f,
        ),
    ),

    // ── Toy ─────────────────────────────────────────────────────────
    FilmStock(
        id = "throwaway", name = "Throwaway", iso = 400, notes = "FLASH · LEAKS · GRIT",
        category = FilmCategory.Toy, body = Color(0xFF3E9B5F), band = Color(0xFFF4D23C),
        camera = CameraBody(
            model = "SNAP & GO", kind = "SINGLE USE", material = Material.Plastic,
            color = Color(0xFF173420), accent = Color(0xFFF4D23C), finder = Finder.Disposable,
            finderScale = 0.74f, corner = 18.dp, bezel = 10.dp,
            shutter = Color(0xFFF4D23C), shutterRing = Color(0xFFF4D23C),
        ),
        look = FilmLook(
            exposure = 0.1f, contrast = 0.5f, saturation = 1.15f, fade = 0.12f,
            warmth = 0.15f, tint = -0.35f,
            shadowTint = Rgb(0.42f, 0.55f, 0.45f), highlightTint = Rgb(0.58f, 0.55f, 0.42f), split = 0.5f,
            grain = 0.32f, grainSize = 1.8f, vignette = 0.55f, halation = 0.2f, bloom = 0.2f,
            leak = 0.65f, aberration = 0.6f,
        ),
    ),
    FilmStock(
        id = "bloom", name = "Bloom", iso = 120, notes = "MEDIUM FORMAT TOY · SQUARE",
        category = FilmCategory.Toy, body = Color(0xFF8A6FD1), band = Color(0xFFF2EADB),
        camera = CameraBody(
            model = "BLOOM 120", kind = "PLASTIC MEDIUM FORMAT", material = Material.Plastic,
            color = Color(0xFF1C1826), accent = Color(0xFFB4A0F0), finder = Finder.Compact,
            aspect = 1f, finderScale = 0.9f, corner = 30.dp, bezel = 8.dp,
            shutter = Color(0xFFB4A0F0), shutterRing = Color(0xFFF2EADB),
        ),
        look = FilmLook(
            exposure = 0.05f, contrast = 0.55f, saturation = 1.2f, fade = 0.1f,
            warmth = 0.1f, tint = 0.1f,
            shadowTint = Rgb(0.44f, 0.46f, 0.6f), highlightTint = Rgb(0.6f, 0.54f, 0.44f), split = 0.6f,
            grain = 0.24f, grainSize = 1.8f, vignette = 0.95f, halation = 0.15f, bloom = 0.3f,
            leak = 0.4f, aberration = 0.7f,
        ),
    ),
    FilmStock(
        id = "pinhole", name = "Pinhole", iso = 100, notes = "NO LENS · SOFT · DEEP VIGNETTE",
        category = FilmCategory.Toy, body = Color(0xFFB8A27A), band = Color(0xFF2A2218),
        camera = CameraBody(
            model = "TIN PINHOLE", kind = "LENSLESS BOX", material = Material.Metal,
            color = Color(0xFF26221C), accent = Color(0xFFCDB78E), finder = Finder.Disposable,
            finderScale = 0.82f, corner = 10.dp, bezel = 6.dp,
            shutter = Color(0xFFCDB78E), shutterRing = Color(0xFF7D6E54),
        ),
        look = FilmLook(
            exposure = 0.05f, contrast = 0.3f, saturation = 0.8f, fade = 0.25f,
            warmth = 0.25f,
            shadowTint = Rgb(0.5f, 0.47f, 0.44f), highlightTint = Rgb(0.6f, 0.55f, 0.46f), split = 0.5f,
            grain = 0.26f, grainSize = 1.9f, vignette = 1f, halation = 0.1f, bloom = 0.6f,
            aberration = 0.3f,
        ),
    ),
    FilmStock(
        id = "redscale", name = "Redscale", iso = 50, notes = "LOADED BACKWARDS · FIERY",
        category = FilmCategory.Toy, body = Color(0xFFB8321F), band = Color(0xFFF5C04A),
        camera = CameraBody(
            model = "REDSCALE", kind = "REVERSED ROLL", material = Material.Plastic,
            color = Color(0xFF2A1210), accent = Color(0xFFF07A3A), finder = Finder.PointShoot,
            corner = 24.dp, bezel = 4.dp, shutter = Color(0xFFF5C04A), shutterRing = Color(0xFFF07A3A),
        ),
        look = FilmLook(
            exposure = 0.1f, contrast = 0.55f, saturation = 1.1f, fade = 0.1f,
            warmth = 1f, tint = 0.15f,
            shadowTint = Rgb(0.72f, 0.3f, 0.16f), highlightTint = Rgb(0.78f, 0.6f, 0.26f), split = 1f,
            grain = 0.28f, grainSize = 1.9f, vignette = 0.6f, halation = 0.4f, bloom = 0.2f,
            leak = 0.15f, aberration = 0.25f,
        ),
    ),
)
