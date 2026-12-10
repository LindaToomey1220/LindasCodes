package com.lindatoomey.route_driver_api.model;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "vehicles")
public class Vehicle {

    @Id
    @NotBlank
    private String vehicleId;

    @NotBlank
    private String driverId;
}
