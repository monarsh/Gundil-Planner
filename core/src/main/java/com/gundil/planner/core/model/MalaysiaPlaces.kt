package com.gundil.planner.core.model

/**
 * Built-in Malaysian places: every state and federal territory capital, plus popular destinations.
 * Works offline, so users can pick a place without search.
 */
object MalaysiaPlaces {
    /** Map centre and limits for Malaysia (Peninsular, Sabah and Sarawak). */
    const val CENTER_LAT = 4.2
    const val CENTER_LON = 108.9
    const val NORTH = 8.0
    const val SOUTH = 0.5
    const val WEST = 99.0
    const val EAST = 119.9

    data class Preset(val name: String, val state: String, val latitude: Double, val longitude: Double) {
        fun toGeoResult() = GeoResult(name, "$state, Malaysia", latitude, longitude)
    }

    val all: List<Preset> = listOf(
        // Federal territories
        Preset("Kuala Lumpur", "W.P. Kuala Lumpur", 3.1390, 101.6869),
        Preset("KLCC", "W.P. Kuala Lumpur", 3.1579, 101.7116),
        Preset("Bukit Bintang", "W.P. Kuala Lumpur", 3.1466, 101.7108),
        Preset("Putrajaya", "W.P. Putrajaya", 2.9264, 101.6964),
        Preset("Labuan", "W.P. Labuan", 5.2831, 115.2308),
        // Selangor
        Preset("Shah Alam", "Selangor", 3.0733, 101.5185),
        Preset("Petaling Jaya", "Selangor", 3.1073, 101.6067),
        Preset("Subang Jaya", "Selangor", 3.0565, 101.5851),
        Preset("Cyberjaya", "Selangor", 2.9213, 101.6559),
        Preset("Klang", "Selangor", 3.0449, 101.4456),
        Preset("KLIA", "Selangor", 2.7456, 101.7072),
        Preset("Batu Caves", "Selangor", 3.2379, 101.6840),
        // Pahang
        Preset("Kuantan", "Pahang", 3.8077, 103.3260),
        Preset("Genting Highlands", "Pahang", 3.4236, 101.7932),
        Preset("Cameron Highlands", "Pahang", 4.4721, 101.3801),
        Preset("Bukit Fraser", "Pahang", 3.7121, 101.7363),
        Preset("Pulau Tioman", "Pahang", 2.8180, 104.1610),
        // North
        Preset("George Town", "Pulau Pinang", 5.4141, 100.3288),
        Preset("Butterworth", "Pulau Pinang", 5.3991, 100.3638),
        Preset("Ipoh", "Perak", 4.5975, 101.0901),
        Preset("Taiping", "Perak", 4.8510, 100.7410),
        Preset("Alor Setar", "Kedah", 6.1248, 100.3678),
        Preset("Langkawi", "Kedah", 6.3265, 99.8432),
        Preset("Kangar", "Perlis", 6.4414, 100.1986),
        // East coast
        Preset("Kota Bharu", "Kelantan", 6.1254, 102.2381),
        Preset("Kuala Terengganu", "Terengganu", 5.3296, 103.1370),
        Preset("Pulau Redang", "Terengganu", 5.7790, 103.0100),
        // South
        Preset("Seremban", "Negeri Sembilan", 2.7297, 101.9381),
        Preset("Port Dickson", "Negeri Sembilan", 2.5225, 101.7963),
        Preset("Melaka", "Melaka", 2.1896, 102.2501),
        Preset("Johor Bahru", "Johor", 1.4927, 103.7414),
        Preset("Desaru", "Johor", 1.5490, 104.2620),
        // Sabah
        Preset("Kota Kinabalu", "Sabah", 5.9804, 116.0735),
        Preset("Kinabalu Park", "Sabah", 6.0067, 116.5424),
        Preset("Sandakan", "Sabah", 5.8402, 118.1179),
        Preset("Semporna", "Sabah", 4.4794, 118.6115),
        // Sarawak
        Preset("Kuching", "Sarawak", 1.5535, 110.3593),
        Preset("Miri", "Sarawak", 4.3995, 113.9914),
        Preset("Sibu", "Sarawak", 2.2870, 111.8305),
        Preset("Bintulu", "Sarawak", 3.1667, 113.0333),
    )

    fun filter(query: String): List<Preset> {
        val q = query.trim()
        if (q.isEmpty()) return all
        return all.filter { it.name.contains(q, ignoreCase = true) || it.state.contains(q, ignoreCase = true) }
    }
}
