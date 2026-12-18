package com.campusone.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordGeneratorTest {

    @Test
    void generatesDeterministicInstitutionalPassword() {
        assertEquals("seceaiml2024", PasswordGenerator.institutionalPassword("AIML", 2024));
        assertEquals("sece", PasswordGenerator.institutionalPassword(null, 2024).substring(0, 4));
    }

    @Test
    void generatesStrongTemporaryPassword() {
        String temp = PasswordGenerator.generateTemporaryPassword();
        assertEquals(14, temp.length());
        assertTrue(temp.chars().anyMatch(Character::isUpperCase));
        assertTrue(temp.chars().anyMatch(Character::isLowerCase));
        assertTrue(temp.chars().anyMatch(Character::isDigit));
    }
}
