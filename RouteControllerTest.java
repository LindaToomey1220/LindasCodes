package com.lindatoomey.route_driver_api.controller;

import com.lindatoomey.route_driver_api.model.Driver;
import com.lindatoomey.route_driver_api.model.Route;
import com.lindatoomey.route_driver_api.service.RouteService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RouteController.class)
class RouteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RouteService routeService;

    @Test
    void createRoute() throws Exception {
        when(routeService.createRoute(any())).thenReturn(route("slot-1", "R100", "V1"));

        mockMvc.perform(post("/api/routes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "ignored",
                                  "routeId": "R100",
                                  "vehicleId": "V1",
                                  "startTime": "2026-10-29T08:00:00Z",
                                  "endTime": "2026-10-29T12:00:00Z"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("slot-1"))
                .andExpect(jsonPath("$.routeId").value("R100"));

        ArgumentCaptor<Route> sent = ArgumentCaptor.forClass(Route.class);
        verify(routeService).createRoute(sent.capture());
        assertThat(sent.getValue().getId()).isNull();
        assertThat(sent.getValue().getStartTime()).isEqualTo(Instant.parse("2026-10-29T08:00:00Z"));
    }

    @Test
    void createRoute_missingTimes() throws Exception {
        mockMvc.perform(post("/api/routes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"routeId\": \"R100\", \"vehicleId\": \"V1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.startTime").exists())
                .andExpect(jsonPath("$.fieldErrors.endTime").exists());
    }

    @Test
    void getRoutes() throws Exception {
        when(routeService.getRoutes()).thenReturn(List.of(route("slot-1", "R100", "V1")));

        mockMvc.perform(get("/api/routes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("slot-1"));
    }

    @Test
    void getDriversForRoute_withoutTime() throws Exception {
        when(routeService.getDriversForRoute(eq("R100"), isNull()))
                .thenReturn(List.of(driver("D1", "Mary", "Byrne")));

        mockMvc.perform(get("/api/routes/R100/drivers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].driverId").value("D1"))
                .andExpect(jsonPath("$[0].lastName").value("Byrne"));
    }

    @Test
    void getDriversForRoute_parsesTimeParam() throws Exception {
        when(routeService.getDriversForRoute(eq("R100"), any())).thenReturn(List.of());

        mockMvc.perform(get("/api/routes/R100/drivers").param("time", "2026-10-29T09:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        ArgumentCaptor<ZonedDateTime> time = ArgumentCaptor.forClass(ZonedDateTime.class);
        verify(routeService).getDriversForRoute(eq("R100"), time.capture());
        assertThat(time.getValue().toInstant()).isEqualTo(Instant.parse("2026-10-29T09:00:00Z"));
    }

    @Test
    void getDriversForRoute_badTime() throws Exception {
        mockMvc.perform(get("/api/routes/R100/drivers").param("time", "tomorrow"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'time'"))
                .andExpect(jsonPath("$.path").value("/api/routes/R100/drivers"));

        verifyNoInteractions(routeService);
    }

    @Test
    void updateRoute() throws Exception {
        when(routeService.updateRoute(eq("slot-1"), any())).thenReturn(route("slot-1", "R100", "V2"));

        mockMvc.perform(put("/api/routes/slot-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "routeId": "R100",
                                  "vehicleId": "V2",
                                  "startTime": "2026-10-29T08:00:00Z",
                                  "endTime": "2026-10-29T12:00:00Z"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("slot-1"))
                .andExpect(jsonPath("$.vehicleId").value("V2"));
    }

    @Test
    void updateRoute_notFound() throws Exception {
        when(routeService.updateRoute(eq("slot-9"), any()))
                .thenThrow(new ResponseStatusException(NOT_FOUND, "Route not found"));

        mockMvc.perform(put("/api/routes/slot-9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"routeId": "R100", "vehicleId": "V1", "startTime": "2026-10-29T08:00:00Z", "endTime": "2026-10-29T12:00:00Z"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Route not found"));
    }

    @Test
    void deleteRoute() throws Exception {
        mockMvc.perform(delete("/api/routes/slot-1"))
                .andExpect(status().isNoContent());

        verify(routeService).deleteRoute("slot-1");
    }

    private static Driver driver(String id, String first, String last) {
        Driver driver = new Driver();
        driver.setDriverId(id);
        driver.setFirstName(first);
        driver.setLastName(last);
        return driver;
    }

    private static Route route(String id, String routeId, String vehicleId) {
        Route route = new Route();
        route.setId(id);
        route.setRouteId(routeId);
        route.setVehicleId(vehicleId);
        route.setStartTime(Instant.parse("2026-10-29T08:00:00Z"));
        route.setEndTime(Instant.parse("2026-10-29T12:00:00Z"));
        return route;
    }
}
