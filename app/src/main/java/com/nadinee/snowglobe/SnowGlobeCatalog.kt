package com.nadinee.snowglobe

data class SnowGlobeDefinition(
    val id: GlobeSceneId,
    val title: String,
    val melodyLabel: String,
    val trackId: MusicTrackId,
)

enum class GlobeSceneId {
    SNOWMAN,
    TREE_BUNNY,
    DECORATED_HOUSE,
    WINTER_VILLAGE,
    SANTA_SLEIGH,
}

object SnowGlobeCatalog {
    val items = listOf(
        SnowGlobeDefinition(
            id = GlobeSceneId.SNOWMAN,
            title = "Снеговик в лесу",
            melodyLabel = "Jingle Bells",
            trackId = MusicTrackId.JINGLE_BELLS,
        ),
        SnowGlobeDefinition(
            id = GlobeSceneId.TREE_BUNNY,
            title = "Ёлка с зайцем",
            melodyLabel = "В лесу родилась ёлочка",
            trackId = MusicTrackId.CHRISTMAS_TREE_RU,
        ),
        SnowGlobeDefinition(
            id = GlobeSceneId.DECORATED_HOUSE,
            title = "Украшенный дом",
            melodyLabel = "Silent Night",
            trackId = MusicTrackId.SILENT_NIGHT,
        ),
        SnowGlobeDefinition(
            id = GlobeSceneId.WINTER_VILLAGE,
            title = "Зимняя деревушка",
            melodyLabel = "Фея Драже",
            trackId = MusicTrackId.SUGAR_PLUM,
        ),
        SnowGlobeDefinition(
            id = GlobeSceneId.SANTA_SLEIGH,
            title = "Сани Деда Мороза",
            melodyLabel = "We Wish You a Merry Christmas",
            trackId = MusicTrackId.WE_WISH_YOU,
        ),
    )
}
