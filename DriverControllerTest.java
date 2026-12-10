package com.lindatoomey.route_driver_api.controller;

import com.lindatoomey.route_driver_api.model.Driver;
import com.lindatoomey.route_driver_api.service.DriverService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DriverController.class)
class DriverControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DriverService driverService;

    @Test
    void createDriver_ignoresDriverIdInRequest() throws Exception {
        when(driverService.createDriver(any())).thenReturn(driver("generated-id", "Mary", "Byrne"));

        mockMvc.perform(post("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"driverId": "my-own-id", "firstName": "Mary", "lastName": "Byrne"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.driverId").value("generated-id"));

        ArgumentCaptor<Driver> sent = ArgumentCaptor.forClass(Driver.class);
        verify(driverService).createDriver(sent.capture());
        assertThat(sent.getValue().getDriverId()).isNull();
        assertThat(sent.getValue().getFirstName()).isEqualTo("Mary");
    }

    @Test
    void createDriver_blankLastName() throws Exception {
        mockMvc.perform(post("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"Mary\", \"lastName\": \" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.lastName").exists())
                .andExpect(jsonPath("$.fieldErrors.firstName").doesNotExist());

        verifyNoInteractions(driverService);
    }

    @Test
    void createDriver_duplicate() throws Exception {
        when(driverService.createDriver(any()))
                .thenThrow(new ResponseStatusException(CONFLICT, "Driver already exists"));

        mockMvc.perform(post("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"Mary\", \"lastName\": \"Byrne\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Driver already exists"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void createDriver_brokenJson() throws Exception {
        mockMvc.perform(post("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or is not valid JSON"));
    }

    @Test
    void createDriver_withoutContentType_is415() throws Exception {
        mockMvc.perform(post("/api/drivers").content("{\"firstName\": \"Mary\", \"lastName\": \"Byrne\"}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void getDrivers() throws Exception {
        when(driverService.getDrivers()).thenReturn(List.of(driver("D1", "Mary", "Byrne"), driver("D2", "Tom", "Kelly")));

        mockMvc.perform(get("/api/drivers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].firstName").value("Tom"));
    }

    @Test
    void unknownPathStays404() throws Exception {
        mockMvc.perform(get("/api/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void wrongMethodIs405() throws Exception {
        mockMvc.perform(delete("/api/drivers"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void unexpectedErrorDoesNotLeakDetails() throws Exception {
        when(driverService.getDrivers()).thenThrow(new IllegalStateException("connection reset by mongo"));

        mockMvc.perform(get("/api/drivers"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Unexpected error"));
    }

    @Test
    void updateDriver() throws Exception {
        when(driverService.updateDriver(eq("D1"), any())).thenReturn(driver("D1", "Mary", "Walsh"));

        mockMvc.perform(put("/api/drivers/D1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"Mary\", \"lastName\": \"Walsh\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driverId").value("D1"))
                .andExpect(jsonPath("$.lastName").value("Walsh"));
    }

    @Test
    void updateDriver_validatesBodyToo() throws Exception {
        mockMvc.perform(put("/api/drivers/D1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"\", \"lastName\": \"Walsh\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName").exists());

        verifyNoInteractions(driverService);
    }

    @Test
    void deleteDriver() throws Exception {
        mockMvc.perform(delete("/api/drivers/D1"))
                .andExpect(status().isNoContent());

        verify(driverService).deleteDriver("D1");
    }

    @Test
    void deleteDriver_notFound() throws Exception {
        doThrow(new ResponseStatusException(NOT_FOUND, "Driver not found")).when(driverService).deleteDriver("D9");

        mockMvc.perform(delete("/api/drivers/D9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Driver not found"));
    }

    private static Driver driver(String id, String first, String last) {
        Driver driver = new Driver();
        driver.setDriverId(id);
        driver.setFirstName(first);
        driver.setLastName(last);
        return driver;
    }
}
