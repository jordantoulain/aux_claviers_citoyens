package fr.cnd.auxclavierscitoyens;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée principal de l'API Aux Claviers Citoyens.
 */
@SpringBootApplication
public class AuxClaviersCitoyensApplication {

    /**
     * Constructeur par défaut.
     */
    public AuxClaviersCitoyensApplication() {
    }

    /**
     * Démarre l'application Spring Boot.
     *
     * @param args arguments de ligne de commande
     */
    public static void main(String[] args) {
        SpringApplication.run(AuxClaviersCitoyensApplication.class, args);
    }
}
