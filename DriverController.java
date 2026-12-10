package com.lindatoomey.route_driver_api.controller;

import com.lindatoomey.route_driver_api.api.DriverApi;
import com.lindatoomey.route_driver_api.model.Driver;
import com.lindatoomey.route_driver_api.service.DriverService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/drivers")
@RequiredArgsConstructor
public class DriverController implements DriverApi {

    private final DriverService driverService;

    @Override
    public Driver createDriver(final Driver driver) {

        log.debug("Sending createDriver request");

        final Driver createdDriver = driverService.createDriver(driver);

        log.info("createDriver created driverId: {}", createdDriver.getDriverId());

        return createdDriver;
    }

    @Override
    public List<Driver> getDrivers() {

        final List<Driver> drivers = driverService.getDrivers();

        log.info("getDrivers returned {} driver(s)", drivers.size());

        return drivers;
    }

    @Override
    public Driver updateDriver(final String driverId, final Driver driver) {

        log.debug("Sending updateDriver request with driverId: {}", driverId);

        final Driver updatedDriver = driverService.updateDriver(driverId, driver);

        log.info("updateDriver updated driverId: {}", driverId);

        return updatedDriver;
    }

    @Override
    public void deleteDriver(final String driverId) {

        log.debug("Sending deleteDriver request with driverId: {}", driverId);

        driverService.deleteDriver(driverId);

        log.info("deleteDriver deleted driverId: {}", driverId);
    }
}
