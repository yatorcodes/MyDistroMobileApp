package com.emmanuelyator.mydistro.feature.driver.data

import com.emmanuelyator.mydistro.core.common.AppError
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.core.database.TripDao
import com.emmanuelyator.mydistro.core.database.toEntity
import com.emmanuelyator.mydistro.core.model.Trip
import com.emmanuelyator.mydistro.core.model.TripStatus
import com.emmanuelyator.mydistro.feature.customer.data.backendMessage
import com.emmanuelyator.mydistro.feature.customer.data.toFailure
import com.emmanuelyator.mydistro.feature.driver.domain.TripRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

@Singleton
class NetworkTripRepository @Inject constructor(
    private val apiService: TripApiService,
    private val tripDao: TripDao
) : TripRepository {
    
    // Same memory cache pattern as the mock, but populated by the server
    private val trips = MutableStateFlow<List<Trip>>(emptyList())
    
    override fun observeActiveTrips(): Flow<List<Trip>> = trips.map { all ->
        all.filter { it.status.isActive }
            .sortedBy { trip -> if (trip.status == TripStatus.ONGOING) 0 else 1 }
    }
    
    override fun observeTripHistory(): Flow<List<Trip>> = trips.map { all ->
        all.filterNot { it.status.isActive }
    }
    
    override fun observeTrip(tripId: String): Flow<Trip?> = trips.map { all ->
        all.firstOrNull { it.id == tripId }
    }
    
    override suspend fun refresh(): DataResult<Unit> {
        return try {
            // Fetch both Active and History from your Spring Boot backend
            val response = apiService.listTrips()
            if (response.isSuccessful && response.body() != null) {
                val allTrips = response.body()!!.content.map { it.safeForDriverUi() }
                // Update UI flow
                trips.value = allTrips
                
                // Save everything to Room DB
                val now = System.currentTimeMillis()
                tripDao.replaceAll(allTrips.map { it.toEntity(now) })
                
                DataResult.Success(Unit)
            } else {
                DataResult.Failure(
                    AppError.Network(response.backendMessage("Could not load trips (${response.code()})"))
                )
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }
    
    override suspend fun confirmStopDelivery(
        tripId: String,
        stopId: String,
        otp: String
    ): DataResult<Trip> {
        return try {
            val response = apiService.confirmStopDelivery(tripId, stopId, ConfirmStopRequest(otp))
            
            if (response.isSuccessful && response.body() != null) {
                val updatedTrip = response.body()!!.safeForDriverUi()
                // Replace the old trip in our state flow with the updated one from the server
                trips.value = trips.value.map { if (it.id == tripId) updatedTrip else it }
                DataResult.Success(updatedTrip)
            } else {
                response.toFailure("Could not complete the delivery")
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun reportLocation(
        tripId: String,
        latitude: Double,
        longitude: Double
    ): DataResult<Unit> {
        return try {
            val response = apiService.pingTripLocation(tripId, LocationPingRequest(latitude, longitude))
            if (response.isSuccessful) DataResult.Success(Unit)
            else response.toFailure("Could not save the location update")
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }
}

private val TripStatus.isActive: Boolean
    get() = this == TripStatus.ONGOING || this == TripStatus.SCHEDULED || this == TripStatus.DELAYED

/**
 * Gson leaves Kotlin non-null fields null when the API omits them. Fill those
 * gaps before the trip list or the map reads them.
 */
private fun Trip.safeForDriverUi(): Trip = copy(
    tripNumber = tripNumber.orEmpty(),
    scheduledStartLabel = scheduledStartLabel.orEmpty().ifBlank { "Now" },
    origin = origin.safeLocation("Warehouse"),
    stops = ((stops as List<com.emmanuelyator.mydistro.core.model.TripStop>?).orEmpty()).map { stop ->
        stop.copy(
            etaLabel = stop.etaLabel.orEmpty().ifBlank { "Arriving" },
            distanceFromPreviousKm = (stop.distanceFromPreviousKm as Int?) ?: 0,
            location = stop.location.safeLocation("Delivery")
        )
    },
    itemsOnBoard = ((itemsOnBoard as List<com.emmanuelyator.mydistro.core.model.TripItem>?).orEmpty()).map { item ->
        item.copy(
            productName = item.productName.orEmpty(),
            brand = item.brand.orEmpty(),
            unitLabel = item.unitLabel.orEmpty().ifBlank { "unit" }
        )
    }
)

private fun com.emmanuelyator.mydistro.core.model.TripLocation.safeLocation(fallbackName: String) =
    com.emmanuelyator.mydistro.core.model.TripLocation(
        name = name.orEmpty().ifBlank { fallbackName },
        address = address.orEmpty().ifBlank { fallbackName },
        latitude = (latitude as Double?) ?: -1.2921,
        longitude = (longitude as Double?) ?: 36.8219
    )
