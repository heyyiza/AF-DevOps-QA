package br.com.trilhaia.training.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrainingRequestBody(
        @NotBlank(message = "modelName e obrigatorio") @Size(max = 100) String modelName,
        @NotBlank(message = "requestedBy e obrigatorio") @Size(max = 100) String requestedBy) {
}
