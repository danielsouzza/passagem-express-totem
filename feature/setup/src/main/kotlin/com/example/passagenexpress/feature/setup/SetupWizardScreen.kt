package com.example.passagenexpress.feature.setup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.passagenexpress.core.designsystem.component.TotemAlphaKeypad
import com.example.passagenexpress.core.designsystem.component.TotemCard
import com.example.passagenexpress.core.designsystem.component.TotemEqualHeightGrid
import com.example.passagenexpress.core.designsystem.component.TotemErrorState
import com.example.passagenexpress.core.designsystem.component.TotemInputField
import com.example.passagenexpress.core.designsystem.component.TotemLoading
import com.example.passagenexpress.core.designsystem.component.TotemNumericKeypad
import com.example.passagenexpress.core.designsystem.component.TotemPrimaryButton
import com.example.passagenexpress.core.designsystem.component.TotemScreenScaffold
import com.example.passagenexpress.core.designsystem.component.TotemSecondaryButton
import com.example.passagenexpress.core.designsystem.theme.TotemTheme
import com.example.passagenexpress.core.domain.model.AppLanguage
import com.example.passagenexpress.core.domain.model.Embarcacao
import com.example.passagenexpress.core.domain.model.Modalidade
import com.example.passagenexpress.core.domain.model.onibus.LocalOnibus
import com.example.passagenexpress.core.domain.model.onibus.toOpcoes
import com.example.passagenexpress.core.domain.model.PaperWidth
import com.example.passagenexpress.core.domain.model.Porto

@Composable
fun SetupWizardScreen(
    onSetupCompleted: () -> Unit,
    viewModel: SetupWizardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.completed) {
        if (state.completed) onSetupCompleted()
    }

    SetupWizardContent(
        state = state,
        onAdvanceFromSubdomain = viewModel::onAdvanceFromSubdomain,
        onModalidadeToggled = viewModel::onModalidadeToggled,
        onAdvanceFromModalidade = viewModel::onAdvanceFromModalidade,
        onTerminalSelected = viewModel::onTerminalSelected,
        onTerminalQueryClear = viewModel::onTerminalQueryClear,
        onRetryTerminais = viewModel::onRetryTerminais,
        onAdvanceFromTerminal = viewModel::onAdvanceFromTerminal,
        onRetryPortos = viewModel::onRetryPortos,
        onPortoSearchChange = viewModel::onPortoSearchChange,
        onPortoSelected = viewModel::onPortoSelected,
        onAdvanceFromPorto = viewModel::onAdvanceFromPorto,
        onRetryEmbarcacoes = viewModel::onRetryEmbarcacoes,
        onEmbarcacaoSearchChange = viewModel::onEmbarcacaoSearchChange,
        onEmbarcacaoSelected = viewModel::onEmbarcacaoSelected,
        onAdvanceFromEmbarcacao = viewModel::onAdvanceFromEmbarcacao,
        onRefreshPrinters = viewModel::refreshPrinters,
        onPrinterSelected = viewModel::onPrinterSelected,
        onPaperWidthSelected = viewModel::onPaperWidthSelected,
        onTestPrint = viewModel::onTestPrint,
        onAdvanceFromPrinter = viewModel::onAdvanceFromPrinter,
        onLanguageSelected = viewModel::onLanguageSelected,
        onAdvanceFromLanguage = viewModel::onAdvanceFromLanguage,
        onBack = viewModel::onBack,
        onFinish = viewModel::onFinish,
        onOpenKeypad = viewModel::onOpenKeypad,
        onKeypadChar = viewModel::onKeypadChar,
        onKeypadBackspace = viewModel::onKeypadBackspace,
        onCloseKeypad = viewModel::onCloseKeypad,
        onUnlockSubmit = viewModel::onUnlockSubmit,
    )
}

@Composable
private fun SetupWizardContent(
    state: SetupWizardUiState,
    onAdvanceFromSubdomain: () -> Unit,
    onModalidadeToggled: (Modalidade) -> Unit,
    onAdvanceFromModalidade: () -> Unit,
    onTerminalSelected: (LocalOnibus) -> Unit,
    onTerminalQueryClear: () -> Unit,
    onRetryTerminais: () -> Unit,
    onAdvanceFromTerminal: () -> Unit,
    onRetryPortos: () -> Unit,
    onPortoSearchChange: (String) -> Unit,
    onPortoSelected: (Porto) -> Unit,
    onAdvanceFromPorto: () -> Unit,
    onRetryEmbarcacoes: () -> Unit,
    onEmbarcacaoSearchChange: (String) -> Unit,
    onEmbarcacaoSelected: (Embarcacao) -> Unit,
    onAdvanceFromEmbarcacao: () -> Unit,
    onRefreshPrinters: () -> Unit,
    onPrinterSelected: (com.example.passagenexpress.core.domain.printer.UsbPrinterDevice) -> Unit,
    onPaperWidthSelected: (PaperWidth) -> Unit,
    onTestPrint: () -> Unit,
    onAdvanceFromPrinter: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onAdvanceFromLanguage: () -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    onOpenKeypad: (SetupKeypadField) -> Unit,
    onKeypadChar: (Char) -> Unit,
    onKeypadBackspace: () -> Unit,
    onCloseKeypad: () -> Unit,
    onUnlockSubmit: () -> Unit = {},
) {
    if (state.loading) {
        TotemScreenScaffold(showCancel = false) { TotemLoading() }
        return
    }
    if (state.locked) {
        UnlockGate(
            state = state,
            onOpenKeypad = { onOpenKeypad(SetupKeypadField.Unlock) },
            onChar = onKeypadChar,
            onBackspace = onKeypadBackspace,
            onCloseKeypad = onCloseKeypad,
            onSubmit = onUnlockSubmit,
        )
        return
    }
    val titleRes = when (state.step) {
        SetupStep.Subdomain -> R.string.setup_step_subdomain_title
        SetupStep.Modalidade -> R.string.setup_step_modalidade_title
        SetupStep.Porto -> R.string.setup_step_porto_title
        SetupStep.Embarcacao -> R.string.setup_step_embarcacao_title
        SetupStep.Terminal -> R.string.setup_step_terminal_title
        SetupStep.Printer -> R.string.setup_step_printer_title
        SetupStep.Language -> R.string.setup_step_language_title
        SetupStep.Pin -> R.string.setup_step_pin_title
    }
    val subtitleRes = when (state.step) {
        SetupStep.Subdomain -> R.string.setup_step_subdomain_subtitle
        SetupStep.Modalidade -> R.string.setup_step_modalidade_subtitle
        SetupStep.Porto -> R.string.setup_step_porto_subtitle
        SetupStep.Embarcacao -> R.string.setup_step_embarcacao_subtitle
        SetupStep.Terminal -> R.string.setup_step_terminal_subtitle
        SetupStep.Printer -> R.string.setup_step_printer_subtitle
        SetupStep.Language -> R.string.setup_step_language_subtitle
        SetupStep.Pin -> R.string.setup_step_pin_subtitle
    }

    val stepIcon = when (state.step) {
        SetupStep.Subdomain -> Icons.Filled.Business
        SetupStep.Modalidade -> Icons.Filled.ConfirmationNumber
        SetupStep.Porto -> Icons.Filled.Anchor
        SetupStep.Embarcacao -> Icons.Filled.DirectionsBoat
        SetupStep.Terminal -> Icons.Filled.DirectionsBus
        SetupStep.Printer -> Icons.Filled.Print
        SetupStep.Language -> Icons.Filled.Language
        SetupStep.Pin -> Icons.Filled.Lock
    }

    // Mesmo cabeçalho das etapas da venda: chip "Etapa x de y" + barra de progresso + ícone/título.
    TotemScreenScaffold(
        step = state.steps.indexOf(state.step) + 1,
        totalSteps = state.steps.size,
        icon = stepIcon,
        title = stringRes(titleRes),
        subtitle = stringRes(subtitleRes),
        footer = {
            WizardFooter(
                state = state,
                onBack = onBack,
                onAdvanceFromSubdomain = onAdvanceFromSubdomain,
                onAdvanceFromModalidade = onAdvanceFromModalidade,
                onAdvanceFromTerminal = onAdvanceFromTerminal,
                onAdvanceFromPorto = onAdvanceFromPorto,
                onAdvanceFromEmbarcacao = onAdvanceFromEmbarcacao,
                onAdvanceFromPrinter = onAdvanceFromPrinter,
                onAdvanceFromLanguage = onAdvanceFromLanguage,
                onFinish = onFinish,
            )
        },
        stickyBottom = if (state.keypadField != null) ({
            SetupKeypadSlot(
                state = state,
                onChar = onKeypadChar,
                onBackspace = onKeypadBackspace,
                onClose = onCloseKeypad,
                onDone = onCloseKeypad,
            )
        }) else null,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            state.errorMessage?.let { message ->
                Text(
                    text = message.ifBlank { stringRes(R.string.setup_save_error) },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = TotemTheme.dimens.space16),
                )
            }
            AnimatedContent(
                targetState = state.step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "setupStepContent",
            ) { step ->
                when (step) {
                    SetupStep.Subdomain -> SubdomainStep(
                        value = state.subdomainInput,
                        valid = state.subdomainValido,
                        focused = state.keypadField == SetupKeypadField.Subdomain,
                        onClick = { onOpenKeypad(SetupKeypadField.Subdomain) },
                    )
                    SetupStep.Modalidade -> ModalidadeStep(
                        selected = state.modalidades,
                        onToggle = onModalidadeToggled,
                    )
                    SetupStep.Terminal -> TerminalStep(
                        query = state.terminalQuery,
                        terminais = state.terminais,
                        selected = state.selectedTerminal,
                        searchFocused = state.keypadField == SetupKeypadField.TerminalSearch,
                        onSearchClick = { onOpenKeypad(SetupKeypadField.TerminalSearch) },
                        onClearSearch = onTerminalQueryClear,
                        onSelected = onTerminalSelected,
                        onRetry = onRetryTerminais,
                    )
                    SetupStep.Porto -> PortoStep(
                        portos = state.portos,
                        filteredPortos = state.filteredPortos,
                        searchQuery = state.portoSearchQuery,
                        selectedPortoId = state.selectedPorto?.id,
                        searchFocused = state.keypadField == SetupKeypadField.PortoSearch,
                        onSearchClick = { onOpenKeypad(SetupKeypadField.PortoSearch) },
                        onClearSearch = { onPortoSearchChange("") },
                        onPortoSelected = onPortoSelected,
                        onRetry = onRetryPortos,
                    )
                    SetupStep.Embarcacao -> EmbarcacaoStep(
                        missingOrigin = !state.hasPortoOrEmbarcacao,
                        embarcacoes = state.embarcacoes,
                        filteredEmbarcacoes = state.filteredEmbarcacoes,
                        searchQuery = state.embarcacaoSearchQuery,
                        selectedEmbarcacaoId = state.selectedEmbarcacao?.id,
                        searchFocused = state.keypadField == SetupKeypadField.EmbarcacaoSearch,
                        onSearchClick = { onOpenKeypad(SetupKeypadField.EmbarcacaoSearch) },
                        onClearSearch = { onEmbarcacaoSearchChange("") },
                        onEmbarcacaoSelected = onEmbarcacaoSelected,
                        onRetry = onRetryEmbarcacoes,
                    )
                    SetupStep.Printer -> PrinterStep(
                        printers = state.printers,
                        selectedPrinter = state.selectedPrinter,
                        selectedPaperWidth = state.selectedPaperWidth,
                        testState = state.printerTest,
                        onRefresh = onRefreshPrinters,
                        onPrinterSelected = onPrinterSelected,
                        onPaperWidthSelected = onPaperWidthSelected,
                        onTestPrint = onTestPrint,
                    )
                    SetupStep.Language -> LanguageStep(
                        selected = state.selectedLanguage,
                        onLanguageSelected = onLanguageSelected,
                    )
                    SetupStep.Pin -> PinStep(
                        pinLength = state.pinInput.length,
                        focused = state.keypadField == SetupKeypadField.Pin,
                        onClick = { onOpenKeypad(SetupKeypadField.Pin) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WizardFooter(
    state: SetupWizardUiState,
    onBack: () -> Unit,
    onAdvanceFromSubdomain: () -> Unit,
    onAdvanceFromModalidade: () -> Unit,
    onAdvanceFromTerminal: () -> Unit,
    onAdvanceFromPorto: () -> Unit,
    onAdvanceFromEmbarcacao: () -> Unit,
    onAdvanceFromPrinter: () -> Unit,
    onAdvanceFromLanguage: () -> Unit,
    onFinish: () -> Unit,
) {
    if (state.step != SetupStep.Subdomain) {
        TotemSecondaryButton(text = stringRes(R.string.setup_back), onClick = onBack)
        Spacer(Modifier.width(TotemTheme.dimens.space12))
    }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        when (state.step) {
            SetupStep.Subdomain -> TotemPrimaryButton(
                text = stringRes(R.string.setup_continue),
                onClick = onAdvanceFromSubdomain,
                enabled = state.canAdvanceFromSubdomain,
            )
            SetupStep.Modalidade -> TotemPrimaryButton(
                text = stringRes(R.string.setup_continue),
                onClick = onAdvanceFromModalidade,
                enabled = state.canAdvanceFromModalidade,
            )
            SetupStep.Terminal -> TotemPrimaryButton(
                text = stringRes(R.string.setup_continue),
                onClick = onAdvanceFromTerminal,
                enabled = state.canAdvanceFromTerminal,
            )
            SetupStep.Porto -> TotemPrimaryButton(
                text = if (state.selectedPorto == null) {
                    stringRes(R.string.setup_porto_skip)
                } else {
                    stringRes(R.string.setup_continue)
                },
                onClick = onAdvanceFromPorto,
                enabled = state.canAdvanceFromPorto,
            )
            SetupStep.Embarcacao -> TotemPrimaryButton(
                text = if (state.selectedEmbarcacao == null) {
                    stringRes(R.string.setup_embarcacao_skip)
                } else {
                    stringRes(R.string.setup_continue)
                },
                onClick = onAdvanceFromEmbarcacao,
                enabled = state.canAdvanceFromEmbarcacao,
            )
            SetupStep.Printer -> TotemPrimaryButton(
                text = if (state.selectedPrinter == null) {
                    stringRes(R.string.setup_printer_skip)
                } else {
                    stringRes(R.string.setup_continue)
                },
                onClick = onAdvanceFromPrinter,
                enabled = state.canAdvanceFromPrinter,
            )
            SetupStep.Language -> TotemPrimaryButton(
                text = stringRes(R.string.setup_continue),
                onClick = onAdvanceFromLanguage,
                enabled = state.canAdvanceFromLanguage,
            )
            SetupStep.Pin -> TotemPrimaryButton(
                text = stringRes(R.string.setup_finish),
                onClick = onFinish,
                enabled = state.canFinish && !state.isSaving,
            )
        }
    }
}

@Composable
private fun PrinterStep(
    printers: List<com.example.passagenexpress.core.domain.printer.UsbPrinterDevice>,
    selectedPrinter: com.example.passagenexpress.core.domain.printer.UsbPrinterDevice?,
    selectedPaperWidth: PaperWidth,
    testState: PrinterTestState,
    onRefresh: () -> Unit,
    onPrinterSelected: (com.example.passagenexpress.core.domain.printer.UsbPrinterDevice) -> Unit,
    onPaperWidthSelected: (PaperWidth) -> Unit,
    onTestPrint: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
    ) {
        PaperWidthSelector(selected = selectedPaperWidth, onSelected = onPaperWidthSelected)
        TotemSecondaryButton(text = stringRes(R.string.setup_printer_refresh), onClick = onRefresh)
        if (printers.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringRes(R.string.setup_printer_empty),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            TotemEqualHeightGrid(
                items = printers,
                minCellWidth = 260.dp,
                key = { "${it.vendorId}:${it.productId}" },
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            ) { device, cellModifier ->
                    val selected = selectedPrinter?.vendorId == device.vendorId &&
                        selectedPrinter.productId == device.productId
                    TotemCard(
                        modifier = cellModifier,
                        selected = selected,
                        onClick = { onPrinterSelected(device) },
                    ) {
                        Column(
                            modifier = Modifier.padding(TotemTheme.dimens.space20),
                            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space4),
                        ) {
                            Text(
                                text = device.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "VID ${device.vendorId}  ·  PID ${device.productId}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
            }
            TotemPrimaryButton(
                text = if (testState is PrinterTestState.Testing) {
                    stringRes(R.string.setup_printer_testing)
                } else {
                    stringRes(R.string.setup_printer_test)
                },
                onClick = onTestPrint,
                enabled = selectedPrinter != null && testState !is PrinterTestState.Testing,
                trailingArrow = false,
            )
            when (testState) {
                is PrinterTestState.Success -> Text(
                    text = stringRes(R.string.setup_printer_test_ok),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                is PrinterTestState.Error -> Text(
                    text = testState.message,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                else -> Unit
            }
        }
    }
}

@Composable
private fun PaperWidthSelector(
    selected: PaperWidth,
    onSelected: (PaperWidth) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8)) {
        Text(
            text = stringRes(R.string.setup_paper_width_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12)) {
            PaperWidth.entries.forEach { width ->
                TotemCard(
                    modifier = Modifier.weight(1f),
                    selected = width == selected,
                    onClick = { onSelected(width) },
                ) {
                    Column(
                        modifier = Modifier.padding(TotemTheme.dimens.space16),
                        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space4),
                    ) {
                        Text(
                            text = width.mmLabel(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResFmt(R.string.setup_paper_width_columns, width.columns),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun PaperWidth.mmLabel(): String = when (this) {
    PaperWidth.MM58 -> "58 mm"
    PaperWidth.MM80 -> "80 mm"
}

@Composable
private fun SubdomainStep(
    value: String,
    valid: Boolean,
    focused: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        TotemInputField(
            label = stringRes(R.string.setup_subdomain_label),
            value = value,
            placeholder = stringRes(R.string.setup_subdomain_hint),
            error = if (valid) null else stringRes(R.string.setup_subdomain_invalid),
            focused = focused,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(fraction = 0.6f),
        )
    }
}

@Composable
private fun ModalidadeStep(
    selected: Set<Modalidade>,
    onToggle: (Modalidade) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16)) {
        // Larguras iguais (weight) e mesma altura: a linha mede o card mais alto (IntrinsicSize.Min)
        // e os dois preenchem essa altura.
        Row(
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            ModalidadeCard(
                icon = Icons.Filled.DirectionsBoat,
                title = stringRes(R.string.setup_modalidade_hidro),
                description = stringRes(R.string.setup_modalidade_hidro_desc),
                selected = Modalidade.Hidroviario in selected,
                onClick = { onToggle(Modalidade.Hidroviario) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            ModalidadeCard(
                icon = Icons.Filled.DirectionsBus,
                title = stringRes(R.string.setup_modalidade_rodo),
                description = stringRes(R.string.setup_modalidade_rodo_desc),
                selected = Modalidade.Rodoviario in selected,
                onClick = { onToggle(Modalidade.Rodoviario) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
        if (selected.isEmpty()) {
            Text(
                text = stringRes(R.string.setup_modalidade_min),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun ModalidadeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TotemCard(modifier = modifier, selected = selected, onClick = onClick) {
        // fillMaxSize: com a altura da linha fixada, o conteúdo centraliza na altura do card mais alto.
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(TotemTheme.dimens.space24),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            )
        }
    }
}

@Composable
private fun TerminalStep(
    query: String,
    terminais: TerminaisState,
    selected: LocalOnibus?,
    searchFocused: Boolean,
    onSearchClick: () -> Unit,
    onClearSearch: () -> Unit,
    onSelected: (LocalOnibus) -> Unit,
    onRetry: () -> Unit,
) {
    val todosFmt = stringRes(R.string.setup_terminal_all)
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
    ) {
        if (selected != null) {
            Text(
                text = stringRes(R.string.setup_terminal_selected) + ": " + selected.nome,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        TotemInputField(
            label = stringRes(R.string.setup_terminal_search_hint),
            value = query,
            placeholder = stringRes(R.string.setup_tap_to_type),
            focused = searchFocused,
            onClick = onSearchClick,
            modifier = Modifier.fillMaxWidth(),
            trailing = if (query.isNotEmpty()) ({
                IconButton(onClick = onClearSearch) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringRes(R.string.setup_porto_clear_search),
                    )
                }
            }) else ({
                Icon(imageVector = Icons.Filled.Search, contentDescription = null)
            }),
        )
        when (terminais) {
            TerminaisState.Idle -> Text(
                text = stringRes(R.string.setup_terminal_min_chars),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TerminaisState.Loading -> TotemLoading(label = stringRes(R.string.setup_terminal_loading))
            is TerminaisState.Error -> TotemErrorState(
                title = stringRes(R.string.setup_terminal_error_title),
                message = stringRes(R.string.setup_no_portos_message),
                actionLabel = stringRes(R.string.setup_retry),
                onAction = onRetry,
            )
            is TerminaisState.Loaded -> {
                val opcoes = terminais.terminais.toOpcoes { cidade, uf -> todosFmt.format(cidade, uf) }
                if (opcoes.isEmpty()) {
                    Text(
                        text = stringRes(R.string.setup_terminal_empty),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    TotemEqualHeightGrid(
                        items = opcoes,
                        minCellWidth = 300.dp,
                        key = { it.slug },
                        modifier = Modifier.fillMaxSize(),
                    ) { opcao, cellModifier ->
                        TotemCard(
                            modifier = cellModifier,
                            selected = selected?.slug == opcao.slug,
                            onClick = { onSelected(opcao) },
                        ) {
                            Text(
                                text = opcao.nome,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(TotemTheme.dimens.space20),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortoStep(
    portos: PortosState,
    filteredPortos: List<Porto>,
    searchQuery: String,
    selectedPortoId: Long?,
    searchFocused: Boolean,
    onSearchClick: () -> Unit,
    onClearSearch: () -> Unit,
    onPortoSelected: (Porto) -> Unit,
    onRetry: () -> Unit,
) {
    when (portos) {
        PortosState.Idle, PortosState.Loading -> TotemLoading(label = stringRes(R.string.setup_loading_portos))
        is PortosState.Error -> TotemErrorState(
            title = stringRes(R.string.setup_load_error_title),
            message = portos.message,
            actionLabel = stringRes(R.string.setup_retry),
            onAction = onRetry,
        )
        is PortosState.Loaded -> {
            if (portos.portos.isEmpty()) {
                TotemErrorState(
                    title = stringRes(R.string.setup_no_portos_title),
                    message = stringRes(R.string.setup_no_portos_message),
                    actionLabel = stringRes(R.string.setup_retry),
                    onAction = onRetry,
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
                ) {
                    PortoSearchField(
                        query = searchQuery,
                        focused = searchFocused,
                        onClick = onSearchClick,
                        onClear = onClearSearch,
                    )
                    if (filteredPortos.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringRes(R.string.setup_porto_search_empty),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        TotemEqualHeightGrid(
                            items = filteredPortos,
                            minCellWidth = 260.dp,
                            key = { it.id },
                            modifier = Modifier.fillMaxSize(),
                        ) { porto, cellModifier ->
                            PortoCard(
                                porto = porto,
                                selected = selectedPortoId == porto.id,
                                onClick = { onPortoSelected(porto) },
                                modifier = cellModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortoSearchField(
    query: String,
    focused: Boolean,
    onClick: () -> Unit,
    onClear: () -> Unit,
) {
    TotemInputField(
        label = stringRes(R.string.setup_porto_search_hint),
        value = query,
        placeholder = stringRes(R.string.setup_tap_to_type),
        focused = focused,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        trailing = if (query.isNotEmpty()) ({
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringRes(R.string.setup_porto_clear_search),
                )
            }
        }) else ({
            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
        }),
    )
}

@Composable
private fun PortoCard(
    porto: Porto,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TotemCard(modifier = modifier, selected = selected, onClick = onClick) {
        Column(
            modifier = Modifier.padding(TotemTheme.dimens.space20),
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space4),
        ) {
            Text(
                text = porto.nome,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = porto.municipioNome.ifEmpty { porto.slug },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmbarcacaoStep(
    missingOrigin: Boolean,
    embarcacoes: EmbarcacoesState,
    filteredEmbarcacoes: List<Embarcacao>,
    searchQuery: String,
    selectedEmbarcacaoId: Long?,
    searchFocused: Boolean,
    onSearchClick: () -> Unit,
    onClearSearch: () -> Unit,
    onEmbarcacaoSelected: (Embarcacao) -> Unit,
    onRetry: () -> Unit,
) {
    when (embarcacoes) {
        EmbarcacoesState.Idle, EmbarcacoesState.Loading ->
            TotemLoading(label = stringRes(R.string.setup_loading_embarcacoes))
        is EmbarcacoesState.Error -> TotemErrorState(
            title = stringRes(R.string.setup_load_embarcacoes_error_title),
            message = embarcacoes.message,
            actionLabel = stringRes(R.string.setup_retry),
            onAction = onRetry,
        )
        is EmbarcacoesState.Loaded -> {
            if (embarcacoes.embarcacoes.isEmpty()) {
                TotemErrorState(
                    title = stringRes(R.string.setup_no_embarcacoes_title),
                    message = stringRes(R.string.setup_no_embarcacoes_message),
                    actionLabel = stringRes(R.string.setup_retry),
                    onAction = onRetry,
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
                ) {
                    if (missingOrigin) {
                        // Sem porto no passo anterior, a embarcação passa a ser obrigatória.
                        Text(
                            text = stringRes(R.string.setup_embarcacao_required),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    EmbarcacaoSearchField(
                        query = searchQuery,
                        focused = searchFocused,
                        onClick = onSearchClick,
                        onClear = onClearSearch,
                    )
                    if (filteredEmbarcacoes.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringRes(R.string.setup_embarcacao_search_empty),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        TotemEqualHeightGrid(
                            items = filteredEmbarcacoes,
                            minCellWidth = 260.dp,
                            key = { it.id },
                            modifier = Modifier.fillMaxSize(),
                        ) { embarcacao, cellModifier ->
                            EmbarcacaoCard(
                                embarcacao = embarcacao,
                                selected = selectedEmbarcacaoId == embarcacao.id,
                                onClick = { onEmbarcacaoSelected(embarcacao) },
                                modifier = cellModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmbarcacaoSearchField(
    query: String,
    focused: Boolean,
    onClick: () -> Unit,
    onClear: () -> Unit,
) {
    TotemInputField(
        label = stringRes(R.string.setup_embarcacao_search_hint),
        value = query,
        placeholder = stringRes(R.string.setup_tap_to_type),
        focused = focused,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        trailing = if (query.isNotEmpty()) ({
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringRes(R.string.setup_porto_clear_search),
                )
            }
        }) else ({
            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
        }),
    )
}

@Composable
private fun EmbarcacaoCard(
    embarcacao: Embarcacao,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TotemCard(modifier = modifier, selected = selected, onClick = onClick) {
        Column(
            modifier = Modifier.padding(TotemTheme.dimens.space20),
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space4),
        ) {
            Text(
                text = embarcacao.nome,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (embarcacao.empresaNome.isNotEmpty()) {
                Text(
                    text = embarcacao.empresaNome,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LanguageStep(
    selected: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
        modifier = Modifier.fillMaxWidth(),
    ) {
        LanguageCard(
            label = stringRes(R.string.setup_language_pt),
            selected = selected == AppLanguage.PtBr,
            onClick = { onLanguageSelected(AppLanguage.PtBr) },
            modifier = Modifier.weight(1f),
        )
        LanguageCard(
            label = stringRes(R.string.setup_language_en),
            selected = selected == AppLanguage.EnUs,
            onClick = { onLanguageSelected(AppLanguage.EnUs) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LanguageCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TotemCard(modifier = modifier, selected = selected, onClick = onClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TotemTheme.dimens.space32),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PinStep(pinLength: Int, focused: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        TotemInputField(
            label = stringRes(R.string.setup_pin_label),
            value = "•".repeat(pinLength),
            placeholder = stringRes(R.string.setup_pin_hint),
            focused = focused,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(fraction = 0.4f),
        )
    }
}

/**
 * Trava do setup quando o totem já está configurado: o canto superior esquerdo da home abre
 * esta tela e, sem o PIN do operador, um cliente poderia trocar a empresa/porto do totem.
 */
@Composable
private fun UnlockGate(
    state: SetupWizardUiState,
    onOpenKeypad: () -> Unit,
    onChar: (Char) -> Unit,
    onBackspace: () -> Unit,
    onCloseKeypad: () -> Unit,
    onSubmit: () -> Unit,
) {
    TotemScreenScaffold(
        icon = Icons.Filled.Lock,
        title = stringRes(R.string.setup_unlock_title),
        subtitle = stringRes(R.string.setup_unlock_subtitle),
        footer = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                TotemPrimaryButton(
                    text = stringRes(R.string.setup_unlock_enter),
                    onClick = onSubmit,
                    enabled = state.unlockPinInput.isNotEmpty(),
                )
            }
        },
        stickyBottom = if (state.keypadField == SetupKeypadField.Unlock) ({
            SetupKeypadSlot(
                state = state,
                onChar = onChar,
                onBackspace = onBackspace,
                onClose = onCloseKeypad,
                onDone = onSubmit,
            )
        }) else null,
    ) {
        TotemInputField(
            label = stringRes(R.string.setup_unlock_label),
            value = "•".repeat(state.unlockPinInput.length),
            placeholder = stringRes(R.string.setup_pin_hint),
            error = if (state.unlockError) stringRes(R.string.setup_unlock_error) else null,
            focused = state.keypadField == SetupKeypadField.Unlock,
            onClick = onOpenKeypad,
            modifier = Modifier.fillMaxWidth(fraction = 0.4f),
        )
    }
}

@Composable
private fun SetupKeypadSlot(
    state: SetupWizardUiState,
    onChar: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit,
    onDone: () -> Unit,
) {
    val field = state.keypadField ?: return
    // PIN usa teclado numérico; subdomínio e buscas usam o alfanumérico.
    if (field == SetupKeypadField.Pin || field == SetupKeypadField.Unlock) {
        TotemNumericKeypad(
            label = stringRes(if (field == SetupKeypadField.Unlock) R.string.setup_unlock_label else R.string.setup_pin_label),
            currentValue = "•".repeat(
                if (field == SetupKeypadField.Unlock) state.unlockPinInput.length else state.pinInput.length,
            ),
            onDigit = onChar,
            onBackspace = onBackspace,
            onClose = onClose,
            onDone = onDone,
            doneLabel = stringRes(R.string.setup_keypad_done),
            closeContentDesc = stringRes(R.string.setup_keypad_close),
            deleteContentDesc = stringRes(R.string.setup_keypad_delete),
        )
        return
    }
    val (label, current) = when (field) {
        SetupKeypadField.Subdomain ->
            stringRes(R.string.setup_subdomain_label) to state.subdomainInput
        SetupKeypadField.PortoSearch ->
            stringRes(R.string.setup_porto_search_hint) to state.portoSearchQuery
        SetupKeypadField.EmbarcacaoSearch ->
            stringRes(R.string.setup_embarcacao_search_hint) to state.embarcacaoSearchQuery
        SetupKeypadField.TerminalSearch ->
            stringRes(R.string.setup_terminal_search_hint) to state.terminalQuery
        SetupKeypadField.Pin, SetupKeypadField.Unlock -> return
    }
    TotemAlphaKeypad(
        label = label,
        currentValue = current,
        // Subdomínio é minúsculo: sem a maiúscula inicial automática.
        autoCapitalize = field != SetupKeypadField.Subdomain,
        onChar = onChar,
        onBackspace = onBackspace,
        onClose = onClose,
        onDone = onDone,
        doneLabel = stringRes(R.string.setup_keypad_done),
        closeContentDesc = stringRes(R.string.setup_keypad_close),
        deleteContentDesc = stringRes(R.string.setup_keypad_delete),
        spaceContentDesc = stringRes(R.string.setup_keypad_space),
        shiftContentDesc = stringRes(R.string.setup_keypad_shift),
    )
}

@Composable
private fun stringRes(id: Int): String = androidx.compose.ui.res.stringResource(id)

@Composable
private fun stringResFmt(id: Int, vararg args: Any): String =
    androidx.compose.ui.res.stringResource(id, *args)

@Preview(name = "Setup wizard", widthDp = 1280, heightDp = 800)
@Composable
private fun SetupWizardPreview() {
    TotemTheme {
        SetupWizardContent(
            state = SetupWizardUiState(
                loading = false,
                step = SetupStep.Porto,
                subdomainInput = "demo",
                portos = PortosState.Loaded(
                    listOf(
                        Porto(1, "porto-salvador", "Porto de Salvador", "29270", "Salvador"),
                        Porto(2, "porto-mar-grande", "Mar Grande", "29280", "Vera Cruz"),
                    )
                ),
                selectedPorto = Porto(1, "porto-salvador", "Porto de Salvador", "29270", "Salvador"),
            ),
            onAdvanceFromSubdomain = {},
            onModalidadeToggled = {},
            onAdvanceFromModalidade = {},
            onTerminalSelected = {},
            onTerminalQueryClear = {},
            onRetryTerminais = {},
            onAdvanceFromTerminal = {},
            onRetryPortos = {},
            onPortoSearchChange = {},
            onPortoSelected = {},
            onAdvanceFromPorto = {},
            onRetryEmbarcacoes = {},
            onEmbarcacaoSearchChange = {},
            onEmbarcacaoSelected = {},
            onAdvanceFromEmbarcacao = {},
            onRefreshPrinters = {},
            onPrinterSelected = {},
            onPaperWidthSelected = {},
            onTestPrint = {},
            onAdvanceFromPrinter = {},
            onLanguageSelected = {},
            onAdvanceFromLanguage = {},
            onBack = {},
            onFinish = {},
            onOpenKeypad = {},
            onKeypadChar = {},
            onKeypadBackspace = {},
            onCloseKeypad = {},
        )
    }
}

