package odr_con.repository.reclamacoes;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import odr_con.entity.reclamacoes.TokenAcesso;

public interface TokenAcessoRepository extends JpaRepository<TokenAcesso, Long> {
	boolean existsByToken(String token);
	Optional<TokenAcesso> findByTokenAndAtivoTrue(String token);
	Optional<TokenAcesso> findByReclamacaoIdAndAtivoTrue(Long reclamacaoId);
	List<TokenAcesso> findAllByOrderByCriadoEmDesc();
}
