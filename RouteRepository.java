package com.lindatoomey.route_driver_api.repository;

import com.lindatoomey.route_driver_api.model.Route;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface RouteRepository extends MongoRepository<Route, String> {

    List<Route> findByRouteId(String routeId);

    boolean existsByVehicleId(String vehicleId);

    // Slots on the route that are running at the given time: startTime <= time < endTime
    @Query("{ 'routeId': ?0, 'startTime': { $lte: ?1 }, 'endTime': { $gt: ?1 } }")
    List<Route> findActiveAt(String routeId, Instant time);

    // Overlap = starts before the new slot ends and ends after it starts.
    // excludeId skips the slot being updated (null on create).
    @Query(value = "{ 'routeId': ?0, 'startTime': { $lt: ?2 }, 'endTime': { $gt: ?1 }, '_id': { $ne: ?3 } }",
            exists = true)
    boolean overlapsOnRoute(String routeId, Instant startTime, Instant endTime, String excludeId);

    @Query(value = "{ 'vehicleId': ?0, 'startTime': { $lt: ?2 }, 'endTime': { $gt: ?1 }, '_id': { $ne: ?3 } }",
            exists = true)
    boolean overlapsForVehicle(String vehicleId, Instant startTime, Instant endTime, String excludeId);
}
