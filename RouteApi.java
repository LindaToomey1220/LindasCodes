package com.lindatoomey.route_driver_api.api;

import com.lindatoomey.route_driver_api.model.Driver;
import com.lindatoomey.route_driver_api.model.Route;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.time.ZonedDateTime;
import java.util.List;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.util.MimeTypeUtils.APPLICATION_JSON_VALUE;

public interface RouteApi {

    @PostMapping(
            consumes = APPLICATION_JSON_VALUE,
            produces = APPLICATION_JSON_VALUE
    )
    @ResponseStatus(CREATED)
    Route createRoute(@Valid @RequestBody Route route);

    @GetMapping(produces = APPLICATION_JSON_VALUE)
    List<Route> getRoutes();

    @GetMapping(
            value = "/{routeId}/drivers",
            produces = APPLICATION_JSON_VALUE
    )
    List<Driver> getDriversForRoute(
            @PathVariable("routeId") String routeId,
            @RequestParam(name = "time", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime time);

    @PutMapping(
            value = "/{id}",
            consumes = APPLICATION_JSON_VALUE,
            produces = APPLICATION_JSON_VALUE
    )
    Route updateRoute(@PathVariable("id") String id, @Valid @RequestBody Route route);

    @DeleteMapping("/{id}")
    @ResponseStatus(NO_CONTENT)
    void deleteRoute(@PathVariable("id") String id);
}
