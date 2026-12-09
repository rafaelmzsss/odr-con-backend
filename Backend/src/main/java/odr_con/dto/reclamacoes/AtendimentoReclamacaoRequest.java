package odr_con.dto.reclamacoes;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AtendimentoReclamacaoRequest(
		@NotBlank @Size(max = 50) String status,
		@Size(max = 8000) String solucaoColaborador) {
}
