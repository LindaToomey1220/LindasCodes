package com.lindatoomey.route_driver_api.controller;

import com.lindatoomey.route_driver_api.api.VehicleApi;
import com.lindatoomey.route_driver_api.model.Vehicle;
import com.lindatoomey.route_driver_api.service.VehicleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleController implements VehicleApi {

    private final VehicleService vehicleService;

    @Override
    public Vehicle createVehicle(final Vehicle vehicle) {

        log.debug("Sending createVehicle request with vehicleId: {}", vehicle.getVehicleId());

        final Vehicle createdVehicle = vehicleService.createVehicle(vehicle);

        log.info("createVehicle created vehicleId: {}", createdVehicle.getVehicleId());

        return createdVehicle;
    }

    @Override
    public List<Vehicle> getVehicles() {

        final List<Vehicle> vehicles = vehicleService.getVehicles();

        log.info("getVehicles returned {} vehicle(s)", vehicles.size());

        return vehicles;
    }

    @Override
    public Vehicle updateVehicle(final String vehicleId, final Vehicle vehicle) {

        log.debug("Sending updateVehicle request with vehicleId: {}", vehicleId);

        final Vehicle updatedVehicle = vehicleService.updateVehicle(vehicleId, vehicle);

        log.info("updateVehicle updated vehicleId: {}", vehicleId);

        return updatedVehicle;
    }

    @Override
    public void deleteVehicle(final String vehicleId) {

        log.debug("Sending deleteVehicle request with vehicleId: {}", vehicleId);

        vehicleService.deleteVehicle(vehicleId);

        log.info("deleteVehicle deleted vehicleId: {}", vehicleId);
    }
}
