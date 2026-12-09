package odr_con.dto.reclamacoes;

import java.time.LocalDateTime;

import odr_con.entity.reclamacoes.Reclamacao;

public record ReclamacaoResponse(
		Long id,
		Long usuarioId,
		String tipoRegistro,
		String textoOriginal,
		String status,
		LocalDateTime criadoEm,
		String empresa,
		String solucaoSolicitada,
		String solucaoColaborador,
		String protocolo
) {
	public static ReclamacaoResponse from(Reclamacao reclamacao) {
		return new ReclamacaoResponse(reclamacao.getId(), reclamacao.getUsuarioId(), reclamacao.getTipoRegistro(),
				reclamacao.getTextoOriginal(), reclamacao.getStatus(), reclamacao.getCriadoEm(), reclamacao.getEmpresa(),
				reclamacao.getSolucaoSolicitada(), reclamacao.getSolucaoColaborador(), reclamacao.getProtocolo());
	}
}
