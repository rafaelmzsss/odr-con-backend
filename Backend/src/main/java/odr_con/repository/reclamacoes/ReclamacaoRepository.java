package odr_con.repository.reclamacoes;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import odr_con.entity.reclamacoes.Reclamacao;

public interface ReclamacaoRepository extends JpaRepository<Reclamacao, Long> {
	boolean existsByTokenAcesso(String tokenAcesso);

	Optional<Reclamacao> findByTokenAcesso(String tokenAcesso);

	Optional<Reclamacao> findByTokenAcessoOrProtocolo(String tokenAcesso, String protocolo);

	Optional<Reclamacao> findByConversationId(String conversationId);

	Optional<Reclamacao> findByProtocolo(String protocolo);

	List<Reclamacao> findAllByOrderByCriadoEmDesc();

	List<Reclamacao> findByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);
}
