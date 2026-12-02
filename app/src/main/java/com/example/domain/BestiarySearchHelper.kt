package com.example.domain

import com.example.data.model.SpiritElement
import com.example.data.model.SpiritPet
import com.example.data.model.SpiritRarity
import java.text.Normalizer
import java.util.Locale

private val DIACRITIC_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

/**
 * Strips tone diacritics (e.g. "Yīng Lóng" -> "ying long") for forgiving Chinese Pinyin search.
 */
fun normalizeForSearch(input: String): String {
    val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
    return DIACRITIC_REGEX.replace(decomposed, "").lowercase(Locale.US)
}

/**
 * Filters Bestiary spirits by Chinese name, tone-insensitive Pinyin (with or without spaces),
 * title, realm, English/Chinese element name (e.g. "fire" / "炽火" / "火"), rarity, and capture status.
 */
fun filterBestiarySpirits(
    allSpirits: List<SpiritPet>,
    searchQuery: String,
    selectedElement: SpiritElement?,
    selectedRarity: SpiritRarity?,
    showOnlyCaptured: Boolean,
    capturedIds: Set<String>
): List<SpiritPet> {
    val trimmed = searchQuery.trim()
    val normQuery = normalizeForSearch(trimmed)
    val compactQuery = normQuery.replace(" ", "")

    return allSpirits.filter { spirit ->
        val matchesSearch = if (trimmed.isEmpty()) {
            true
        } else {
            val normPinyin = normalizeForSearch(spirit.pinyin)
            val compactPinyin = normPinyin.replace(" ", "")
            spirit.name.contains(trimmed, ignoreCase = true) ||
                spirit.title.contains(trimmed, ignoreCase = true) ||
                spirit.realm.contains(trimmed, ignoreCase = true) ||
                spirit.element.title.contains(trimmed, ignoreCase = true) ||
                spirit.element.glyph.contains(trimmed, ignoreCase = true) ||
                spirit.element.name.lowercase(Locale.US).contains(normQuery) ||
                normPinyin.contains(normQuery) ||
                compactPinyin.contains(compactQuery)
        }
        val matchesElement = selectedElement == null || spirit.element == selectedElement
        val matchesRarity = selectedRarity == null || spirit.rarity == selectedRarity
        val matchesCaptured = !showOnlyCaptured || capturedIds.contains(spirit.id)
        matchesSearch && matchesElement && matchesRarity && matchesCaptured
    }
}
