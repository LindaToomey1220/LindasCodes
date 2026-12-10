package com.lindatoomey.route_driver_api.repository;

import com.lindatoomey.route_driver_api.model.Driver;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface DriverRepository extends MongoRepository<Driver, String> {

    boolean existsByFirstNameAndLastName(String firstName, String lastName);

    // Used when renaming: is the new name already used by a different driver?
    @Query(value = "{ 'firstName': ?0, 'lastName': ?1, '_id': { $ne: ?2 } }", exists = true)
    boolean nameTakenByAnotherDriver(String firstName, String lastName, String driverId);
}
