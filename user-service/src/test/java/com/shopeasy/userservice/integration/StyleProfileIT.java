package com.shopeasy.userservice.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Size & beauty profile: the allowed fields depend on the gender. */
class StyleProfileIT extends IntegrationTestBase {

    @Test
    void styleOptions_arePublic_andDifferByGender() throws Exception {
        mockMvc.perform(get("/api/v1/style-options"))                   // no token needed
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.FEMALE.dressSizes[0]").value("XS"))
               .andExpect(jsonPath("$.MALE.dressSizes").isEmpty())       // no dress sizes for MALE
               .andExpect(jsonPath("$.MALE.beardStyles[0]").value("NONE"))
               .andExpect(jsonPath("$.FEMALE.beardStyles").isEmpty());
    }

    @Test
    void newUser_hasEmptyProfile() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(get("/api/v1/users/me/style-profile"), u))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.gender").doesNotExist());
    }

    @Test
    void male_canSaveSizesHairBeardAndSkin() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(put("/api/v1/users/me/style-profile"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gender":"MALE","heightCm":175,"topSize":"L","bottomWaist":32,"shoeSizeUk":9,
                                 "chestCm":100,"waistCm":84,"fitPreference":"SLIM",
                                 "hairType":"WAVY","hairLength":"SHORT","hairConcerns":["HAIR_FALL","DANDRUFF"],
                                 "beardStyle":"SHORT","beardConcerns":["PATCHY"],
                                 "skinType":"OILY","skinTone":"MEDIUM","skinConcerns":["ACNE"]}
                                """))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.gender").value("MALE"))
               .andExpect(jsonPath("$.hairConcerns.length()").value(2));

        mockMvc.perform(auth(get("/api/v1/users/me/style-profile"), u))   // read back from MySQL
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.topSize").value("L"))
               .andExpect(jsonPath("$.beardStyle").value("SHORT"))
               .andExpect(jsonPath("$.skinConcerns[0]").value("ACNE"));
    }

    @Test
    void female_canSaveDressSizeAndBust() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(put("/api/v1/users/me/style-profile"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gender":"FEMALE","topSize":"S","dressSize":"M","bottomWaist":28,"shoeSizeUk":5,
                                 "bustCm":86,"waistCm":70,"hipCm":94,"fitPreference":"FITTED",
                                 "hairType":"CURLY","hairConcerns":["FRIZZ"],"skinType":"DRY"}
                                """))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.dressSize").value("M"))
               .andExpect(jsonPath("$.bustCm").value(86));
    }

    @Test
    void male_withDressSizeOrBust_returns400() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(put("/api/v1/users/me/style-profile"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gender":"MALE","dressSize":"M","bustCm":90,"shoeSizeUk":20}
                                """))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.fieldErrors.dressSize").value("is not available for MALE"))
               .andExpect(jsonPath("$.fieldErrors.bustCm").exists())
               .andExpect(jsonPath("$.fieldErrors.shoeSizeUk").exists());     // 20 is outside 5-13
    }

    @Test
    void female_withBeard_returns400() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(put("/api/v1/users/me/style-profile"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gender":"FEMALE","beardStyle":"FULL"}
                                """))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.fieldErrors.beardStyle").exists());
    }

    @Test
    void unknownGenderOrValue_returns400() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(put("/api/v1/users/me/style-profile"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gender":"ROBOT"}
                                """))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.fieldErrors.gender").exists());

        mockMvc.perform(auth(put("/api/v1/users/me/style-profile"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gender":"OTHER","skinConcerns":["ACNE","SPOTS"]}
                                """))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.fieldErrors.skinConcerns").value("unknown values: SPOTS"));
    }

    @Test
    void profileCanBeDeleted() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(put("/api/v1/users/me/style-profile"), u)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"gender\":\"OTHER\",\"topSize\":\"M\"}"))
               .andExpect(status().isOk());

        mockMvc.perform(auth(delete("/api/v1/users/me/style-profile"), u)).andExpect(status().isNoContent());

        mockMvc.perform(auth(get("/api/v1/users/me/style-profile"), u))
               .andExpect(jsonPath("$.gender").doesNotExist());
    }
}
