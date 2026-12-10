package com.lindatoomey.route_driver_api.api;

import com.lindatoomey.route_driver_api.model.Driver;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.List;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.util.MimeTypeUtils.APPLICATION_JSON_VALUE;

public interface DriverApi {

    @PostMapping(
            consumes = APPLICATION_JSON_VALUE,
            produces = APPLICATION_JSON_VALUE
    )
    @ResponseStatus(CREATED)
    Driver createDriver(@Valid @RequestBody Driver driver);

    @GetMapping(produces = APPLICATION_JSON_VALUE)
    List<Driver> getDrivers();

    @PutMapping(
            value = "/{driverId}",
            consumes = APPLICATION_JSON_VALUE,
            produces = APPLICATION_JSON_VALUE
    )
    Driver updateDriver(@PathVariable("driverId") String driverId, @Valid @RequestBody Driver driver);

    @DeleteMapping("/{driverId}")
    @ResponseStatus(NO_CONTENT)
    void deleteDriver(@PathVariable("driverId") String driverId);
}
