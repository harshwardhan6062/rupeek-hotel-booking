package com.rupeek.hotelbooking.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturn400ForInvalidOwnerRequest() throws Exception {
        mockMvc.perform(post("/api/owners")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"properties\": []}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn400ForInvalidBookingRequest() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guestName\": \"Harsh\", \"guests\": 0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn400WhenSearchParamsAreMissing() throws Exception {
        mockMvc.perform(get("/api/properties/search").param("city", "Bengaluru"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn400ForUnsupportedPaymentMethod() throws Exception {
        mockMvc.perform(post("/api/bookings/unknown/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\": \"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn404ForUnknownBooking() throws Exception {
        mockMvc.perform(get("/api/bookings/unknown"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldCreateOwnerAndSearchIt() throws Exception {
        String checkIn = LocalDate.now().plusDays(10).toString();
        String checkOut = LocalDate.now().plusDays(12).toString();
        mockMvc.perform(post("/api/owners")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Solo", "properties": [{
                                  "name": "Controller Test Inn", "city": "ControllerCity", "locality": "HSR", "starRating": 3,
                                  "amenities": ["WIFI"],
                                  "roomTypes": [{"name": "Deluxe", "maxGuests": 2, "totalRooms": 2, "pricePerNight": 3000}]
                                }]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.properties[0].name").value("Controller Test Inn"));

        mockMvc.perform(get("/api/properties/search")
                        .param("city", "ControllerCity")
                        .param("checkIn", checkIn)
                        .param("checkOut", checkOut)
                        .param("guests", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].availableRooms[0].totalPrice").value(6000));
    }
}
