package com.example.pw23.model

enum class MediaKind(val label: String) {
    PHOTO("Фото"),
    PDF("PDF"),
    DOCX("DOCX")
}

enum class MediaSortBy(val label: String) {
    DATE_DESC("За датою"),
    TYPE("За типом"),
    NAME("За назвою")
}

data class SubstationMediaEntry(
    val id: String,
    val displayName: String,
    val fileName: String,
    val kind: MediaKind,
    val stationObject: String,
    val addedAtMs: Long,
    val sizeKb: Long
)