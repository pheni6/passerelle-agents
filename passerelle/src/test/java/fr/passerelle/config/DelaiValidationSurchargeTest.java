package fr.passerelle.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import fr.passerelle.validation.FileValidation;

/**
 * E5 : délai surchargé en secondes, pour montrer l'expiration au curl.
 * Impossible avec un int en minutes : le paramètre doit être une Duration.
 */
@SpringBootTest(properties = "passerelle.validation.delai=10s")
class DelaiValidationSurchargeTest {

    @Autowired
    FileValidation file;

    @Test
    void le_delai_suit_la_configuration() {
        assertEquals(Duration.ofSeconds(10), file.delai());
    }
}
