package com.shopeasy.userservice.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.jayway.jsonpath.JsonPath;

/** Multiple addresses: first is default, change default, edit, delete, limit, ownership. */
class AddressIT extends IntegrationTestBase {

    private String body(String label, String line1, boolean isDefault) {
        return """
                {"label":"%s","line1":"%s","landmark":"Near metro","city":"Hyderabad","state":"Telangana",
                 "pincode":"500081","country":"India","deliveryInstructions":"Call before delivery",
                 "latitude":17.4435,"longitude":78.3772,"isDefault":%s}
                """.formatted(label, line1, isDefault);
    }

    private Long add(TestUser u, String label, String line1) throws Exception {
        String json = mockMvc.perform(auth(post("/api/v1/users/me/addresses"), u)
                        .contentType(MediaType.APPLICATION_JSON).content(body(label, line1, false)))
               .andExpect(status().isCreated())
               .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    @Test
    void severalAddresses_firstIsDefault_andDefaultCanChange() throws Exception {
        TestUser u = newUser();
        Long home = add(u, "Home", "Flat 101, Green Towers");
        Long office = add(u, "Office", "Raheja Mindspace");

        mockMvc.perform(auth(get("/api/v1/users/me/addresses"), u))
               .andExpect(jsonPath("$.length()").value(2))
               .andExpect(jsonPath("$[0].id").value(home))
               .andExpect(jsonPath("$[0].isDefault").value(true))           // first one became default
               .andExpect(jsonPath("$[0].landmark").value("Near metro"));

        mockMvc.perform(auth(patch("/api/v1/users/me/addresses/" + office + "/default"), u))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.isDefault").value(true));

        mockMvc.perform(auth(get("/api/v1/users/me/addresses"), u))
               .andExpect(jsonPath("$[0].id").value(office))                // default is listed first
               .andExpect(jsonPath("$[1].isDefault").value(false));
    }

    @Test
    void edit_andDeleteDefault_promotesAnother() throws Exception {
        TestUser u = newUser();
        Long home = add(u, "Home", "Flat 101");
        Long other = add(u, "Other", "Parents' house");

        mockMvc.perform(auth(put("/api/v1/users/me/addresses/" + other), u)
                        .contentType(MediaType.APPLICATION_JSON).content(body("Other", "Parents' house, Vijayawada", false)))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.line1").value("Parents' house, Vijayawada"));

        mockMvc.perform(auth(delete("/api/v1/users/me/addresses/" + home), u))
               .andExpect(status().isNoContent());

        mockMvc.perform(auth(get("/api/v1/users/me/addresses"), u))
               .andExpect(jsonPath("$.length()").value(1))
               .andExpect(jsonPath("$[0].isDefault").value(true));          // the remaining one is default now
    }

    @Test
    void invalidLabelOrPincode_returns400() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(post("/api/v1/users/me/addresses"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"Garage","line1":"x","pincode":"12"}
                                """))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.fieldErrors.label").exists())
               .andExpect(jsonPath("$.fieldErrors.pincode").exists());
    }

    @Test
    void maxTenAddresses() throws Exception {
        TestUser u = newUser();
        for (int i = 1; i <= 10; i++) add(u, "Other", "Address " + i);
        mockMvc.perform(auth(post("/api/v1/users/me/addresses"), u)
                        .contentType(MediaType.APPLICATION_JSON).content(body("Other", "Address 11", false)))
               .andExpect(status().isBadRequest());
    }

    @Test
    void cannotTouchSomeoneElsesAddress() throws Exception {
        TestUser owner = newUser();
        TestUser stranger = newUser();
        Long id = add(owner, "Home", "Owner's flat");

        mockMvc.perform(auth(delete("/api/v1/users/me/addresses/" + id), stranger))
               .andExpect(status().isNotFound());                            // 404, not 403: id stays secret
    }
}
