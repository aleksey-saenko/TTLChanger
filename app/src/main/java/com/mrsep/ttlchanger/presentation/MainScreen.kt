package com.mrsep.ttlchanger.presentation

import android.content.ClipData
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mrsep.ttlchanger.R
import com.mrsep.ttlchanger.data.TtlOperationResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun MainScreen(
    viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)
) {
    val focusManager = LocalFocusManager.current
    val screenUiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uiState = screenUiState
    uiState?.let {
        var preferencesDialogVisible by rememberSaveable { mutableStateOf(false) }
        if (preferencesDialogVisible) {
            PreferencesDialog(
                onDismissClick = { preferencesDialogVisible = false },
                autostartEnabled = uiState.autostartEnabled,
                onChangeAutostartEnabled = viewModel::toggleAutoStart,
                ipv6Enabled = uiState.ipv6Enabled,
                onChangeIPv6Enabled = viewModel::toggleIPv6
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
        ) {
            CenterAlignedTopAppBar(
                title = {
                    Text(text = stringResource(R.string.app_name))
                },
                actions = {
                    IconButton(onClick = { preferencesDialogVisible = true }) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_settings_24),
                            contentDescription = stringResource(R.string.open_preferences)
                        )
                    }
                }
            )
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                ValueInputBlock(
                    value = uiState.userInput,
                    onValueChange = viewModel::updateUserInput,
                    incUserInput = viewModel::incUserInput,
                    decUserInput = viewModel::decUserInput,
                    onActionDone = focusManager::clearFocus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 12.dp)
                        .padding(top = 16.dp)
                )
                ActionButtonsBlock(
                    onWriteClick = viewModel::writeTtl,
                    onReadClick = viewModel::readTtl,
                    inProgress = uiState.inProgress,
                    modifier = Modifier.padding(top = 24.dp)
                )

                Crossfade(
                    targetState = uiState.lastOperation,
                    animationSpec = tween(200),
                    label = "ResultCard"
                ) { lastOperation ->
                    lastOperation?.let {
                        val message = lastOperation.getMessage(uiState.ipv6Enabled)
                        val isSuccess = lastOperation.result is TtlOperationResult.Success
                        ResultMessageCard(
                            message = message,
                            isSuccess = isSuccess,
                            onDismiss = viewModel::resetLastOperation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 80.dp, max = Dp.Unspecified)
                                .padding(top = 24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ValueInputBlock(
    value: String,
    onValueChange: (String) -> Unit,
    incUserInput: () -> Unit,
    decUserInput: () -> Unit,
    onActionDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            label = { Text(text = stringResource(R.string.enter_value)) },
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onActionDone() }
            ),
            shape = MaterialTheme.shapes.medium
        )
        Spacer(modifier = Modifier.width(16.dp))

        val decInteractionSrc = remember { MutableInteractionSource() }
        val incInteractionSrc = remember { MutableInteractionSource() }
        LaunchedEffect(decInteractionSrc.interactions) {
            decInteractionSrc.interactions.setRepeatingAction(decUserInput)
        }
        LaunchedEffect(incInteractionSrc.interactions) {
            incInteractionSrc.interactions.setRepeatingAction(incUserInput)
        }
        FilledTonalIconButton(
            onClick = {},
            interactionSource = decInteractionSrc
        ) {
            Icon(
                painter = painterResource(R.drawable.rounded_remove_24),
                contentDescription = stringResource(R.string.decrease_selected_ttl)
            )
        }
        FilledTonalIconButton(
            onClick = {},
            interactionSource = incInteractionSrc
        ) {
            Icon(
                painter = painterResource(R.drawable.rounded_add_24),
                contentDescription = stringResource(R.string.increase_selected_ttl)
            )
        }
    }
}

private suspend fun Flow<Interaction>.setRepeatingAction(action: () -> Unit) {
    var longPressMode = false
    collectLatest { interaction ->
        when (interaction) {
            is PressInteraction.Press -> {
                delay(250.milliseconds)
                longPressMode = true
                var delay = 260.milliseconds
                while (true) {
                    action()
                    delay(delay)
                    if (delay > 20.milliseconds) delay -= 10.milliseconds
                }
            }

            is PressInteraction.Release -> {
                if (!longPressMode) action()
            }
        }
        longPressMode = false
    }
}

@Composable
private fun ActionButtonsBlock(
    onWriteClick: () -> Unit,
    onReadClick: () -> Unit,
    inProgress: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onWriteClick,
            shape = MaterialTheme.shapes.large,
        ) {
            Text(text = stringResource(R.string.write_cap))
        }
        FilledTonalButton(
            onClick = onReadClick,
            shape = MaterialTheme.shapes.large,
        ) {
            Text(text = stringResource(R.string.read_cap))
        }
        Crossfade(
            targetState = inProgress,
            animationSpec = tween(200),
            label = "ProgressIndicator"
        ) { inProgress ->
            if (inProgress) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(32.dp),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun ResultMessageCard(
    message: ResultMessage,
    isSuccess: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    var isCopying by remember { mutableStateOf(false) }
    val textStartPadding = 4.dp
    OutlinedCard(
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                SelectionContainer(Modifier.weight(1f)) {
                    Text(
                        text = message.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSuccess) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = textStartPadding)
                    )
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = {
                        if (isCopying) return@FilledTonalIconButton
                        isCopying = true
                        coroutineScope.launch {
                            val clipData = ClipData.newPlainText(
                                "", "${message.title}\n${message.body}"
                            )
                            clipboard.setClipEntry(clipData.toClipEntry())
                            isCopying = false
                        }
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.rounded_content_copy_24),
                        contentDescription = stringResource(R.string.copy)
                    )
                }
                FilledTonalIconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.rounded_close_24),
                        contentDescription = stringResource(R.string.dismiss_result_message)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            SelectionContainer {
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = textStartPadding, bottom = 8.dp)
                        .horizontalScroll(rememberScrollState())
                )
            }
        }
    }
}

@Composable
private fun TtlOperation.getMessage(ipv6Enabled: Boolean): ResultMessage {
    val typeTitle = when (type) {
        TtlOperationType.WRITE -> stringResource(R.string.write_cap)
        TtlOperationType.READ -> stringResource(R.string.read_cap)
    }
    return when (result) {
        is TtlOperationResult.Success -> ResultMessage(
            title = "$typeTitle: ${stringResource(R.string.success)}",
            body = buildString {
                append("IPv4 = ${result.ipv4}")
                if (ipv6Enabled) append("\nIPv6 = ${result.ipv6}")
            }
        )

        TtlOperationResult.InvalidValue -> ResultMessage(
            title = "$typeTitle: ${stringResource(R.string.failure)}",
            body = stringResource(R.string.invalid_value)
        )

        TtlOperationResult.NoRootAccess -> ResultMessage(
            title = "$typeTitle: ${stringResource(R.string.failure)}",
            body = stringResource(R.string.no_root_access)
        )

        is TtlOperationResult.ErrorReturnCode -> ResultMessage(
            title = "$typeTitle: ${stringResource(R.string.failure)}",
            body = stringResource(R.string.format_error_return_code, result.code)
        )

        is TtlOperationResult.UnhandledError -> ResultMessage(
            title = "$typeTitle: ${stringResource(R.string.failure)}",
            body = buildString {
                result.message?.let { append(it) }
                result.t?.javaClass?.name?.let { append("\n$it") }
                result.t?.message?.let { append("\n$it") }
            }
        )
    }
}

data class ResultMessage(
    val title: String,
    val body: String
)