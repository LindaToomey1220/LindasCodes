package com.lindatoomey.route_driver_api.service.impl;

import com.lindatoomey.route_driver_api.model.Vehicle;
import com.lindatoomey.route_driver_api.repository.RouteRepository;
import com.lindatoomey.route_driver_api.repository.VehicleRepository;
import com.lindatoomey.route_driver_api.service.DriverService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@ExtendWith(MockitoExtension.class)
class VehicleServiceImplTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private DriverService driverService;

    @Mock
    private RouteRepository routeRepository;

    @InjectMocks
    private VehicleServiceImpl vehicleService;

    @Test
    void createVehicle_savesWhenDriverExists() {
        Vehicle v1 = vehicle("V1", "D1");
        when(driverService.exists("D1")).thenReturn(true);
        when(vehicleRepository.existsById("V1")).thenReturn(false);
        when(vehicleRepository.insert(v1)).thenReturn(v1);

        assertThat(vehicleService.createVehicle(v1)).isSameAs(v1);
    }

    @Test
    void createVehicle_unknownDriver() {
        when(driverService.exists("D9")).thenReturn(false);

        assertThatThrownBy(() -> vehicleService.createVehicle(vehicle("V1", "D9")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(BAD_REQUEST));

        verifyNoInteractions(vehicleRepository);
    }

    @Test
    void createVehicle_alreadyExists() {
        when(driverService.exists("D1")).thenReturn(true);
        when(vehicleRepository.existsById("V1")).thenReturn(true);

        assertThatThrownBy(() -> vehicleService.createVehicle(vehicle("V1", "D1")))
                .hasMessageContaining("Vehicle already exists");
        verify(vehicleRepository, never()).insert(any(Vehicle.class));
    }

    @Test
    void createVehicle_duplicateKeyFromMongo_isConflict() {
        Vehicle v1 = vehicle("V1", "D1");
        when(driverService.exists("D1")).thenReturn(true);
        when(vehicleRepository.existsById("V1")).thenReturn(false);
        when(vehicleRepository.insert(v1)).thenThrow(new DuplicateKeyException("dup"));

        assertThatThrownBy(() -> vehicleService.createVehicle(v1))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Vehicle already exists");
    }

    @Test
    void getVehicles() {
        List<Vehicle> vehicles = List.of(vehicle("V1", "D1"), vehicle("V2", "D1"));
        when(vehicleRepository.findAll()).thenReturn(vehicles);

        assertThat(vehicleService.getVehicles()).hasSize(2).isEqualTo(vehicles);
    }

    @Test
    void getVehiclesByIds_and_exists() {
        Vehicle v1 = vehicle("V1", "D1");
        when(vehicleRepository.findAllById(Set.of("V1"))).thenReturn(List.of(v1));
        when(vehicleRepository.existsById("V1")).thenReturn(true);

        assertThat(vehicleService.getVehiclesByIds(Set.of("V1"))).containsExactly(v1);
        assertThat(vehicleService.exists("V1")).isTrue();
    }

    @Test
    void updateVehicle_reassignsDriver() {
        when(vehicleRepository.existsById("V1")).thenReturn(true);
        when(driverService.exists("D2")).thenReturn(true);
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

        Vehicle updated = vehicleService.updateVehicle("V1", vehicle("V1", "D2"));

        assertThat(updated.getVehicleId()).isEqualTo("V1");
        assertThat(updated.getDriverId()).isEqualTo("D2");
    }

    @Test
    void updateVehicle_cantChangeTheVehicleId() {
        assertThatThrownBy(() -> vehicleService.updateVehicle("V1", vehicle("V2", "D1")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("doesn't match the URL")
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(BAD_REQUEST));
        verifyNoInteractions(vehicleRepository);
    }

    @Test
    void updateVehicle_notFound() {
        when(vehicleRepository.existsById("V9")).thenReturn(false);

        assertThatThrownBy(() -> vehicleService.updateVehicle("V9", vehicle("V9", "D1")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(NOT_FOUND));
        verifyNoInteractions(driverService);
    }

    @Test
    void updateVehicle_unknownDriver() {
        when(vehicleRepository.existsById("V1")).thenReturn(true);
        when(driverService.exists("D9")).thenReturn(false);

        assertThatThrownBy(() -> vehicleService.updateVehicle("V1", vehicle("V1", "D9")))
                .hasMessageContaining("Driver not found");
        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    void deleteVehicle() {
        when(vehicleRepository.existsById("V1")).thenReturn(true);
        when(routeRepository.existsByVehicleId("V1")).thenReturn(false);

        vehicleService.deleteVehicle("V1");

        verify(vehicleRepository).deleteById("V1");
    }

    @Test
    void deleteVehicle_notFound() {
        when(vehicleRepository.existsById("V9")).thenReturn(false);

        assertThatThrownBy(() -> vehicleService.deleteVehicle("V9"))
                .hasMessageContaining("Vehicle not found");
        verifyNoInteractions(routeRepository);
    }

    @Test
    void deleteVehicle_stillOnARoute() {
        when(vehicleRepository.existsById("V1")).thenReturn(true);
        when(routeRepository.existsByVehicleId("V1")).thenReturn(true);

        assertThatThrownBy(() -> vehicleService.deleteVehicle("V1"))
                .hasMessageContaining("still assigned to a route");
        verify(vehicleRepository, never()).deleteById(any());
    }

    private static Vehicle vehicle(String vehicleId, String driverId) {
        Vehicle vehicle = new Vehicle();
        vehicle.setVehicleId(vehicleId);
        vehicle.setDriverId(driverId);
        return vehicle;
    }
}
