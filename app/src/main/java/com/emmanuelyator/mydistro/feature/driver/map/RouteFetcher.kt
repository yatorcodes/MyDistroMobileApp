package com.emmanuelyator.mydistro.feature.driver.map

import com.mapbox.geojson.Point
import org.json.JSONObject

object RouteFetcher {
    fun parseGeometry(geometry: String?): List<Point> {
        if (geometry.isNullOrBlank()) return emptyList()
        return try {
            val coordinates = JSONObject(geometry).getJSONArray("coordinates")
            buildList {
                for (index in 0 until coordinates.length()) {
                    val pair = coordinates.getJSONArray(index)
                    add(Point.fromLngLat(pair.getDouble(0), pair.getDouble(1)))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Straight line between the saved pins when the backend has not stored a route. */
    fun straightLine(waypoints: List<Point>): List<Point> = waypoints
}
