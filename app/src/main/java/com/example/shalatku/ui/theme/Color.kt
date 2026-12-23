package com.example.shalatku.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */

// The only place with hex colours. Composables ask for colour roles from MaterialTheme.
// Palette sourced from UII's own branding guidelines (uii.ac.id/profil/logo): midnight
// blue symbolizes firmness/authority, gold symbolizes hope/education, gray/white is the
// neutral support color. See UiiLogo.kt for the actual shield+wordmark asset.

/** UII brand blue (primary), light-theme shade -- "ketegasan dan kewibawaan" (firmness/authority). */
val UiiBlue = Color(0xFF0A379D)
/** UII brand blue, dark-theme shade (lighter so it stays legible on a dark surface). */
val UiiBlueLight = Color(0xFFB0C6FF)
/** Primary container tint, light theme. */
val UiiBlueContainerLight = Color(0xFFDCE2FF)
/** Primary container tint, dark theme. */
val UiiBlueContainerDark = Color(0xFF0A379D)

/** UII brand gold (tertiary/accent) -- "harapan dan pendidikan" (hope/education). */
val UiiGold = Color(0xFFFFCD3C)
/** Tertiary container tint, light theme. */
val UiiGoldContainerLight = Color(0xFFFFE08A)
/** Tertiary container tint, dark theme. */
val UiiGoldContainerDark = Color(0xFF5C4300)

/** UII brand neutral gray (secondary), used for supporting UI chrome. */
val UiiGray = Color(0xFF404040)
/** Secondary container tint, light theme. */
val UiiGrayContainerLight = Color(0xFFE0E0E0)
/** Secondary container tint, dark theme. */
val UiiGrayContainerDark = Color(0xFF404040)
