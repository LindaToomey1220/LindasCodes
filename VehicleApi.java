package com.lindatoomey.route_driver_api.api;

import com.lindatoomey.route_driver_api.model.Vehicle;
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

public interface VehicleApi {

    @PostMapping(
            consumes = APPLICATION_JSON_VALUE,
            produces = APPLICATION_JSON_VALUE
    )
    @ResponseStatus(CREATED)
    Vehicle createVehicle(@Valid @RequestBody Vehicle vehicle);

    @GetMapping(produces = APPLICATION_JSON_VALUE)
    List<Vehicle> getVehicles();

    @PutMapping(
            value = "/{vehicleId}",
            consumes = APPLICATION_JSON_VALUE,
            produces = APPLICATION_JSON_VALUE
    )
    Vehicle updateVehicle(@PathVariable("vehicleId") String vehicleId, @Valid @RequestBody Vehicle vehicle);

    @DeleteMapping("/{vehicleId}")
    @ResponseStatus(NO_CONTENT)
    void deleteVehicle(@PathVariable("vehicleId") String vehicleId);
}
