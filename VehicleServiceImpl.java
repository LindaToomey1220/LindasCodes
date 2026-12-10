package com.lindatoomey.route_driver_api.service.impl;

import com.lindatoomey.route_driver_api.model.Vehicle;
import com.lindatoomey.route_driver_api.repository.RouteRepository;
import com.lindatoomey.route_driver_api.repository.VehicleRepository;
import com.lindatoomey.route_driver_api.service.DriverService;
import com.lindatoomey.route_driver_api.service.VehicleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.List;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleServiceImpl implements VehicleService {

    private final VehicleRepository vehicleRepository;
    private final DriverService driverService;

    // Read-only, to check a vehicle isn't in use before deleting. Using RouteService here would be circular.
    private final RouteRepository routeRepository;

    @Override
    public Vehicle createVehicle(Vehicle vehicle) {
        if (!driverService.exists(vehicle.getDriverId())) {
            throw new ResponseStatusException(BAD_REQUEST, "Driver not found");
        }

        if (vehicleRepository.existsById(vehicle.getVehicleId())) {
            throw new ResponseStatusException(CONFLICT, "Vehicle already exists");
        }

        try {
            return vehicleRepository.insert(vehicle);
        } catch (DuplicateKeyException e) {
            // vehicleId is the _id, so a concurrent create of the same vehicle fails here
            throw new ResponseStatusException(CONFLICT, "Vehicle already exists");
        }
    }

    @Override
    public List<Vehicle> getVehicles() {
        return vehicleRepository.findAll();
    }

    @Override
    public List<Vehicle> getVehiclesByIds(Collection<String> vehicleIds) {
        return vehicleRepository.findAllById(vehicleIds);
    }

    @Override
    public boolean exists(String vehicleId) {
        return vehicleRepository.existsById(vehicleId);
    }

    @Override
    public Vehicle updateVehicle(String vehicleId, Vehicle vehicle) {
        // vehicleId is the _id, so it can't be changed by an update
        if (!vehicleId.equals(vehicle.getVehicleId())) {
            throw new ResponseStatusException(BAD_REQUEST, "vehicleId in the body doesn't match the URL");
        }

        if (!vehicleRepository.existsById(vehicleId)) {
            throw new ResponseStatusException(NOT_FOUND, "Vehicle not found");
        }

        if (!driverService.exists(vehicle.getDriverId())) {
            throw new ResponseStatusException(BAD_REQUEST, "Driver not found");
        }

        return vehicleRepository.save(vehicle);
    }

    @Override
    public void deleteVehicle(String vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new ResponseStatusException(NOT_FOUND, "Vehicle not found");
        }

        if (routeRepository.existsByVehicleId(vehicleId)) {
            throw new ResponseStatusException(CONFLICT, "Vehicle is still assigned to a route");
        }

        vehicleRepository.deleteById(vehicleId);
    }
}
