package com.supdevinci.rebelalliancemissionplanner.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Stockage en mémoire : un test n'écrit jamais dans le vrai fichier des missions.
@SpringBootTest(properties = "mission-planner.missions.stockage=memoire")
@AutoConfigureMockMvc
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void laDocumentationOpenApiDecritLApiEtSesRoutes() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Rebel Alliance Mission Planner"))
                .andExpect(jsonPath("$.info.version").value("v1"))
                .andExpect(jsonPath("$.paths['/v1/vaisseaux'].get").exists())
                .andExpect(jsonPath("$.paths['/v1/planetes'].get").exists())
                .andExpect(jsonPath("$.paths['/v1/personnages'].get").exists())
                .andExpect(jsonPath("$.paths['/v1/missions'].get").exists())
                .andExpect(jsonPath("$.paths['/v1/missions'].post").exists())
                .andExpect(jsonPath("$.paths['/v1/missions/{id}'].get").exists());
    }

    @Test
    void lInterfaceSwaggerEstAccessible() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
