package odr_con.dto.colaboradores;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginColaboradorRequest(
		@NotBlank @Email @Size(max = 255) String email,
		@NotBlank @Size(max = 255) String chaveAcesso) {
}
