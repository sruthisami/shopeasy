package com.shopeasy.userservice.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;

/** Profile photo upload: only real images (checked by their first bytes), max 2 MB. */
class ProfilePhotoIT extends IntegrationTestBase {

    /** The 8-byte PNG signature followed by a few bytes: enough to be recognised as a PNG. */
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13, 'I', 'H', 'D', 'R'};

    @Test
    void upload_view_delete() throws Exception {
        TestUser u = newUser();
        MockMultipartFile file = new MockMultipartFile("file", "me.png", "image/png", PNG);

        mockMvc.perform(auth(multipart(HttpMethod.PUT, "/api/v1/users/me/photo").file(file), u))
               .andExpect(status().isNoContent());

        byte[] back = mockMvc.perform(auth(get("/api/v1/users/me/photo"), u))
               .andExpect(status().isOk())
               .andExpect(content().contentType("image/png"))
               .andReturn().getResponse().getContentAsByteArray();
        assertThat(back).isEqualTo(PNG);

        mockMvc.perform(auth(get("/api/v1/users/me"), u))
               .andExpect(jsonPath("$.hasPhoto").value(true));

        mockMvc.perform(auth(delete("/api/v1/users/me/photo"), u)).andExpect(status().isNoContent());
        mockMvc.perform(auth(get("/api/v1/users/me/photo"), u)).andExpect(status().isNotFound());
    }

    @Test
    void textFileNamedAsImage_isRejected() throws Exception {
        TestUser u = newUser();
        MockMultipartFile fake = new MockMultipartFile("file", "photo.png", "image/png", "<script>alert(1)</script>".getBytes());

        mockMvc.perform(auth(multipart(HttpMethod.PUT, "/api/v1/users/me/photo").file(fake), u))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.message").value("Only JPEG, PNG or WebP images are allowed"));
    }
}
