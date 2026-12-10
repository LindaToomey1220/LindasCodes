package com.lindatoomey.route_driver_api.service;

import com.lindatoomey.route_driver_api.model.Driver;

import java.util.Collection;
import java.util.List;

public interface DriverService {

    Driver createDriver(Driver driver);

    List<Driver> getDrivers();

    List<Driver> getDriversByIds(Collection<String> driverIds);

    boolean exists(String driverId);

    Driver updateDriver(String driverId, Driver driver);

    void deleteDriver(String driverId);
}
