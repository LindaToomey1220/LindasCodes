package com.lindatoomey.route_driver_api.service;

import com.lindatoomey.route_driver_api.model.Driver;
import com.lindatoomey.route_driver_api.model.Route;

import java.time.ZonedDateTime;
import java.util.List;

public interface RouteService {

    Route createRoute(Route route);

    List<Route> getRoutes();

    List<Driver> getDriversForRoute(String routeId, ZonedDateTime time);

    Route updateRoute(String id, Route route);

    void deleteRoute(String id);
}
