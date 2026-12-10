package com.lindatoomey.route_driver_api.service.impl;

import com.lindatoomey.route_driver_api.model.Driver;
import com.lindatoomey.route_driver_api.model.Route;
import com.lindatoomey.route_driver_api.model.Vehicle;
import com.lindatoomey.route_driver_api.repository.RouteRepository;
import com.lindatoomey.route_driver_api.service.DriverService;
import com.lindatoomey.route_driver_api.service.RouteService;
import com.lindatoomey.route_driver_api.service.VehicleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Slf4j
@Service
@RequiredArgsConstructor
public class RouteServiceImpl implements RouteService {

    private final RouteRepository routeRepository;
    private final VehicleService vehicleService;
    private final DriverService driverService;

    @Override
    public Route createRoute(Route route) {
        validateSlot(route, null);

        route.setId(UUID.randomUUID().toString());

        return routeRepository.insert(route);
    }

    @Override
    public Route updateRoute(String id, Route route) {
        if (!routeRepository.existsById(id)) {
            throw new ResponseStatusException(NOT_FOUND, "Route not found");
        }

        validateSlot(route, id);

        route.setId(id);

        return routeRepository.save(route);
    }

    @Override
    public void deleteRoute(String id) {
        if (!routeRepository.existsById(id)) {
            throw new ResponseStatusException(NOT_FOUND, "Route not found");
        }

        routeRepository.deleteById(id);
    }

    // existingId is the slot being updated, so it doesn't count as overlapping itself; null on create
    private void validateSlot(Route route, String existingId) {
        Instant startTime = route.getStartTime();
        Instant endTime = route.getEndTime();

        if (!startTime.isBefore(endTime)) {
            throw new ResponseStatusException(BAD_REQUEST, "startTime must be before endTime");
        }

        if (!vehicleService.exists(route.getVehicleId())) {
            throw new ResponseStatusException(BAD_REQUEST, "Vehicle not found");
        }

        if (routeRepository.overlapsOnRoute(route.getRouteId(), startTime, endTime, existingId)) {
            throw new ResponseStatusException(CONFLICT, "Route already has a vehicle assigned in this time window");
        }

        if (routeRepository.overlapsForVehicle(route.getVehicleId(), startTime, endTime, existingId)) {
            throw new ResponseStatusException(CONFLICT, "Vehicle is already assigned to a route in this time window");
        }
    }

    @Override
    public List<Route> getRoutes() {
        return routeRepository.findAll();
    }

    @Override
    public List<Driver> getDriversForRoute(String routeId, ZonedDateTime time) {
        List<Route> routes;
        if (time == null) {
            // Get all drivers who have been assigned
            routes = routeRepository.findByRouteId(routeId);
        } else {
            // Get the driver assigned to this route at this specific time
            routes = routeRepository.findActiveAt(routeId, time.toInstant());
        }

        Set<String> vehicleIds = routes.stream()
                .map(Route::getVehicleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<String> driverIds = vehicleService.getVehiclesByIds(vehicleIds).stream()
                .map(Vehicle::getDriverId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return driverService.getDriversByIds(driverIds);
    }
}
