package Tg.OSEOR.DIWA.Backend.controller;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import Tg.OSEOR.DIWA.Backend.service.media.FileStorageService;
import Tg.OSEOR.DIWA.Backend.utils.BaseResponse;

/** Envoi des fichiers depuis les formulaires d'administration (véhicules, pièces, contenu du site). */
@RestController
@RequestMapping("/api/v1/admin/media")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMediaController {

    private static final Set<String> IMAGES = Set.of("jpg", "jpeg", "png", "gif", "webp");

    private final FileStorageService fileStorageService;

    public AdminMediaController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @PostMapping("/vehicule/image")
    public ResponseEntity<BaseResponse<Map<String, String>>> vehiculeImage(@RequestParam("file") MultipartFile file) {
        return store(file, "vehicules/images", IMAGES, "url");
    }

    @PostMapping("/piece/image")
    public ResponseEntity<BaseResponse<Map<String, String>>> pieceImage(@RequestParam("file") MultipartFile file) {
        return store(file, "pieces", IMAGES, "url");
    }

    @PostMapping("/vehicule/pdf")
    public ResponseEntity<BaseResponse<Map<String, String>>> vehiculePdf(@RequestParam("file") MultipartFile file) {
        return store(file, "vehicules/documents", Set.of("pdf"), "url");
    }

    @PostMapping("/vehicule/glb")
    public ResponseEntity<BaseResponse<Map<String, String>>> vehiculeGlb(@RequestParam("file") MultipartFile file) {
        return store(file, "vehicules/models", Set.of("glb"), "filePath");
    }

    @PostMapping("/vehicule/360")
    public ResponseEntity<BaseResponse<Map<String, String>>> vehicule360(
            @RequestParam("files") MultipartFile[] files, @RequestParam("folderName") String folderName) {
        checkFolderName(folderName);
        Arrays.stream(files).forEach(f -> checkFile(f, IMAGES));
        return created(Map.of("folderName", fileStorageService.store360Files(files, folderName)));
    }

    @DeleteMapping("/vehicule/360")
    public BaseResponse<Void> delete360(@RequestParam("folderName") String folderName) {
        checkFolderName(folderName);
        fileStorageService.deleteDirectory("assets/360/" + folderName);
        return BaseResponse.success(null, "Dossier 360 supprimé");
    }

    private ResponseEntity<BaseResponse<Map<String, String>>> store(
            MultipartFile file, String folder, Set<String> extensions, String key) {
        checkFile(file, extensions);
        return created(Map.of(key, fileStorageService.storeFile(file, folder)));
    }

    private static ResponseEntity<BaseResponse<Map<String, String>>> created(Map<String, String> data) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new BaseResponse<>(201, "Fichier enregistré", data));
    }

    private static void checkFile(MultipartFile file, Set<String> extensions) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (file.isEmpty() || !extensions.contains(extension)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fichier vide ou format non autorisé");
        }
    }

    /** Un simple nom de dossier : jamais vide (tout le dossier 360 serait visé) ni un chemin. */
    private static void checkFolderName(String folderName) {
        if (!folderName.matches("[a-zA-Z0-9_-]+")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nom de dossier invalide");
        }
    }
}
