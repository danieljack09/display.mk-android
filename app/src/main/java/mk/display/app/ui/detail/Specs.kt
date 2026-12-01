package mk.display.app.ui.detail

import mk.display.app.R
import mk.display.app.data.remote.TvDto

/**
 * One spec row. [valueRes] covers yes/no/unknown, which have to be translated;
 * [value] covers everything already in its final form.
 */
data class SpecRow(
    val labelRes: Int,
    val value: String? = null,
    val valueRes: Int? = null,
)

data class SpecGroup(val titleRes: Int, val rows: List<SpecRow>)

private fun bool(value: Boolean) = if (value) R.string.value_yes else R.string.value_no

/** The server writes an unknown text spec as "—"; treat that as absent. */
private fun text(value: String?): String? =
    value?.takeIf { it.isNotBlank() && it != "—" && it != "-" }

/**
 * Grouped the same way as the TV page on the site, so someone who used the web
 * first finds the same number in the same place.
 */
fun TvDto.specGroups(): List<SpecGroup> = listOf(
    SpecGroup(
        R.string.specs_basic,
        listOfNotNull(
            size?.let { SpecRow(R.string.spec_size, "$it\"") },
            text(resolution)?.let { SpecRow(R.string.spec_resolution, it) },
            text(technology)?.let { SpecRow(R.string.spec_technology, it) },
            refreshRate?.let { SpecRow(R.string.spec_refresh, "$it Hz") },
        ),
    ),
    SpecGroup(
        R.string.specs_smart,
        listOfNotNull(
            year?.let { SpecRow(R.string.spec_year, it.toString()) },
            text(os)?.let { SpecRow(R.string.spec_os, it) },
            hdmi?.let { SpecRow(R.string.spec_hdmi, it.toString()) },
            usb?.let { SpecRow(R.string.spec_usb, it.toString()) },
        ),
    ),
    SpecGroup(
        R.string.specs_picture,
        listOf(
            SpecRow(
                R.string.spec_processor,
                text(pictureProcessor),
                if (text(pictureProcessor) == null) R.string.value_unknown else null,
            ),
            SpecRow(
                R.string.spec_hdr_formats,
                hdrFormats.takeIf { it.isNotEmpty() }?.joinToString(", "),
                if (hdrFormats.isEmpty()) R.string.value_unknown else null,
            ),
            SpecRow(
                R.string.spec_brightness,
                text(brightness),
                if (text(brightness) == null) R.string.value_unknown else null,
            ),
            SpecRow(R.string.spec_dolby_vision, valueRes = bool(dolbyVision)),
        ),
    ),
    SpecGroup(
        R.string.specs_gaming,
        listOf(
            SpecRow(R.string.spec_vrr, valueRes = bool(vrr)),
            SpecRow(R.string.spec_allm, valueRes = bool(allm)),
            SpecRow(R.string.spec_freesync, valueRes = bool(freeSync)),
            SpecRow(R.string.spec_gsync, valueRes = bool(gSync)),
        ),
    ),
    SpecGroup(
        R.string.specs_sound,
        listOfNotNull(
            audioPower?.let { SpecRow(R.string.spec_audio_power, "$it W") },
            text(audioChannels)?.let { SpecRow(R.string.spec_audio_channels, it) },
            SpecRow(R.string.spec_dolby_atmos, valueRes = bool(dolbyAtmos)),
        ),
    ),
).filter { it.rows.isNotEmpty() }
