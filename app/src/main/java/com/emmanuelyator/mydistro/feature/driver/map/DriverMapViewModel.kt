package com.emmanuelyator.mydistro.feature.driver.map

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emmanuelyator.mydistro.core.model.Trip
import com.emmanuelyator.mydistro.feature.driver.domain.TripRepository
import com.emmanuelyator.mydistro.navigation.Routes
import com.mapbox.geojson.Point
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DriverMapViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val tripRepository: TripRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _activeTrip = MutableStateFlow<Trip?>(null)
    val activeTrip: StateFlow<Trip?> = _activeTrip.asStateFlow()

    private val _routePoints = MutableStateFlow<List<Point>>(emptyList())
    val routePoints: StateFlow<List<Point>> = _routePoints.asStateFlow()

    init {
        loadActiveTrip()
        startLocationUpdates()
    }

    private var locationListener: LocationListener? = null

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
            != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(LocationManager::class.java) ?: return
        val listener = LocationListener { location: Location ->
            val tripId = _activeTrip.value?.id ?: return@LocationListener
            viewModelScope.launch {
                tripRepository.reportLocation(tripId, location.latitude, location.longitude)
            }
        }
        locationListener = listener
        val provider = when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> return
        }
        manager.requestLocationUpdates(provider, 15_000L, 25f, listener, Looper.getMainLooper())
    }

    override fun onCleared() {
        locationListener?.let { listener ->
            context.getSystemService(LocationManager::class.java)?.removeUpdates(listener)
        }
        super.onCleared()
    }

    private fun loadActiveTrip() {
        val requestedTripId = savedStateHandle.get<String>(Routes.Args.TRIP_ID)

        viewModelScope.launch {
            if (requestedTripId != null) {
                tripRepository.observeTrip(requestedTripId).collect { trip ->
                    _activeTrip.value = trip
                }
            } else {
                tripRepository.observeActiveTrips().collect { trips ->
                    val trip = trips.firstOrNull { it.status == com.emmanuelyator.mydistro.core.model.TripStatus.ONGOING }
                        ?: trips.firstOrNull { it.status == com.emmanuelyator.mydistro.core.model.TripStatus.SCHEDULED }
                    _activeTrip.value = trip
                }
            }
        }
    }

    fun fetchRoute(waypoints: List<Point>, token: String) {
        val stored = RouteFetcher.parseGeometry(_activeTrip.value?.routeGeometry)
        _routePoints.value = stored.ifEmpty { RouteFetcher.straightLine(waypoints) }
    }
}
