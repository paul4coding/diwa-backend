package Tg.OSEOR.DIWA.Backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import Tg.OSEOR.DIWA.Backend.service.CreneauHoraireService;
import Tg.OSEOR.DIWA.Backend.service.CreneauService;
import Tg.OSEOR.DIWA.Backend.service.OptionVehiculeService;
import Tg.OSEOR.DIWA.Backend.service.ServiceSAVService;

/**
 * Un visiteur doit pouvoir consulter un véhicule et les créneaux du garage ;
 * seul le personnel peut modifier les services et les créneaux.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PublicAccessRulesTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OptionVehiculeService optionVehiculeService;
    @MockBean
    private ServiceSAVService serviceSAVService;
    @MockBean
    private CreneauService creneauService;
    @MockBean
    private CreneauHoraireService creneauHoraireService;

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/options-vehicule/vehicule/1",
        "/api/v1/servicesav/all",
        "/api/v1/creneaux/disponibles?date=2030-01-07"
    })
    @DisplayName("Visiteur non connecté → lecture autorisée")
    void visiteurPeutLire(String url) throws Exception {
        mockMvc.perform(get(url)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/servicesav/delete/1",
        "/api/v1/creneaux/plages/1",
        "/api/v1/creneau/delete/1"
    })
    @DisplayName("Visiteur non connecté → modification refusée")
    void visiteurNePeutPasModifier(String url) throws Exception {
        mockMvc.perform(delete(url)).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/servicesav/delete/1",
        "/api/v1/creneaux/plages/1",
        "/api/v1/creneau/delete/1"
    })
    @WithMockUser(roles = "CLIENT")
    @DisplayName("Client connecté → modification refusée")
    void clientNePeutPasModifier(String url) throws Exception {
        mockMvc.perform(delete(url)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RECEPTIONNISTE")
    @DisplayName("Réceptionniste → peut gérer les plages horaires")
    void receptionnistePeutGererLesPlages() throws Exception {
        mockMvc.perform(post("/api/v1/creneaux/plages")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/creneaux/plages/1")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    @DisplayName("Client connecté → ne peut pas modifier une plage horaire")
    void clientNePeutPasModifierUnePlage() throws Exception {
        mockMvc.perform(put("/api/v1/creneaux/plages/1")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }
}
