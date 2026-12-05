package com.kelvin.karhutla

data class User(val id: Long, val name: String, val email: String, val phone: String, val role: String)
data class Incident(
    val id: Long, val reporterId: Long, val reporterName: String,
    val kind: String, val description: String, val address: String, val observedAt: String,
    val latitude: Double, val longitude: Double, val status: String, val createdAt: String,
    val suggestedAgencyId: Long = 0L
)
data class StatusEvent(
    val id: Long, val reportId: Long, val author: String, val previous: String,
    val status: String, val note: String, val date: String
)
data class Agency(
    val id: Long, val name: String, val address: String,
    val phone: String, val lat: Double, val lon: Double,
    val south: Double, val north: Double, val west: Double, val east: Double
)
data class Assignment(val reportId: Long, val agencyId: Long, val officerId: Long, val adminId: Long, val date: String, val note: String)

object FireRules {
    const val PENDING = "Menunggu Verifikasi"
    const val VERIFIED = "Terverifikasi"
    const val ASSIGNED = "Ditugaskan"
    const val IN_PROGRESS = "Dalam Penanganan"
    const val DONE = "Selesai"
    const val INVALID = "Tidak Valid/Duplikat"
    val statuses = listOf(PENDING, VERIFIED, ASSIGNED, IN_PROGRESS, DONE, INVALID)
    fun validCoordinates(lat: Double, lon: Double) = lat in -90.0..90.0 && lon in -180.0..180.0
    fun validStatusUpdate(from: String, to: String): Boolean = when (from) {
        PENDING -> to in listOf(VERIFIED, INVALID)
        VERIFIED -> to in listOf(ASSIGNED, INVALID)
        ASSIGNED -> to in listOf(IN_PROGRESS, INVALID)
        IN_PROGRESS -> to in listOf(DONE, INVALID)
        else -> false
    }
    fun pointInPolygon(lat: Double, lon: Double, poly: List<Pair<Double,Double>>): Boolean {
        if (poly.size < 3) return false
        var inside=false
        var previous=poly.last()
        for (p in poly) {
            val (y1,x1)=p
            val (y2,x2)=previous
            // Boundary counts as covered, matching ST_Covers semantics for demo polygons.
            val cross=(lon-x1)*(y2-y1)-(lat-y1)*(x2-x1)
            if(kotlin.math.abs(cross)<1e-10 && lat>=minOf(y1,y2) && lat<=maxOf(y1,y2) && lon>=minOf(x1,x2) && lon<=maxOf(x1,x2))return true
            val intersects=((y1>lat)!=(y2>lat)) && (lon < (x2-x1)*(lat-y1)/(y2-y1)+x1)
            if(intersects) inside=!inside
            previous=p
        }
        return inside
    }
    fun rectanglePolygon(a: Agency): List<Pair<Double,Double>> = listOf(
        a.south to a.west,a.south to a.east,a.north to a.east,a.north to a.west
    )
    fun agencyCandidate(lat:Double,lon:Double,agencies:List<Agency>):Agency? = agencies
        .filter{ pointInPolygon(lat,lon,rectanglePolygon(it)) }
        .sortedWith(compareBy<Agency> { (it.north-it.south)*(it.east-it.west) }
            .thenBy { (it.lat-lat)*(it.lat-lat)+(it.lon-lon)*(it.lon-lon) })
        .firstOrNull()
}
