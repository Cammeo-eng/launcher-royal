package com.tostes.royal

/** Ajustes fixos do launcher. Mude aqui e gere um APK novo. */
object Config {
    const val OWNER_NAME = "Fabrício"

    // Clima (Open-Meteo, sem chave)
    const val CITY = "Fazenda Rio Grande"
    const val LATITUDE = -25.659
    const val LONGITUDE = -49.309

    /** "CAMERA" vira o app de câmera padrão do tablet. */
    val DEFAULT_DOCK = listOf(
        "com.whatsapp",
        "com.instagram.android",
        "com.google.android.youtube",
        "com.spotify.music",
        "com.android.chrome",
        "com.google.android.gm",
        "com.netflix.mediaclient",
        "CAMERA",
    )

    val DEFAULT_HOME = listOf(
        "com.android.vending",
        "com.google.android.apps.photos",
        "com.google.android.calendar",
        "com.google.android.apps.maps",
        "com.google.android.deskclock",
        "com.google.android.calculator",
        "com.google.android.apps.docs",
        "com.android.settings",
    )

    val ACCENTS = listOf(0xFFC9A96EL, 0xFFD8C3A0L, 0xFF9DB4D6L, 0xFFE7DCC8L)
    val ACCENT_NAMES = listOf("Dourado", "Champanhe", "Azul gelo", "Marfim")

    val QUOTES = listOf(
        "Faça com calma.\nFaça com classe.",
        "Elegância é escolher\no essencial.",
        "Constância vence\na pressa.",
        "O simples, bem feito,\nnunca sai de moda.",
        "Respire.\nDepois decida.",
        "Menos barulho,\nmais resultado.",
        "Cuide dos detalhes.\nEles cuidam do resto.",
        "Organize o dia antes\nque ele organize você.",
        "Discrição também é\numa forma de presença.",
        "Hoje é um bom dia para\nterminar o que começou.",
        "Devagar e com\ncapricho.",
        "Postura de quem\njá chegou lá.",
    )
}
