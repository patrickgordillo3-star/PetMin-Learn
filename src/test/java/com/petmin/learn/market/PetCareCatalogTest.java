package com.petmin.learn.market;

import com.petmin.learn.repository.MarcaInicializacionRepository;
import com.petmin.learn.repository.PreguntaRepository;
import com.petmin.learn.store.StorePackageRepository;
import com.petmin.learn.store.StoreService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "petmin.catalog.pets.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:pet-care-catalog-test;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class PetCareCatalogTest {
    @Autowired MockMvc mvc;
    @Autowired StoreService store;
    @Autowired StorePackageRepository packages;
    @Autowired PreguntaRepository bank;
    @Autowired MarcaInicializacionRepository markers;
    @Autowired PetCareCatalogImporter importer;

    @Test
    void anonymousVisitorsSeeThePetsPackageAndItsSixSubtopics() throws Exception {
        var pack = store.publicCatalog().getFirst();
        mvc.perform(get("/api/v1/public/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].course").value("Cuidado de las mascotas"))
                .andExpect(jsonPath("$[0].questionCount").value(150))
                .andExpect(jsonPath("$[0].description", containsString("6 a 12 años")));
        mvc.perform(get("/api/v1/public/catalog/" + pack.id()))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("correctAnswer"))));
        assertEquals(List.of(25L, 25L, 25L, 25L, 25L, 25L),
                store.publicDetail(pack.id()).subtopics().values().stream().toList());
        assertEquals(195, bank.count());
    }

    @Test
    void importingAgainKeepsTheSamePackageAndQuestionSnapshot() throws Exception {
        var original = packages.findAll().getFirst();
        markers.deleteById(PetCareCatalogImporter.VERSION);
        markers.flush();
        importer.run(new DefaultApplicationArguments());

        assertEquals(195, bank.count());
        assertEquals(1, packages.count());
        assertEquals(original.getQuestionsJson(), packages.findById(original.getId()).orElseThrow().getQuestionsJson());
        assertTrue(markers.existsById(PetCareCatalogImporter.VERSION));
    }
}
