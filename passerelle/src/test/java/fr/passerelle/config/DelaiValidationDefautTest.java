package fr.passerelle.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import fr.passerelle.validation.FileValidation;

/**
 * E5 : le délai de validation humaine n'est plus écrit dans le code ;
 * il vient de la clé passerelle.validation.delai (application.properties).
 */
@SpringBootTest
class DelaiValidationDefautTest {

    @Autowired
    FileValidation file;

    @Test
    void le_delai_par_defaut_est_30_minutes() {
        assertEquals(Duration.ofMinutes(30), file.delai());
    }
}
