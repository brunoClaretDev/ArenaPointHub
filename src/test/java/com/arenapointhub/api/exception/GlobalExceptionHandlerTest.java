
package com.arenapointhub.api.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void shouldReturnConflictWhenOptimisticLockingFails() {
        OptimisticLockingFailureException exception =
                new OptimisticLockingFailureException(
                        "Internal database conflict");

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRequestURI("/matches/10");

        ResponseEntity<StandardError> response =
                handler.optimisticLocking(exception, request);

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode());

        assertNotNull(response.getBody());

        assertEquals(
                HttpStatus.CONFLICT.value(),
                response.getBody().getStatus());

        assertEquals(
                "Conflito de atualização",
                response.getBody().getError());

        assertEquals(
                "Esta partida foi alterada por outra requisição. "
                        + "Consulte o resultado atual e tente novamente.",
                response.getBody().getMessage());

        assertEquals(
                "/matches/10",
                response.getBody().getPath());

        assertFalse(
                response.getBody().getMessage()
                        .contains("Internal database conflict"));
    }
}
