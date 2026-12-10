package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.domain.model.AppLanguage
import com.example.passagenexpress.core.domain.model.Modalidade
import com.example.passagenexpress.core.domain.model.onibus.LocalOnibus
import com.example.passagenexpress.core.domain.model.PaperWidth
import com.example.passagenexpress.core.domain.model.Porto
import com.example.passagenexpress.core.domain.repository.TotemConfigRepository
import javax.inject.Inject

class CompletarSetupUseCase @Inject constructor(
    private val totemConfigRepository: TotemConfigRepository,
) {
    suspend operator fun invoke(
        subdomain: String,
        porto: Porto?,
        language: AppLanguage,
        pin: String,
        embarcacaoId: Long? = null,
        embarcacaoNome: String = "",
        printerVendorId: Int? = null,
        printerProductId: Int? = null,
        printerPaperWidth: PaperWidth = PaperWidth.MM58,
        modalidades: Set<Modalidade> = setOf(Modalidade.Hidroviario),
        terminal: LocalOnibus? = null,
    ) {
        totemConfigRepository.setSubdomain(subdomain)
        // Ordem importa ao refazer o setup (setupComplete já true): cada gravação emite a config e
        // o app troca entre Setup/Idle por `isOperacional`. Primeiro grava as origens novas, depois
        // as modalidades e só então limpa o que sobrou — nenhum estado intermediário fica inválido.
        if (porto != null) totemConfigRepository.setPorto(porto)
        if (embarcacaoId != null) totemConfigRepository.setEmbarcacao(embarcacaoId, embarcacaoNome)
        if (terminal != null) totemConfigRepository.setTerminal(terminal.slug, terminal.nome)
        totemConfigRepository.setModalidades(modalidades)
        // Sem porto (totem a bordo ou só ônibus) limpa o anterior: refazer o setup não pode deixar
        // o porto/embarcação/terminal de uma configuração antiga filtrando as viagens.
        if (porto == null) totemConfigRepository.clearPorto()
        if (embarcacaoId == null) totemConfigRepository.setEmbarcacao(null, "")
        if (terminal == null) totemConfigRepository.setTerminal("", "")
        if (printerVendorId != null && printerProductId != null) {
            totemConfigRepository.setPrinter(printerVendorId, printerProductId)
        }
        totemConfigRepository.setPrinterPaperWidth(printerPaperWidth)
        totemConfigRepository.setLanguage(language)
        totemConfigRepository.setOperatorPin(pin)
        totemConfigRepository.completeSetup()
    }
}
