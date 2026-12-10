package com.lindatoomey.route_driver_api.repository;

import com.lindatoomey.route_driver_api.model.Vehicle;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VehicleRepository extends MongoRepository<Vehicle, String> {

    boolean existsByDriverId(String driverId);
}
