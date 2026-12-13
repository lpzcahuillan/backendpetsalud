package com.petsalud.backendpetsalud.config;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@ApiResponses(value = {
        @ApiResponse(
                responseCode = "401",
                description = "No autorizado (token JWT faltante o inválido)",
                content = @Content
        ),
        @ApiResponse(
                responseCode = "403",
                description = "Prohibido (sin permisos o rol suficiente para este recurso)",
                content = @Content
        )
})
public @interface ApiSecuredResponses {
}