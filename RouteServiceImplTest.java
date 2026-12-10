package com.lindatoomey.route_driver_api.service.impl;

import com.lindatoomey.route_driver_api.model.Driver;
import com.lindatoomey.route_driver_api.model.Route;
import com.lindatoomey.route_driver_api.model.Vehicle;
import com.lindatoomey.route_driver_api.repository.RouteRepository;
import com.lindatoomey.route_driver_api.service.DriverService;
import com.lindatoomey.route_driver_api.service.VehicleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RouteServiceImplTest {

    private static final Instant EIGHT_AM = Instant.parse("2026-10-29T08:00:00Z");
    private static final Instant NOON = Instant.parse("2026-10-29T12:00:00Z");

    @Mock
    private RouteRepository routeRepository;

    @Mock
    private VehicleService vehicleService;

    @Mock
    private DriverService driverService;

    @InjectMocks
    private RouteServiceImpl routeService;

    @Test
    void createRoute_happyPath() {
        Route slot = route("R100", "V1", EIGHT_AM, NOON);
        slot.setId("caller-supplied");
        when(vehicleService.exists("V1")).thenReturn(true);
        when(routeRepository.overlapsOnRoute("R100", EIGHT_AM, NOON, null)).thenReturn(false);
        when(routeRepository.overlapsForVehicle("V1", EIGHT_AM, NOON, null)).thenReturn(false);
        when(routeRepository.insert(any(Route.class))).thenAnswer(inv -> inv.getArgument(0));

        routeService.createRoute(slot);

        ArgumentCaptor<Route> saved = ArgumentCaptor.forClass(Route.class);
        verify(routeRepository).insert(saved.capture());
        assertThat(saved.getValue().getId()).isNotEqualTo("caller-supplied").isNotBlank();
    }

    @Test
    void createRoute_endBeforeStart() {
        assertThatThrownBy(() -> routeService.createRoute(route("R100", "V1", NOON, EIGHT_AM)))
                .hasMessageContaining("startTime must be before endTime");
    }

    @Test
    void createRoute_zeroLengthSlotIsRejectedToo() {
        assertThatThrownBy(() -> routeService.createRoute(route("R100", "V1", NOON, NOON)))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void createRoute_unknownVehicle() {
        when(vehicleService.exists("V9")).thenReturn(false);

        assertThatThrownBy(() -> routeService.createRoute(route("R100", "V9", EIGHT_AM, NOON)))
                .hasMessageContaining("Vehicle not found");
    }

    @Test
    void createRoute_overlapsAnotherSlotOnSameRoute() {
        when(vehicleService.exists("V1")).thenReturn(true);
        when(routeRepository.overlapsOnRoute("R100", EIGHT_AM, NOON, null)).thenReturn(true);

        assertThatThrownBy(() -> routeService.createRoute(route("R100", "V1", EIGHT_AM, NOON)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Route already has a vehicle");
    }

    @Test
    void createRoute_vehicleBusyOnAnotherRoute() {
        when(vehicleService.exists("V1")).thenReturn(true);
        when(routeRepository.overlapsOnRoute("R200", EIGHT_AM, NOON, null)).thenReturn(false);
        when(routeRepository.overlapsForVehicle("V1", EIGHT_AM, NOON, null)).thenReturn(true);

        assertThatThrownBy(() -> routeService.createRoute(route("R200", "V1", EIGHT_AM, NOON)))
                .hasMessageContaining("Vehicle is already assigned");
        verify(routeRepository, never()).insert(any(Route.class));
    }

    @Test
    void getRoutes() {
        List<Route> routes = List.of(route("R100", "V1", EIGHT_AM, NOON));
        when(routeRepository.findAll()).thenReturn(routes);

        assertThat(routeService.getRoutes()).isEqualTo(routes);
    }

    @Test
    void getDriversForRoute_noTime_returnsEveryDriverOnTheRoute() {
        when(routeRepository.findByRouteId("R100"))
                .thenReturn(List.of(route("R100", "V1", EIGHT_AM, NOON), route("R100", "V2", NOON, NOON.plusSeconds(3600))));
        when(vehicleService.getVehiclesByIds(Set.of("V1", "V2")))
                .thenReturn(List.of(vehicle("V1", "D1"), vehicle("V2", "D2")));
        List<Driver> drivers = List.of(driver("D1", "Mary", "Byrne"), driver("D2", "Tom", "Kelly"));
        when(driverService.getDriversByIds(Set.of("D1", "D2"))).thenReturn(drivers);

        assertThat(routeService.getDriversForRoute("R100", null)).isEqualTo(drivers);
    }

    @Test
    void getDriversForRoute_withTime_onlyLooksAtSlotsActiveThen() {
        ZonedDateTime nineAm = ZonedDateTime.parse("2026-10-29T09:00:00Z");
        when(routeRepository.findActiveAt("R100", nineAm.toInstant()))
                .thenReturn(List.of(route("R100", "V1", EIGHT_AM, NOON)));
        when(vehicleService.getVehiclesByIds(Set.of("V1"))).thenReturn(List.of(vehicle("V1", "D1")));
        Driver mary = driver("D1", "Mary", "Byrne");
        when(driverService.getDriversByIds(Set.of("D1"))).thenReturn(List.of(mary));

        assertThat(routeService.getDriversForRoute("R100", nineAm)).containsExactly(mary);
        verify(routeRepository, never()).findByRouteId(any());
    }

    @Test
    void getDriversForRoute_skipsMissingVehicleAndDriverIds() {
        when(routeRepository.findByRouteId("R100"))
                .thenReturn(List.of(route("R100", null, EIGHT_AM, NOON), route("R100", "V1", NOON, NOON.plusSeconds(60))));
        when(vehicleService.getVehiclesByIds(Set.of("V1"))).thenReturn(List.of(vehicle("V1", null)));
        when(driverService.getDriversByIds(Set.of())).thenReturn(List.of());

        assertThat(routeService.getDriversForRoute("R100", null)).isEmpty();
    }

    @Test
    void updateRoute_extendingASlotDoesNotClashWithItself() {
        Instant onePm = NOON.plusSeconds(3600);
        when(routeRepository.existsById("slot-1")).thenReturn(true);
        when(vehicleService.exists("V1")).thenReturn(true);
        when(routeRepository.overlapsOnRoute("R100", EIGHT_AM, onePm, "slot-1")).thenReturn(false);
        when(routeRepository.overlapsForVehicle("V1", EIGHT_AM, onePm, "slot-1")).thenReturn(false);
        when(routeRepository.save(any(Route.class))).thenAnswer(inv -> inv.getArgument(0));

        Route updated = routeService.updateRoute("slot-1", route("R100", "V1", EIGHT_AM, onePm));

        assertThat(updated.getId()).isEqualTo("slot-1");
        assertThat(updated.getEndTime()).isEqualTo(onePm);
        // the slot's own id is passed in so the query leaves it out
        verify(routeRepository).overlapsOnRoute("R100", EIGHT_AM, onePm, "slot-1");
    }

    @Test
    void updateRoute_notFound() {
        when(routeRepository.existsById("slot-9")).thenReturn(false);

        assertThatThrownBy(() -> routeService.updateRoute("slot-9", route("R100", "V1", EIGHT_AM, NOON)))
                .hasMessageContaining("Route not found");
        verifyNoInteractions(vehicleService);
    }

    @Test
    void updateRoute_clashesWithAnotherSlotOnTheRoute() {
        when(routeRepository.existsById("slot-1")).thenReturn(true);
        when(vehicleService.exists("V1")).thenReturn(true);
        when(routeRepository.overlapsOnRoute("R100", EIGHT_AM, NOON, "slot-1")).thenReturn(true);

        assertThatThrownBy(() -> routeService.updateRoute("slot-1", route("R100", "V1", EIGHT_AM, NOON)))
                .hasMessageContaining("Route already has a vehicle");
        verify(routeRepository, never()).save(any(Route.class));
    }

    @Test
    void updateRoute_vehicleBusyElsewhere() {
        when(routeRepository.existsById("slot-1")).thenReturn(true);
        when(vehicleService.exists("V1")).thenReturn(true);
        when(routeRepository.overlapsOnRoute("R100", EIGHT_AM, NOON, "slot-1")).thenReturn(false);
        when(routeRepository.overlapsForVehicle("V1", EIGHT_AM, NOON, "slot-1")).thenReturn(true);

        assertThatThrownBy(() -> routeService.updateRoute("slot-1", route("R100", "V1", EIGHT_AM, NOON)))
                .hasMessageContaining("Vehicle is already assigned");
    }

    @Test
    void deleteRoute() {
        when(routeRepository.existsById("slot-1")).thenReturn(true);

        routeService.deleteRoute("slot-1");

        verify(routeRepository).deleteById("slot-1");
    }

    @Test
    void deleteRoute_notFound() {
        when(routeRepository.existsById("slot-9")).thenReturn(false);

        assertThatThrownBy(() -> routeService.deleteRoute("slot-9"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Route not found");
        verify(routeRepository, never()).deleteById(any());
    }

    private static Driver driver(String id, String first, String last) {
        Driver driver = new Driver();
        driver.setDriverId(id);
        driver.setFirstName(first);
        driver.setLastName(last);
        return driver;
    }

    private static Vehicle vehicle(String vehicleId, String driverId) {
        Vehicle vehicle = new Vehicle();
        vehicle.setVehicleId(vehicleId);
        vehicle.setDriverId(driverId);
        return vehicle;
    }

    private static Route route(String routeId, String vehicleId, Instant start, Instant end) {
        Route route = new Route();
        route.setRouteId(routeId);
        route.setVehicleId(vehicleId);
        route.setStartTime(start);
        route.setEndTime(end);
        return route;
    }
}
