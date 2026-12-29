package Tg.OSEOR.DIWA.Backend;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import Tg.OSEOR.DIWA.Backend.service.media.FileStorageService;

/** Envoi de fichiers par les formulaires d'administration. */
@SpringBootTest
@AutoConfigureMockMvc
class AdminMediaTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private FileStorageService storage;

    private static MockMultipartFile file(String field, String name) {
        return new MockMultipartFile(field, name, null, new byte[] { 1 });
    }

    @ParameterizedTest
    @CsvSource({
        "vehicule/image, a.webp, vehicules/images, url",
        "piece/image, a.PNG, pieces, url",
        "vehicule/pdf, a.pdf, vehicules/documents, url",
        "vehicule/glb, a.glb, vehicules/models, filePath"
    })
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Admin → fichier enregistré dans le bon dossier")
    void adminEnvoie(String path, String name, String folder, String key) throws Exception {
        when(storage.storeFile(any(), eq(folder))).thenReturn(folder + "/x");
        mockMvc.perform(multipart("/api/v1/admin/media/" + path).file(file("file", name)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value(201))
                .andExpect(jsonPath("$.data." + key).value(folder + "/x"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Admin → dossier 360 enregistré puis supprimé")
    void admin360() throws Exception {
        when(storage.store360Files(any(), eq("mg_5"))).thenReturn("mg_5");
        mockMvc.perform(multipart("/api/v1/admin/media/vehicule/360").file(file("files", "1.jpg")).param("folderName", "mg_5"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.folderName").value("mg_5"));
        mockMvc.perform(delete("/api/v1/admin/media/vehicule/360").param("folderName", "mg_5")).andExpect(status().isOk());
        verify(storage).deleteDirectory("assets/360/mg_5");
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "..", "../../pieces", "a/b" })
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Nom de dossier dangereux → rien n'est supprimé")
    void dossierInvalide(String name) throws Exception {
        mockMvc.perform(delete("/api/v1/admin/media/vehicule/360").param("folderName", name)).andExpect(status().isBadRequest());
        verifyNoInteractions(storage);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Mauvais format → refusé")
    void mauvaisFormat() throws Exception {
        mockMvc.perform(multipart("/api/v1/admin/media/piece/image").file(file("file", "a.html"))).andExpect(status().isBadRequest());
        verifyNoInteractions(storage);
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    @DisplayName("Client → refusé")
    void clientRefuse() throws Exception {
        mockMvc.perform(multipart("/api/v1/admin/media/piece/image").file(file("file", "a.png"))).andExpect(status().isForbidden());
        verifyNoInteractions(storage);
    }
}
