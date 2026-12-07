package com.smartcampus.entity;

/**
 * Sous-classe de test simulant un profil metier specialise (Etudiant/Enseignant)
 * sans dependre des entites SMAR-9.
 *
 * Utilisee par UserServiceTest pour verifier que la regle SMAR-8
 * "pas de changement de role sur profil specialise" fonctionne.
 *
 * Hibernate.getClass(profil) renverra ProfilSpecialiseTest.class
 * (!= Utilisateur.class), donc hasSpecializedProfile() retournera true.
 */
public class ProfilSpecialiseTest extends Utilisateur {

    public ProfilSpecialiseTest(String nom, String prenom, String email,
                                String motDePasse, Role role, Boolean actif) {
        super(nom, prenom, email, motDePasse, role, actif);
    }
}
