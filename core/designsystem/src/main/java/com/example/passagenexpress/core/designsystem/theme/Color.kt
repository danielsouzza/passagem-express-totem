package com.example.passagenexpress.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Cores da marca Passagem Express, extraídas do logo: azul do "E" (primária — botões, seleção,
 * links), laranja do balão (destaques/selos) e ferrugem da ponta do balão (detalhes).
 * Laranja não serve de fundo pra texto branco (contraste baixo): em cima dele, usar [Ink].
 */
object TotemPalette {
    val BrandBlue = Color(0xFF0311CA)
    val BrandOrange = Color(0xFFFF9100)
    val BrandRust = Color(0xFFD34204)

    val Accent = BrandBlue
    val AccentDeep = Color(0xFF020C8F)
    val AccentSoft = Color(0xFFB3B8F0)
    val AccentTint = Color(0x1A0311CA)

    /** Cards de modalidade da home (layout do Figma): fundo + cor do texto do botão branco. */
    val BoatCard = Color(0xFF111BBC)
    val BoatCardInk = Color(0xFF121DBC)
    /** Vermelho da Top Passagens (parceira do ônibus). Branco nele passa AA para texto grande. */
    val BusCard = Color(0xFFFF0000)
    val BusCardInk = Color(0xFFC40000)

    /** Laranja da marca para destaques (selos, indicadores). */
    val Highlight = BrandOrange
    val HighlightTint = Color(0x26FF9100)
    /** Laranja escurecido p/ texto sobre [HighlightTint] (contraste legível). */
    val HighlightInk = Color(0xFF9A4A00)

    val Ink = Color(0xFF1A1814)
    val Ink2 = Color(0xFF4A4640)
    // Texto secundário: #5F5A52 (≈6,4:1 sobre o papel). O antigo #8A857C não passava em AA.
    val InkMuted = Color(0xFF5F5A52)
    val InkSoft = Color(0xFFC7C2B8)
    val Hairline = Color(0xFFE8E4DC)
    // Borda de controles interativos (inputs, cards tocáveis, pílulas): ≥3:1 sobre o papel.
    // Hairline fica só para divisórias.
    val Outline = Color(0xFFC2BDB3)
    // Etapa pendente da barra de progresso.
    val ProgressPending = Color(0xFFD6D1C7)
    val Paper = Color(0xFFFFFFFF)
    val PaperWarm = Color(0xFFFAF7F0)
    val PaperDim = Color(0xFFF4F0E6)

    val Bezel = Color(0xFF14110D)
    val BezelEdge = Color(0xFF2A2520)

    val Primary = Accent
    val PrimaryDark = AccentDeep
    val PrimaryLight = AccentSoft
    val Primary50 = AccentTint
    val Primary100 = Color(0xFFD9DBF7)
    val Primary700 = AccentDeep

    val Success = Color(0xFF2E7D32)
    val SuccessLight = Color(0xFFD7EAD8)
    val Error = Color(0xFFC24714)
    val ErrorLight = Color(0xFFF6DDD0)
    val Warning = Color(0xFFEF6C00)
    val WarningLight = Color(0xFFFCEBD5)
    val WarningDark = Color(0xFF8A3F00)

    val Neutral0 = Paper
    val Neutral50 = PaperWarm
    val Neutral100 = PaperDim
    val Neutral200 = Hairline
    val Neutral300 = InkSoft
    val Neutral400 = Color(0xFFAFA89E)
    val Neutral500 = InkMuted
    val Neutral700 = Ink2
    val Neutral900 = Ink
}
