package com.lindatoomey.route_driver_api.controller;

import com.lindatoomey.route_driver_api.model.Vehicle;
import com.lindatoomey.route_driver_api.service.VehicleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VehicleController.class)
class VehicleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VehicleService vehicleService;

    @Test
    void createVehicle() throws Exception {
        when(vehicleService.createVehicle(any())).thenReturn(vehicle("V1", "D1"));

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\": \"V1\", \"driverId\": \"D1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vehicleId").value("V1"))
                .andExpect(jsonPath("$.driverId").value("D1"));
    }

    @Test
    void createVehicle_missingDriverId() throws Exception {
        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\": \"V1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.driverId").exists());

        verifyNoInteractions(vehicleService);
    }

    @Test
    void createVehicle_unknownDriver() throws Exception {
        when(vehicleService.createVehicle(any())).thenThrow(new ResponseStatusException(BAD_REQUEST, "Driver not found"));

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\": \"V1\", \"driverId\": \"nope\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Driver not found"))
                .andExpect(jsonPath("$.path").value("/api/vehicles"));
    }

    @Test
    void getVehicles() throws Exception {
        when(vehicleService.getVehicles()).thenReturn(List.of(vehicle("V1", "D1")));

        mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].vehicleId").value("V1"));
    }

    @Test
    void createVehicle_missingVehicleId() throws Exception {
        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"driverId\": \"D1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.vehicleId").exists());
    }

    @Test
    void updateVehicle() throws Exception {
        when(vehicleService.updateVehicle(eq("V1"), any())).thenReturn(vehicle("V1", "D2"));

        mockMvc.perform(put("/api/vehicles/V1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\": \"V1\", \"driverId\": \"D2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value("V1"))
                .andExpect(jsonPath("$.driverId").value("D2"));
    }

    @Test
    void updateVehicle_emptyBody() throws Exception {
        mockMvc.perform(put("/api/vehicles/V1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.vehicleId").exists())
                .andExpect(jsonPath("$.fieldErrors.driverId").exists());

        verifyNoInteractions(vehicleService);
    }

    @Test
    void deleteVehicle() throws Exception {
        mockMvc.perform(delete("/api/vehicles/V1"))
                .andExpect(status().isNoContent());

        verify(vehicleService).deleteVehicle("V1");
    }

    @Test
    void deleteVehicle_inUse() throws Exception {
        doThrow(new ResponseStatusException(CONFLICT, "Vehicle is still assigned to a route"))
                .when(vehicleService).deleteVehicle("V1");

        mockMvc.perform(delete("/api/vehicles/V1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Vehicle is still assigned to a route"));
    }

    private static Vehicle vehicle(String vehicleId, String driverId) {
        Vehicle vehicle = new Vehicle();
        vehicle.setVehicleId(vehicleId);
        vehicle.setDriverId(driverId);
        return vehicle;
    }
}
