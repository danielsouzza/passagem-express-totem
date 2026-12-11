package com.example.passagenexpress.core.printer.escpos

import com.example.passagenexpress.core.domain.model.BilheteMapeado
import com.example.passagenexpress.core.domain.model.BilheteVoucher
import com.example.passagenexpress.core.domain.model.ComprovantePendencia
import com.example.passagenexpress.core.domain.model.PaperWidth
import com.example.passagenexpress.core.printer.escpos.EscPosWriter.Align
import java.time.format.DateTimeFormatter

/**
 * Monta os bytes ESC/POS de um bilhete, espelhando o layout impresso pela web
 * (`feature/print/bilhete-814073 (1).pdf`): logomarca, cabeçalho da agência/empresa, embarcação,
 * trecho, embarque, viagem, tabela de valores, formas de pagamento, passageiros, número do BP-e,
 * PDF417, validação, tributos e observações.
 */
internal object EscPosTicketBuilder {

    /**
     * @param logoRaster bytes ESC/POS da logomarca já rasterizada (baixada pelo printer), ou null.
     * @param paper largura da bobina — define colunas do texto e largura do raster.
     */
    fun build(
        bilhete: BilheteMapeado,
        logoRaster: ByteArray? = null,
        paper: PaperWidth = PaperWidth.MM58,
    ): ByteArray {
        if (bilhete.ehOnibus) return buildOnibus(bilhete, logoRaster, paper)
        val w = EscPosWriter(columns = paper.columns)
        w.reset()

        // --- Logomarca (topo) ---
        logoRaster?.let { w.align(Align.CENTER).raw(it).feed(1) }

        // --- Agência ---
        w.align(Align.CENTER).bold(true)
        bilhete.agencia.nome.ifBlankNull()?.let { w.lineWrapped(it) }
        w.bold(false)
        bilhete.agencia.cnpj.ifBlankNull()?.let { w.lineWrapped("CNPJ: $it") }
        bilhete.agencia.endereco1.ifBlankNull()?.let { w.lineWrapped(it) }
        bilhete.agencia.endereco2.ifBlankNull()?.let { w.lineWrapped(it) }
        w.line()

        // --- Empresa (transportadora) ---
        bilhete.empresa.nome.ifBlankNull()?.let { w.lineWrapped(it) }
        bilhete.empresa.cnpjCpf.ifBlankNull()?.let {
            val ie = bilhete.empresa.ie.ifBlankNull()?.let { ie -> "  IE: $ie" }.orEmpty()
            w.lineWrapped("CNPJ: $it$ie")
        }
        bilhete.empresa.endereco.ifBlankNull()?.let { w.lineWrapped(it) }
        w.lineWrapped("Documento Auxiliar do Bilhete de Passagem Eletronico")
        w.sep()

        // --- Embarcação (destaque) ---
        // Altura dupla só (largura normal): mantém o realce sem estourar as 16 colunas que o
        // dobro de largura deixaria, e quebra em linha quando o nome é longo.
        bilhete.embarcacao.nome.ifBlankNull()?.let {
            w.align(Align.CENTER).bold(true).size(width = 1, height = 2)
            w.lineWrapped(it)
            w.size().bold(false)
        }

        // --- Trecho / Embarque ---
        w.align(Align.CENTER)
        bilhete.trecho.portoOrigem.ifBlankNull()?.let { w.lineWrapped("Porto: $it") }
        w.lineWrapped("Origem: ${bilhete.trecho.municipioOrigem}")
        w.lineWrapped("Destino: ${bilhete.trecho.municipioDestino}")
        w.lineWrapped("Data: ${bilhete.embarque.data}   Horario: ${bilhete.embarque.horario}")
        bilhete.comodo.ifBlankNull()?.let { w.lineWrapped(it) }
        bilhete.viagem.linha.ifBlankNull()?.let { w.lineWrapped("Linha: $it") }
        bilhete.viagem.tipo.ifBlankNull()?.let { w.lineWrapped("Tipo: $it") }
        bilhete.embarque.observacao.ifBlankNull()?.let { w.lineWrapped(it) }
        w.sep()

        // --- Valores ---
        // Linhas dinâmicas na ordem do backend (tarifa, taxas, seguro, SVI = taxa de serviço, ...).
        // Tarifa e taxa de embarque sempre saem; as demais (ex.: `taxaAdicional`, que o backend
        // manda sempre, mesmo "0,00") são omitidas quando zeradas. Os totais vêm prontos do
        // backend (já com seguro e SVI) — nunca são recalculados aqui.
        w.align(Align.LEFT)
        bilhete.valores.linhas
            .filter { it.obrigatoria || !it.zerada }
            .forEach { w.row(it.rotulo, it.valor) }
        bilhete.valores.valorTotal.ifBlankNull()?.let { w.row("Valor Total", it) }
        bilhete.valores.desconto.ifBlankNull()?.let { w.row("Desconto", it) }
        bilhete.valores.valorAPagar.ifBlankNull()?.let {
            w.bold(true).row("Valor a Pagar", it).bold(false)
        }
        w.sep()

        // --- Formas de pagamento ---
        if (bilhete.formasPagamento.isNotEmpty()) {
            w.align(Align.LEFT)
            w.row("FORMA PAGAMENTO", "VALOR PAGO R$")
            bilhete.formasPagamento.forEach { (forma, valor) -> w.row(forma, valor) }
            bilhete.troco.ifBlankNull()?.let { w.row("Troco", it) }
            w.sep()
        }

        // --- Passageiros ---
        w.align(Align.CENTER)
        bilhete.passageiros.forEach { w.lineWrapped(it) }
        if (bilhete.passageiros.isNotEmpty()) w.line()

        // --- Número do bilhete ---
        bilhete.bilhete.ifBlankNull()?.let {
            w.align(Align.CENTER).bold(true).lineWrapped(it).bold(false)
        }
        // Aviso de homologação (ambiente de testes da SEFAZ): sai em destaque logo abaixo do BP-e.
        bilhete.homologacao.ifBlankNull()?.let {
            w.align(Align.CENTER).bold(true).lineWrapped(it).bold(false)
        }

        // --- Consulta pela chave de acesso / avisos fiscais (como o térmico do backend) ---
        w.align(Align.CENTER)
        bilhete.retorno.consulta.ifBlankNull()?.let { w.lineWrapped(it) }
        bilhete.retorno.chaveAcesso.ifBlankNull()?.let { w.bold(true).lineWrapped(agruparChave(it)).bold(false) }
        bilhete.retorno.ambiente.ifBlankNull()?.let { w.bold(true).lineWrapped(it).bold(false) }
        bilhete.retorno.contingencia.ifBlankNull()?.let { w.bold(true).lineWrapped(it).bold(false) }

        // --- PDF417 ---
        // `codigoBarras` (ex.: "PDF417: Yjara Viagens-814073-") é só o rótulo/fonte do barcode;
        // a web não o imprime como texto, então aqui também não — imprimimos só a imagem.
        Pdf417Raster.toRaster(bilhete.pdf417, paper.dots)?.let {
            w.align(Align.CENTER).feed(1).raw(it).feed(1)
        }

        // --- QR do BP-e (consulta SEFAZ): só vem quando o BP-e foi autorizado ---
        val qrWidth = paper.dots * 2 / 3
        QrRaster.toRaster(bilhete.qrcode, qrWidth)?.let {
            w.align(Align.CENTER).feed(1).raw(it).feed(1)
        }

        // --- Rastreio da embarcação: texto em linhas separadas (a URL não quebra no meio) + QR ---
        bilhete.rastreio?.let { r ->
            w.align(Align.CENTER).line()
            w.lineWrapped("Acompanhe a embarcacao em")
            w.lineWrapped(urlExibicao(r.url))
            r.codigo.ifBlankNull()?.let { w.lineWrapped("Codigo de rastreio: $it") }
            QrRaster.toRaster(r.url, paper.dots / 2)?.let { w.raw(it).feed(1) }
        }

        // --- Validação / Tributos ---
        w.align(Align.CENTER)
        bilhete.validacao.ifBlankNull()?.let { w.line().lineWrapped(it) }
        bilhete.tributos.ifBlankNull()?.let { w.line().bold(true).lineWrapped(it).bold(false) }

        // --- Observações ---
        if (bilhete.observacoes.isNotEmpty()) {
            w.align(Align.CENTER).line()
            bilhete.observacoes.forEach { w.lineWrapped(it) }
        }

        w.cut()

        // --- Voucher de parceiro (opcional): impresso depois do bilhete, em corte próprio ---
        bilhete.voucher?.let { writeVoucher(w, it, paper) }
        return w.bytes()
    }

    /**
     * DABPE rodoviário (bilhete de ônibus da ClickBus), no layout do BP-e da viação: agência,
     * viação emitente, QR de embarque ("Check-in"), trecho/horário/poltrona, valores, chave de
     * acesso, passageiro, número do BP-e, QR do BP-e (SEFAZ) e tributos. Um cupom por poltrona.
     */
    private fun buildOnibus(bilhete: BilheteMapeado, logoRaster: ByteArray?, paper: PaperWidth): ByteArray {
        val w = EscPosWriter(columns = paper.columns)
        val qrWidth = paper.dots * 2 / 3
        w.reset()

        logoRaster?.let { w.align(Align.CENTER).raw(it).feed(1) }

        // --- Agência que vendeu ---
        w.align(Align.CENTER)
        bilhete.agencia.nome.ifBlankNull()?.let { w.bold(true).lineWrapped(it).bold(false) }
        bilhete.agencia.cnpj.ifBlankNull()?.let { w.lineWrapped("CNPJ: $it") }
        bilhete.agencia.endereco.ifBlankNull()?.let { w.lineWrapped(it) }
        w.sep()

        // --- Viação emitente ---
        w.align(Align.CENTER)
        bilhete.empresa.nome.ifBlankNull()?.let { w.bold(true).lineWrapped(it).bold(false) }
        bilhete.empresa.cnpjCpf.ifBlankNull()?.let {
            val ie = bilhete.empresa.ie.ifBlankNull()?.let { ie -> "  IE: $ie" }.orEmpty()
            w.lineWrapped("CNPJ: $it$ie")
        }
        bilhete.empresa.endereco.ifBlankNull()?.let { w.lineWrapped(it) }
        w.lineWrapped("Documento Auxiliar do Bilhete de Passagem Eletronico")
        w.sep()

        // --- QR de embarque (Monitriip) ---
        QrRaster.toRaster(bilhete.qrcodeEmbarque, qrWidth)?.let {
            w.align(Align.CENTER).bold(true).line("Check-in").bold(false).raw(it).feed(1)
        }

        // --- Viagem ---
        val onibus = bilhete.onibus
        w.align(Align.CENTER)
        w.bold(true)
        w.lineWrapped("Origem: ${bilhete.trecho.portoOrigem.ifBlank { bilhete.trecho.municipioOrigem }}")
        w.lineWrapped("Destino: ${bilhete.trecho.portoDestino.ifBlank { bilhete.trecho.municipioDestino }}")
        w.bold(false)
        w.lineWrapped("Data: ${bilhete.embarque.data}   Horario: ${bilhete.embarque.horario}")
        val plataforma = onibus?.plataforma.ifBlankNull() ?: "--"
        bilhete.comodo.ifBlankNull()?.let {
            w.bold(true).size(width = 1, height = 2).lineWrapped(it).size().bold(false)
        }
        w.lineWrapped("Plataforma: $plataforma")
        onibus?.prefixo.ifBlankNull()?.let { w.lineWrapped("Prefixo: $it") }
        bilhete.viagem.linha.ifBlankNull()?.let { w.lineWrapped("Linha: $it") }
        (onibus?.classe.ifBlankNull() ?: bilhete.viagem.tipo.ifBlankNull())?.let { w.lineWrapped("Tipo: $it") }
        w.sep()

        // --- Valores (prontos do backend, na ordem recebida) ---
        w.align(Align.LEFT)
        bilhete.valores.linhas
            .filter { it.obrigatoria || !it.zerada }
            .forEach { w.row("${it.rotulo} R$", it.valor) }
        bilhete.valores.valorTotal.ifBlankNull()?.let { w.row("Valor total R$", it) }
        bilhete.valores.desconto.ifBlankNull()?.let { w.row("Desconto R$", it) }
        bilhete.valores.valorAPagar.ifBlankNull()?.let {
            w.bold(true).row("Valor a pagar R$", it).bold(false)
        }
        if (bilhete.formasPagamento.isNotEmpty()) {
            w.row("FORMA PAGAMENTO", "VALOR PAGO R$")
            bilhete.formasPagamento.forEach { (forma, valor) -> w.row(forma, valor) }
        }
        w.sep()

        // --- Consulta / chave de acesso ---
        w.align(Align.CENTER)
        bilhete.retorno.consulta.ifBlankNull()?.let { w.lineWrapped(it) }
        bilhete.retorno.chaveAcesso.ifBlankNull()?.let { w.bold(true).lineWrapped(agruparChave(it)).bold(false) }
        bilhete.retorno.ambiente.ifBlankNull()?.let { w.bold(true).lineWrapped(it).bold(false) }
        bilhete.retorno.contingencia.ifBlankNull()?.let { w.bold(true).lineWrapped(it).bold(false) }
        w.line()

        // --- Passageiro / comprador / desconto ---
        bilhete.passageiros.forEach { w.lineWrapped(it) }
        bilhete.comprador.ifBlankNull()?.let { w.lineWrapped(it) }
        bilhete.convenio.ifBlankNull()?.let { w.lineWrapped(it) }

        // --- BP-e (número, série, autorização) + protocolo (vem em observacoes) ---
        bilhete.bilhete.ifBlankNull()?.let { w.line().bold(true).lineWrapped(it).bold(false) }
        bilhete.observacoes.forEach { w.lineWrapped(it) }

        // --- QR do BP-e (consulta SEFAZ) ---
        QrRaster.toRaster(bilhete.qrcode, qrWidth)?.let {
            w.align(Align.CENTER).feed(1).raw(it).feed(1)
        }

        // --- Tributos ---
        w.align(Align.CENTER)
        bilhete.tributos.ifBlankNull()?.let { w.lineWrapped(it) }

        w.cut()
        return w.bytes()
    }

    /** URL sem esquema nem query, como `Embarcacao::urlRastreioExibicao` do backend. */
    private fun urlExibicao(url: String): String = runCatching {
        val uri = java.net.URI(url)
        val porta = if (uri.port != -1) ":${uri.port}" else ""
        (uri.host.orEmpty() + porta + uri.path.orEmpty()).ifBlank { url }
    }.getOrDefault(url)

    /** Chave de acesso em blocos de 4 dígitos (como no DABPE), quebrando entre blocos. */
    private fun agruparChave(chave: String): String {
        val digitos = chave.filterNot { it.isWhitespace() }
        return digitos.chunked(4).joinToString(" ")
    }

    /** Voucher de parceria, no layout do térmico do backend (`Impressora::imprimirVoucherBPe`). */
    private fun writeVoucher(w: EscPosWriter, v: BilheteVoucher, paper: PaperWidth) {
        w.align(Align.CENTER)
        w.line("VOUCHER DE PARCERIA")
        v.parceiro.ifBlankNull()?.let { w.bold(true).size(width = 1, height = 2).lineWrapped(it).size().bold(false) }
        v.parceiroEndereco.ifBlankNull()?.let { w.lineWrapped(it) }
        v.parceiroTelefone.ifBlankNull()?.let { w.lineWrapped("Tel: $it") }
        w.sep()
        w.line("CODIGO DO PARCEIRO")
        v.codigo.ifBlankNull()?.let { w.bold(true).size(width = 2, height = 2).lineWrapped(it).size().bold(false) }
        w.sep()
        w.lineWrapped("Apresente este voucher ao parceiro para receber seu desconto.")
        w.sep()
        w.align(Align.LEFT)
        if (v.passageiro.isNotBlank() || v.passageiroDoc.isNotBlank()) {
            w.bold(true).line("DADOS DO PASSAGEIRO").bold(false)
            v.passageiro.ifBlankNull()?.let { w.lineWrapped("Passageiro: $it") }
            v.passageiroDoc.ifBlankNull()?.let { w.lineWrapped("Documento: $it") }
        }
        w.bold(true).line("DADOS DA PASSAGEM").bold(false)
        v.trecho.ifBlankNull()?.let { w.lineWrapped("Trecho: $it") }
        v.data.ifBlankNull()?.let { w.lineWrapped("Data/Hora: $it") }
        v.nbpe.ifBlankNull()?.let { w.lineWrapped("BP-e N: $it") }
        v.barcode.ifBlankNull()?.let { code ->
            w.sep()
            w.align(Align.CENTER)
            if (code.startsWith("data:image", ignoreCase = true)) {
                Pdf417Raster.toRaster(code, paper.dots)?.let { w.feed(1).raw(it).feed(1) }
            } else {
                // Código da emissão, lido pelo parceiro no Validador.
                w.raw(code128(code)).line()
            }
        }
        w.sep()
        w.align(Align.LEFT)
        w.lineWrapped("* Apresente este voucher (impresso ou digital) no estabelecimento parceiro indicado acima para receber o beneficio.")
        w.lineWrapped("* Cupom pessoal e intransferivel, vinculado exclusivamente a esta passagem.")
        w.cut()
    }

    /**
     * CODE128 nativo (`GS k 73`), set B, texto embaixo. Largura 2: na 3 (padrão) um "VC-XXXXXXXX"
     * passa dos 384 pontos da bobina de 58mm e sai cortado, como já visto no backend.
     */
    private fun code128(texto: String): ByteArray {
        val dados = ("{B" + EscPosWriter.toAscii(texto)).toByteArray(Charsets.US_ASCII)
        val out = java.io.ByteArrayOutputStream()
        out.write(byteArrayOf(0x1D, 0x68, 60)) // altura
        out.write(byteArrayOf(0x1D, 0x77, 2)) // largura do módulo
        out.write(byteArrayOf(0x1D, 0x48, 2)) // texto legível embaixo
        out.write(byteArrayOf(0x1D, 0x6B, 73, dados.size.toByte()))
        out.write(dados)
        return out.toByteArray()
    }

    /**
     * Comprovante de atendimento pendente (a maquininha falhou e o pagamento ficou indefinido):
     * título, código do pedido em destaque, data/hora e a orientação de ir à agência ao lado.
     * Sem detalhe técnico — o motivo vai só para o logcat.
     */
    fun buildComprovantePendencia(
        comprovante: ComprovantePendencia,
        paper: PaperWidth = PaperWidth.MM58,
    ): ByteArray {
        val w = EscPosWriter(columns = paper.columns)
        w.reset()
        w.align(Align.CENTER).bold(true).line("Passagem Express").bold(false)
        w.sep()
        w.align(Align.CENTER).bold(true).size(width = 1, height = 2)
        w.lineWrapped("ATENDIMENTO PENDENTE")
        w.size().bold(false)
        w.sep()
        w.align(Align.CENTER).line("Pedido")
        w.bold(true).size(width = 2, height = 2).line(comprovante.codigoPedido)
        w.size().bold(false)
        w.line(comprovante.emitidoEm.format(DATA_HORA))
        w.sep()
        w.align(Align.CENTER)
        w.lineWrapped("Nao foi possivel confirmar o pagamento na maquininha.")
        w.line()
        w.bold(true)
        w.lineWrapped("Dirija-se a agencia ao lado para finalizar o atendimento.")
        w.bold(false)
        w.line()
        w.lineWrapped("Apresente este comprovante. Nao pague novamente no totem.")
        w.cut()
        return w.bytes()
    }

    private val DATA_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

    /** Ticket de teste curto (botão "Testar impressão" no setup). */
    fun buildTest(paper: PaperWidth = PaperWidth.MM58): ByteArray {
        val w = EscPosWriter(columns = paper.columns)
        w.reset()
        w.align(Align.CENTER).bold(true).size(2, 2).line("TESTE")
        w.size().bold(false)
        w.line("Passagem Express")
        w.lineWrapped("Impressora configurada com sucesso.")
        w.line("Acentuacao: cao, coracao, ja")
        w.sep()
        w.align(Align.LEFT)
        w.row("Tarifa", "121,00")
        w.row("Taxa de Embarque", "5,00")
        w.row("Seguro", "6,05")
        w.row("Taxa de serviço", "2,42")
        w.row("Valor Total", "134,47")
        w.cut()
        return w.bytes()
    }

    // ---- helpers de layout (adaptam-se às colunas da bobina) ----

    /** Linha "label .... valor" preenchida até a largura ([EscPosWriter.columns]). */
    private fun EscPosWriter.row(label: String, value: String): EscPosWriter {
        val v = value.trim()
        val space = (columns - label.length - v.length).coerceAtLeast(1)
        return line(label + " ".repeat(space) + v)
    }

    private fun EscPosWriter.sep(): EscPosWriter =
        align(Align.LEFT).line("-".repeat(columns))

    /** Quebra texto em linhas de no máximo [EscPosWriter.columns] respeitando palavras. */
    private fun EscPosWriter.lineWrapped(text: String): EscPosWriter {
        val words = text.trim().split(Regex("\\s+"))
        val sb = StringBuilder()
        for (word in words) {
            when {
                sb.isEmpty() -> sb.append(word)
                sb.length + 1 + word.length <= columns -> sb.append(' ').append(word)
                else -> {
                    line(sb.toString())
                    sb.setLength(0)
                    sb.append(word)
                }
            }
            // Palavra maior que a linha: quebra dura.
            while (sb.length > columns) {
                line(sb.substring(0, columns))
                val rest = sb.substring(columns)
                sb.setLength(0)
                sb.append(rest)
            }
        }
        if (sb.isNotEmpty()) line(sb.toString())
        return this
    }

    private fun String?.ifBlankNull(): String? = this?.takeIf { it.isNotBlank() }
}
