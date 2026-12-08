package com.nadinee.snowglobe

enum class GlobeSceneId {
    SNOWMAN,
    COTTAGE,
    NUTCRACKER,
}

data class SnowGlobeDefinition(
    val id: GlobeSceneId,
    val title: String,
    val melodyLabel: String,
    val trackId: MusicTrackId,
)

object SnowGlobeCatalog {
    val items = listOf(
        SnowGlobeDefinition(
            id = GlobeSceneId.SNOWMAN,
            title = "Снеговик в лесу",
            melodyLabel = "Jingle Bells",
            trackId = MusicTrackId.JINGLE_BELLS,
        ),
        SnowGlobeDefinition(
            id = GlobeSceneId.COTTAGE,
            title = "Зимний домик",
            melodyLabel = "Silent Night",
            trackId = MusicTrackId.SILENT_NIGHT,
        ),
        SnowGlobeDefinition(
            id = GlobeSceneId.NUTCRACKER,
            title = "Рождественская сказка",
            melodyLabel = "Фея Драже",
            trackId = MusicTrackId.SUGAR_PLUM,
        ),
    )
}
