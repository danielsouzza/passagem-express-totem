package com.example.passagenexpress.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.passagenexpress.core.domain.model.AppLanguage
import com.example.passagenexpress.core.domain.model.MetodoPagamento
import com.example.passagenexpress.core.domain.model.Modalidade
import com.example.passagenexpress.core.domain.model.PaperWidth
import com.example.passagenexpress.core.domain.model.Porto
import com.example.passagenexpress.core.domain.model.TotemConfig
import com.example.passagenexpress.core.domain.repository.TotemConfigRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TotemConfigDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : TotemConfigRepository {

    override val config: Flow<TotemConfig> = dataStore.data.map { prefs ->
        TotemConfig(
            subdomain = prefs[Keys.Subdomain].orEmpty(),
            portoId = prefs[Keys.PortoId] ?: 0L,
            portoSlug = prefs[Keys.PortoSlug].orEmpty(),
            portoNome = prefs[Keys.PortoNome].orEmpty(),
            municipioCodigo = prefs[Keys.MunicipioCodigo].orEmpty(),
            municipioNome = prefs[Keys.MunicipioNome].orEmpty(),
            defaultLanguage = prefs[Keys.Language]
                ?.let { tag -> AppLanguage.entries.firstOrNull { it.tag == tag } }
                ?: AppLanguage.PtBr,
            setupComplete = prefs[Keys.SetupComplete] ?: false,
            printerVendorId = prefs[Keys.PrinterVendorId],
            printerProductId = prefs[Keys.PrinterProductId],
            printerPaperWidth = prefs[Keys.PrinterPaperWidth]
                ?.let { name -> PaperWidth.entries.firstOrNull { it.name == name } }
                ?: PaperWidth.MM58,
            operatorPin = prefs[Keys.OperatorPin].orEmpty(),
            embarcacaoId = prefs[Keys.EmbarcacaoId],
            embarcacaoNome = prefs[Keys.EmbarcacaoNome].orEmpty(),
            isSuper = prefs[Keys.IsSuper] ?: false,
            agente = prefs[Keys.Agente].orEmpty(),
            origemQr = prefs[Keys.OrigemQr].orEmpty(),
            // Ausente (totens anteriores ao ônibus) = só hidroviário.
            modalidades = prefs[Keys.Modalidades]
                ?.split(',')
                ?.mapNotNull { Modalidade.fromKey(it.trim()) }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: setOf(Modalidade.Hidroviario),
            terminalSlug = prefs[Keys.TerminalSlug].orEmpty(),
            terminalNome = prefs[Keys.TerminalNome].orEmpty(),
            // Modalidade sem chave (totens anteriores à configuração) fica fora do mapa = padrão,
            // todos os meios que o fluxo suporta (ver TotemConfig.metodosPagamento).
            metodosPagamentoPorModalidade = Modalidade.entries.mapNotNull { modalidade ->
                prefs[Keys.metodosPagamento(modalidade)]
                    ?.split(',')
                    ?.mapNotNull { MetodoPagamento.fromKey(it.trim()) }
                    ?.toSet()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { modalidade to it }
            }.toMap(),
        )
    }

    override suspend fun setSubdomain(subdomain: String) {
        dataStore.edit { it[Keys.Subdomain] = subdomain }
    }

    override suspend fun setSuper(isSuper: Boolean) {
        dataStore.edit { it[Keys.IsSuper] = isSuper }
    }

    override suspend fun setPorto(porto: Porto) {
        dataStore.edit {
            it[Keys.PortoId] = porto.id
            it[Keys.PortoSlug] = porto.slug
            it[Keys.PortoNome] = porto.nome
            it[Keys.MunicipioCodigo] = porto.municipioCodigo
            it[Keys.MunicipioNome] = porto.municipioNome
        }
    }

    override suspend fun clearPorto() {
        dataStore.edit {
            it.remove(Keys.PortoId)
            it.remove(Keys.PortoSlug)
            it.remove(Keys.PortoNome)
            it.remove(Keys.MunicipioCodigo)
            it.remove(Keys.MunicipioNome)
        }
    }

    override suspend fun setEmbarcacao(id: Long?, nome: String) {
        dataStore.edit {
            if (id == null) {
                it.remove(Keys.EmbarcacaoId)
                it.remove(Keys.EmbarcacaoNome)
            } else {
                it[Keys.EmbarcacaoId] = id
                it[Keys.EmbarcacaoNome] = nome
            }
        }
    }

    override suspend fun setPrinter(vendorId: Int, productId: Int) {
        dataStore.edit {
            it[Keys.PrinterVendorId] = vendorId
            it[Keys.PrinterProductId] = productId
        }
    }

    override suspend fun setPrinterPaperWidth(paperWidth: PaperWidth) {
        dataStore.edit { it[Keys.PrinterPaperWidth] = paperWidth.name }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.Language] = language.tag }
    }

    override suspend fun setOperatorPin(pin: String) {
        dataStore.edit { it[Keys.OperatorPin] = pin }
    }

    override suspend fun setOrigemVenda(agente: String, qr: String) {
        dataStore.edit {
            agente.trim().ifEmpty { null }?.let { v -> it[Keys.Agente] = v } ?: it.remove(Keys.Agente)
            qr.trim().ifEmpty { null }?.let { v -> it[Keys.OrigemQr] = v } ?: it.remove(Keys.OrigemQr)
        }
    }

    override suspend fun setModalidades(modalidades: Set<Modalidade>) {
        if (modalidades.isEmpty()) return // nunca deixa o totem sem modalidade
        dataStore.edit { it[Keys.Modalidades] = modalidades.joinToString(",") { m -> m.key } }
    }

    override suspend fun setTerminal(slug: String, nome: String) {
        dataStore.edit {
            if (slug.isBlank()) {
                it.remove(Keys.TerminalSlug)
                it.remove(Keys.TerminalNome)
            } else {
                it[Keys.TerminalSlug] = slug
                it[Keys.TerminalNome] = nome
            }
        }
    }

    override suspend fun setMetodosPagamento(porModalidade: Map<Modalidade, Set<MetodoPagamento>>) {
        // Pelo menos um meio por modalidade: conjunto vazio não sobrescreve o valor salvo.
        val validos = porModalidade.filterValues { it.isNotEmpty() }
        if (validos.isEmpty()) return
        dataStore.edit { prefs ->
            validos.forEach { (modalidade, metodos) ->
                prefs[Keys.metodosPagamento(modalidade)] = metodos.joinToString(",") { m -> m.key }
            }
        }
    }

    override suspend fun completeSetup() {
        dataStore.edit { it[Keys.SetupComplete] = true }
    }

    override suspend fun resetSetup() {
        dataStore.edit { it.clear() }
    }

    private object Keys {
        val Subdomain = stringPreferencesKey("totem_subdomain")
        val PortoId = longPreferencesKey("totem_porto_id")
        val PortoSlug = stringPreferencesKey("totem_porto_slug")
        val PortoNome = stringPreferencesKey("totem_porto_nome")
        val MunicipioCodigo = stringPreferencesKey("totem_municipio_codigo")
        val MunicipioNome = stringPreferencesKey("totem_municipio_nome")
        val Language = stringPreferencesKey("totem_language")
        val SetupComplete = booleanPreferencesKey("totem_setup_complete")
        val PrinterVendorId = intPreferencesKey("totem_printer_vendor_id")
        val PrinterProductId = intPreferencesKey("totem_printer_product_id")
        val PrinterPaperWidth = stringPreferencesKey("totem_printer_paper_width")
        val OperatorPin = stringPreferencesKey("totem_operator_pin")
        val EmbarcacaoId = longPreferencesKey("totem_embarcacao_id")
        val EmbarcacaoNome = stringPreferencesKey("totem_embarcacao_nome")
        val IsSuper = booleanPreferencesKey("totem_is_super")
        val Agente = stringPreferencesKey("totem_agente")
        val OrigemQr = stringPreferencesKey("totem_origem_qr")
        val Modalidades = stringPreferencesKey("totem_modalidades")
        val TerminalSlug = stringPreferencesKey("totem_terminal_slug")
        val TerminalNome = stringPreferencesKey("totem_terminal_nome")
        private val MetodosPagamentoHidroviario = stringPreferencesKey("totem_metodos_pagamento_hidroviario")
        private val MetodosPagamentoRodoviario = stringPreferencesKey("totem_metodos_pagamento_rodoviario")

        /** Uma chave por modalidade (valor: keys de [MetodoPagamento] separadas por vírgula). */
        fun metodosPagamento(modalidade: Modalidade): Preferences.Key<String> = when (modalidade) {
            Modalidade.Hidroviario -> MetodosPagamentoHidroviario
            Modalidade.Rodoviario -> MetodosPagamentoRodoviario
        }
    }
}
