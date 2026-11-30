package com.ticketsystem;

import com.ticketsystem.domain.model.Department;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DepartmentIntegrationTest extends ApiIntegrationTest {

    @Test
    void departmentsListIsPublicAndOrderedByName() throws Exception {
        createDepartment("Zeta");
        Department alfa = createDepartment("Alfa");

        String body = mockMvc.perform(get("/api/v1/departments/list").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].name").value("Alfa"))
                .andExpect(jsonPath("$.data[1].name").value("Soporte Técnico"))
                .andExpect(jsonPath("$.data[2].name").value("Zeta"))
                .andExpect(jsonPath("$.data[0].id").isNumber())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Sin desplazamiento de zona horaria al releer los timestamps.
        assertThat(body).contains("\"created_at\":\"" + alfa.createdAt() + "\"");
    }
}
