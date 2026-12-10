package com.lindatoomey.route_driver_api.service.impl;

import com.lindatoomey.route_driver_api.model.Driver;
import com.lindatoomey.route_driver_api.repository.DriverRepository;
import com.lindatoomey.route_driver_api.repository.VehicleRepository;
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
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@ExtendWith(MockitoExtension.class)
class DriverServiceImplTest {

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private DriverServiceImpl driverService;

    @Test
    void createDriver_trimsNamesAndGeneratesId() {
        when(driverRepository.existsByFirstNameAndLastName("Mary", "Byrne")).thenReturn(false);
        when(driverRepository.insert(any(Driver.class))).thenAnswer(inv -> inv.getArgument(0));

        Driver created = driverService.createDriver(driver(null, "  Mary ", "Byrne  "));

        assertThat(created.getFirstName()).isEqualTo("Mary");
        assertThat(created.getLastName()).isEqualTo("Byrne");
        assertThat(created.getDriverId()).isNotBlank();
    }

    @Test
    void createDriver_existingName_isRejected() {
        when(driverRepository.existsByFirstNameAndLastName("Mary", "Byrne")).thenReturn(true);

        assertThatThrownBy(() -> driverService.createDriver(driver(null, "Mary", "Byrne")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(CONFLICT));

        verify(driverRepository, never()).insert(any(Driver.class));
    }

    @Test
    void createDriver_duplicateKeyFromMongo_isConflict() {
        // two requests racing past the exists check
        when(driverRepository.existsByFirstNameAndLastName("Mary", "Byrne")).thenReturn(false);
        when(driverRepository.insert(any(Driver.class))).thenThrow(new DuplicateKeyException("dup"));

        assertThatThrownBy(() -> driverService.createDriver(driver(null, "Mary", "Byrne")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Driver already exists");
    }

    @Test
    void getDrivers() {
        List<Driver> drivers = List.of(driver("D1", "Mary", "Byrne"));
        when(driverRepository.findAll()).thenReturn(drivers);

        assertThat(driverService.getDrivers()).isEqualTo(drivers);
    }

    @Test
    void getDriversByIds_passesIdsThrough() {
        Driver tom = driver("D2", "Tom", "Kelly");
        when(driverRepository.findAllById(Set.of("D2"))).thenReturn(List.of(tom));

        assertThat(driverService.getDriversByIds(Set.of("D2"))).containsExactly(tom);
    }

    @Test
    void exists() {
        when(driverRepository.existsById("D1")).thenReturn(true);
        when(driverRepository.existsById("D9")).thenReturn(false);

        assertThat(driverService.exists("D1")).isTrue();
        assertThat(driverService.exists("D9")).isFalse();
    }

    @Test
    void updateDriver_usesIdFromPathAndTrims() {
        when(driverRepository.existsById("D1")).thenReturn(true);
        when(driverRepository.nameTakenByAnotherDriver("Mary", "Walsh", "D1")).thenReturn(false);
        when(driverRepository.save(any(Driver.class))).thenAnswer(inv -> inv.getArgument(0));

        Driver updated = driverService.updateDriver("D1", driver("something-else", "Mary ", " Walsh"));

        assertThat(updated.getDriverId()).isEqualTo("D1");
        assertThat(updated.getLastName()).isEqualTo("Walsh");
    }

    @Test
    void updateDriver_notFound() {
        when(driverRepository.existsById("D9")).thenReturn(false);

        assertThatThrownBy(() -> driverService.updateDriver("D9", driver(null, "Mary", "Byrne")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(NOT_FOUND));
    }

    @Test
    void updateDriver_nameTakenBySomeoneElse() {
        when(driverRepository.existsById("D1")).thenReturn(true);
        when(driverRepository.nameTakenByAnotherDriver("Tom", "Kelly", "D1")).thenReturn(true);

        assertThatThrownBy(() -> driverService.updateDriver("D1", driver(null, "Tom", "Kelly")))
                .hasMessageContaining("Another driver already has this name");
        verify(driverRepository, never()).save(any(Driver.class));
    }

    @Test
    void updateDriver_duplicateKeyFromMongo_isConflict() {
        when(driverRepository.existsById("D1")).thenReturn(true);
        when(driverRepository.nameTakenByAnotherDriver("Tom", "Kelly", "D1")).thenReturn(false);
        when(driverRepository.save(any(Driver.class))).thenThrow(new DuplicateKeyException("dup"));

        assertThatThrownBy(() -> driverService.updateDriver("D1", driver(null, "Tom", "Kelly")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(CONFLICT));
    }

    @Test
    void deleteDriver() {
        when(driverRepository.existsById("D1")).thenReturn(true);
        when(vehicleRepository.existsByDriverId("D1")).thenReturn(false);

        driverService.deleteDriver("D1");

        verify(driverRepository).deleteById("D1");
    }

    @Test
    void deleteDriver_notFound() {
        when(driverRepository.existsById("D9")).thenReturn(false);

        assertThatThrownBy(() -> driverService.deleteDriver("D9"))
                .hasMessageContaining("Driver not found");
        verify(driverRepository, never()).deleteById(any());
    }

    @Test
    void deleteDriver_stillOnAVehicle() {
        when(driverRepository.existsById("D1")).thenReturn(true);
        when(vehicleRepository.existsByDriverId("D1")).thenReturn(true);

        assertThatThrownBy(() -> driverService.deleteDriver("D1"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("still assigned to a vehicle");
        verify(driverRepository, never()).deleteById(any());
    }

    private static Driver driver(String id, String first, String last) {
        Driver driver = new Driver();
        driver.setDriverId(id);
        driver.setFirstName(first);
        driver.setLastName(last);
        return driver;
    }
}
