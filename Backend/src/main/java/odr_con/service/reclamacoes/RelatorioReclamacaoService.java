package odr_con.service.reclamacoes;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.nio.charset.Charset;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import odr_con.entity.reclamacoes.Reclamacao;
import odr_con.repository.reclamacoes.ReclamacaoRepository;

@Service
public class RelatorioReclamacaoService {
	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private final ReclamacaoRepository repository;

	public RelatorioReclamacaoService(ReclamacaoRepository repository) { this.repository = repository; }

	public byte[] porToken(String token) {
		return gerar(repository.findByTokenAcessoOrProtocolo(token, token)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Atendimento não encontrado")));
	}

	public byte[] porProtocolo(String protocolo, Long usuarioId) {
		Reclamacao reclamacao = repository.findByProtocolo(protocolo)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Atendimento não encontrado"));
		if (!usuarioId.equals(reclamacao.getUsuarioId())) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Atendimento não encontrado");
		}
		return gerar(reclamacao);
	}

	private byte[] gerar(Reclamacao r) {
		if (!"CONCLUIDA".equalsIgnoreCase(r.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "O relatório fica disponível após a conclusão do atendimento");
		}
		try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			PdfWriter writer = new PdfWriter(document);
			writer.write("ODR-CON | Relatório de tentativa de acordo extrajudicial", true);
			writer.write("");
			List<String> lines = List.of(
					"Protocolo: " + valor(r.getProtocolo()),
					"Empresa citada: " + valor(r.getEmpresa()),
					"Categoria: " + valor(r.getTipoRegistro()),
					"Atendimento registrado em: " + (r.getCriadoEm() == null ? "não informado" : r.getCriadoEm().format(DATA)),
					"Status: Concluído",
					"",
					"Relato do cliente:", valor(r.getTextoOriginal()),
					"",
					"Solução solicitada pelo cliente:", valor(r.getSolucaoSolicitada()),
					"",
					"Resposta do colaborador:", valor(r.getSolucaoColaborador()),
					"",
					"Gerado em: " + LocalDateTime.now().format(DATA),
					"Este documento registra a reclamação e a resposta disponibilizada na plataforma, como evidência de uma tentativa de resolução extrajudicial. Não representa, por si só, um acordo assinado ou uma decisão legal.");
			for (String line : lines) writer.write(line);
			writer.close();
			document.save(output);
			return output.toByteArray();
		} catch (IOException ex) {
			throw new IllegalStateException("Não foi possível gerar o relatório", ex);
		}
	}

	private String valor(String texto) { return texto == null || texto.isBlank() ? "Não informado" : texto; }
	private static final class PdfWriter {
		private final PDDocument document;
		private PDPageContentStream stream;
		private int y = 780;
		private final PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
		private final PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

		private PdfWriter(PDDocument document) throws IOException {
			this.document = document;
			newPage();
		}

		private void write(String text) throws IOException { write(text, false); }

		private void write(String text, boolean title) throws IOException {
			for (String line : quebrarEstatico(text.replaceAll("\\s+", " ").strip(), 88)) {
				if (y < 55) newPage();
				stream.beginText();
				stream.setFont(title ? bold : regular, title ? 16 : 11);
				stream.newLineAtOffset(50, y);
				stream.showText(paraWinAnsi(line));
				stream.endText();
				y -= title ? 28 : 18;
			}
		}

		private void newPage() throws IOException {
			if (stream != null) stream.close();
			PDPage page = new PDPage();
			document.addPage(page);
			stream = new PDPageContentStream(document, page);
			y = 780;
		}

		private void close() throws IOException { if (stream != null) stream.close(); }

		private static List<String> quebrarEstatico(String text, int limit) {
			if (text.length() <= limit) return List.of(text);
			java.util.ArrayList<String> lines = new java.util.ArrayList<>();
			String remaining = text;
			while (remaining.length() > limit) {
				int split = remaining.lastIndexOf(' ', limit);
				if (split <= 0) split = limit;
				lines.add(remaining.substring(0, split));
				remaining = remaining.substring(split).stripLeading();
			}
			if (!remaining.isEmpty()) lines.add(remaining);
			return lines;
		}

		private static String paraWinAnsi(String text) {
			var encoder = Charset.forName("windows-1252").newEncoder();
			StringBuilder supported = new StringBuilder();
			text.codePoints().forEach(codePoint -> {
				String character = new String(Character.toChars(codePoint));
				supported.append(encoder.canEncode(character) ? character : "?");
			});
			return supported.toString();
		}
	}
}
