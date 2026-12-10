package com.lindatoomey.route_driver_api.controller;

import com.lindatoomey.route_driver_api.api.RouteApi;
import com.lindatoomey.route_driver_api.model.Driver;
import com.lindatoomey.route_driver_api.model.Route;
import com.lindatoomey.route_driver_api.service.RouteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZonedDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class RouteController implements RouteApi {

    private final RouteService routeService;

    @Override
    public Route createRoute(final Route route) {

        log.debug("Sending createRoute request with routeId: {} and vehicleId: {}", route.getRouteId(), route.getVehicleId());

        final Route createdRoute = routeService.createRoute(route);

        log.info("createRoute created id: {} for routeId: {}", createdRoute.getId(), createdRoute.getRouteId());

        return createdRoute;
    }

    @Override
    public List<Route> getRoutes() {

        final List<Route> routes = routeService.getRoutes();

        log.info("getRoutes returned {} route(s)", routes.size());

        return routes;
    }

    @Override
    public List<Driver> getDriversForRoute(final String routeId, final ZonedDateTime time) {

        log.debug("Sending getDriversForRoute request with routeId: {} and time: {}", routeId, time);

        final List<Driver> drivers = routeService.getDriversForRoute(routeId, time);

        log.info("getDriversForRoute returned {} driver(s) for routeId: {}", drivers.size(), routeId);

        return drivers;
    }

    @Override
    public Route updateRoute(final String id, final Route route) {

        log.debug("Sending updateRoute request with id: {}", id);

        final Route updatedRoute = routeService.updateRoute(id, route);

        log.info("updateRoute updated id: {} for routeId: {}", id, updatedRoute.getRouteId());

        return updatedRoute;
    }

    @Override
    public void deleteRoute(final String id) {

        log.debug("Sending deleteRoute request with id: {}", id);

        routeService.deleteRoute(id);

        log.info("deleteRoute deleted id: {}", id);
    }
}
