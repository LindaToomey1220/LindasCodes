package com.lindatoomey.route_driver_api.service;

import com.lindatoomey.route_driver_api.model.Vehicle;

import java.util.Collection;
import java.util.List;

public interface VehicleService {

    Vehicle createVehicle(Vehicle vehicle);

    List<Vehicle> getVehicles();

    List<Vehicle> getVehiclesByIds(Collection<String> vehicleIds);

    boolean exists(String vehicleId);

    Vehicle updateVehicle(String vehicleId, Vehicle vehicle);

    void deleteVehicle(String vehicleId);
}
