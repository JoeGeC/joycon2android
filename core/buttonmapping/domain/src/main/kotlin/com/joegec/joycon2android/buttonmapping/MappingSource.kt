package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.JoyconButton

/** What drives a mapping target: a physical button, one direction of a physical stick, or several of those held together. */
sealed interface MappingSource {
    val id: String

    data class Button(val button: JoyconButton) : MappingSource {
        override val id: String get() = button.name
    }

    data class Stick(val stick: StickSource, val direction: StickDirection) : MappingSource {
        override val id: String get() = "${stick.name}_${direction.name}"
    }

    /** docs/virtual-gamepad.md#chords */
    data class Chord(val parts: Set<MappingSource>) : MappingSource {
        override val id: String get() = parts.map { it.id }.sorted().joinToString(CHORD_SEPARATOR)
    }

    companion object {
        private const val CHORD_SEPARATOR = "+"

        /** Null for "None" or an id no longer recognised, so a stale entry binds nothing. */
        fun fromId(id: String): MappingSource? {
            val parts = id.split(CHORD_SEPARATOR).map { singleFromId(it) ?: return null }
            return heldTogether(parts)
        }

        /** One source alone is itself, not a chord. Null for none. */
        fun heldTogether(parts: Collection<MappingSource>): MappingSource? =
            if (parts.distinct().size > 1) Chord(parts.toSet()) else parts.firstOrNull()

        private fun singleFromId(id: String): MappingSource? =
            JoyconButton.entries.firstOrNull { it.name == id }?.let(::Button)
                ?: allStickDirections().firstOrNull { it.id == id }

        fun directionsOf(stick: StickSource): List<Stick> = StickDirection.entries.map { Stick(stick, it) }

        private fun allStickDirections() = StickSource.entries.flatMap(::directionsOf)
    }
}
