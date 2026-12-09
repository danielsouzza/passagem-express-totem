package com.example.passagenexpress.core.domain.model.onibus

/**
 * Terminal rodoviário (`GET api/onibus/terminais`). Cada item vira até duas opções de escolha,
 * como no site (`CardFilter.vue`): o terminal específico ([slug]) e "Todos os terminais de
 * {cidade}" ([slugTodasEstacoes]). O slug escolhido é o que vai em `from`/`to` na busca.
 */
data class Terminal(
    val id: Long,
    val nome: String,
    val uf: String,
    val cidade: String,
    /** Nome do terminal específico (ex.: "São Paulo - Rodoviária do Tietê"); null = item agregado. */
    val terminal: String?,
    val slug: String,
    val slugTodasEstacoes: String,
)

/** Uma opção selecionável de origem/destino: o slug que vai para a API + o rótulo exibido. */
data class LocalOnibus(
    val slug: String,
    val nome: String,
    /** Terminal principal (rodoviária) de uma cidade com vários terminais — opção padrão do grupo. */
    val principal: Boolean = false,
)

/**
 * Achata a lista de terminais nas opções exibidas, agrupando por cidade (na ordem em que as
 * cidades aparecem), sem repetir slugs:
 * - **cidade com 1 terminal** → uma opção só, rotulada com a cidade ("Santarém - PA"), usando o
 *   slug do terminal (ou o slug do item da cidade; o "-todos" só em último caso);
 * - **cidade com 2+ terminais** → o terminal principal (rodoviária) em 1º lugar e marcado como
 *   [LocalOnibus.principal], depois os demais terminais, e por fim "Todos os terminais de {cidade}".
 */
fun List<Terminal>.toOpcoes(todosLabel: (cidade: String, uf: String) -> String): List<LocalOnibus> {
    val vistos = mutableSetOf<String>()
    val opcoes = mutableListOf<LocalOnibus>()
    val grupos = groupBy { cidadeKey(it) }
    for ((_, doGrupo) in grupos) {
        val primeiro = doGrupo.first()
        // Terminais específicos (com nome), sem repetir slug.
        val especificos = doGrupo
            .filter { !it.terminal.isNullOrBlank() && it.slug.isNotBlank() }
            .distinctBy { it.slug }
        val slugTodos = doGrupo.firstOrNull { it.slugTodasEstacoes.isNotBlank() }?.slugTodasEstacoes.orEmpty()
        when {
            especificos.size <= 1 -> {
                // Slug próprio da cidade antes do "-todos": o "-todos" inclui distritos/terminais
                // vizinhos (ex.: itaituba-pa-todos traz Moraes de Almeida). O site usa o slug.
                val slug = especificos.firstOrNull()?.slug
                    ?: doGrupo.firstOrNull { it.slug.isNotBlank() }?.slug
                    ?: slugTodos
                if (slug.isNotBlank() && vistos.add(slug)) {
                    opcoes += LocalOnibus(slug, rotuloCidade(primeiro))
                }
            }
            else -> {
                val principal = especificos.firstOrNull { ehRodoviaria(it.terminal.orEmpty()) } ?: especificos.first()
                val ordenados = listOf(principal) + especificos.filter { it !== principal }
                for (t in ordenados) {
                    if (vistos.add(t.slug)) {
                        opcoes += LocalOnibus(t.slug, t.terminal.orEmpty(), principal = t === principal)
                    }
                }
                if (slugTodos.isNotBlank() && vistos.add(slugTodos)) {
                    opcoes += LocalOnibus(slugTodos, todosLabel(primeiro.cidade, primeiro.uf))
                }
            }
        }
    }
    return opcoes
}

private fun cidadeKey(t: Terminal): String =
    t.slugTodasEstacoes.ifBlank { "${t.cidade.trim().lowercase()}|${t.uf.trim().lowercase()}" }

/** "Cidade - UF" (ou só a cidade, sem UF; ou o nome cru, sem cidade). */
private fun rotuloCidade(t: Terminal): String = when {
    t.cidade.isBlank() -> t.terminal?.takeIf { it.isNotBlank() } ?: t.nome
    t.uf.isBlank() -> t.cidade
    else -> "${t.cidade} - ${t.uf}"
}

/** Terminal principal da cidade: o que se chama "Rodoviária"/"Terminal Rodoviário". */
private fun ehRodoviaria(nome: String): Boolean {
    val n = java.text.Normalizer.normalize(nome, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase()
    return "rodoviari" in n
}
