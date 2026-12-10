package com.lindatoomey.route_driver_api.service.impl;

import com.lindatoomey.route_driver_api.model.Driver;
import com.lindatoomey.route_driver_api.repository.DriverRepository;
import com.lindatoomey.route_driver_api.repository.VehicleRepository;
import com.lindatoomey.route_driver_api.service.DriverService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriverServiceImpl implements DriverService {

    private final DriverRepository driverRepository;

    // Read-only, to check a driver isn't in use before deleting. Using VehicleService here would be circular.
    private final VehicleRepository vehicleRepository;

    @Override
    public Driver createDriver(Driver driver) {
        String firstName = driver.getFirstName().trim();
        String lastName = driver.getLastName().trim();

        if (driverRepository.existsByFirstNameAndLastName(firstName, lastName)) {
            throw new ResponseStatusException(CONFLICT, "Driver already exists");
        }

        driver.setDriverId(UUID.randomUUID().toString());
        driver.setFirstName(firstName);
        driver.setLastName(lastName);

        try {
            return driverRepository.insert(driver);
        } catch (DuplicateKeyException e) {
            // Unique index caught a concurrent create of the same driver
            throw new ResponseStatusException(CONFLICT, "Driver already exists");
        }
    }

    @Override
    public List<Driver> getDrivers() {
        return driverRepository.findAll();
    }

    @Override
    public List<Driver> getDriversByIds(Collection<String> driverIds) {
        return driverRepository.findAllById(driverIds);
    }

    @Override
    public boolean exists(String driverId) {
        return driverRepository.existsById(driverId);
    }

    @Override
    public Driver updateDriver(String driverId, Driver driver) {
        if (!driverRepository.existsById(driverId)) {
            throw new ResponseStatusException(NOT_FOUND, "Driver not found");
        }

        String firstName = driver.getFirstName().trim();
        String lastName = driver.getLastName().trim();

        if (driverRepository.nameTakenByAnotherDriver(firstName, lastName, driverId)) {
            throw new ResponseStatusException(CONFLICT, "Another driver already has this name");
        }

        driver.setDriverId(driverId);
        driver.setFirstName(firstName);
        driver.setLastName(lastName);

        try {
            return driverRepository.save(driver);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(CONFLICT, "Another driver already has this name");
        }
    }

    @Override
    public void deleteDriver(String driverId) {
        if (!driverRepository.existsById(driverId)) {
            throw new ResponseStatusException(NOT_FOUND, "Driver not found");
        }

        if (vehicleRepository.existsByDriverId(driverId)) {
            throw new ResponseStatusException(CONFLICT, "Driver is still assigned to a vehicle");
        }

        driverRepository.deleteById(driverId);
    }
}
