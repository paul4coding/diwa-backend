package Tg.OSEOR.DIWA.Backend.dto.TechnicienDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class TechnicienDTORequest {
    @NotBlank(message = "Le nom est obligatoire")
    private String nom;
    private String prenom;
    private String email;
    private String tel;
    private Boolean actif;
    
    @NotBlank(message = "La spécialité est obligatoire")
    private String specialite;
    
    @NotBlank(message = "Le grade est obligatoire")
    private String grade;
    
    @NotNull(message = "La charge max est obligatoire")
    private Integer chargeTravailMax;

    public TechnicienDTORequest() {}

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTel() { return tel; }
    public void setTel(String tel) { this.tel = tel; }

    public Boolean getActif() { return actif; }
    public void setActif(Boolean actif) { this.actif = actif; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getSpecialite() { return specialite; }
    public void setSpecialite(String specialite) { this.specialite = specialite; }

    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }

    public Integer getChargeTravailMax() { return chargeTravailMax; }
    public void setChargeTravailMax(Integer chargeTravailMax) { this.chargeTravailMax = chargeTravailMax; }
}
