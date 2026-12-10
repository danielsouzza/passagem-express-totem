package com.example.passagenexpress.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

/**
 * Grade adaptativa em que os cards de uma mesma linha têm a mesma altura.
 *
 * O `LazyVerticalGrid` mede cada célula isoladamente, então um card com texto em duas linhas
 * fica mais alto que o vizinho. Aqui cada linha é um `Row` com `IntrinsicSize.Min`, e o
 * `modifier` entregue a [itemContent] já traz `weight(1f).fillMaxHeight()`: basta aplicá-lo
 * no card.
 */
@Composable
fun <T> TotemEqualHeightGrid(
    items: List<T>,
    minCellWidth: Dp,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    spacing: Dp = TotemTheme.dimens.space16,
    itemContent: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val columns = ((maxWidth + spacing) / (minCellWidth + spacing)).toInt().coerceAtLeast(1)
        val rows = remember(items, columns) { items.chunked(columns) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing)) {
            items(rows, key = { row -> key(row.first()) }) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    row.forEach { item ->
                        itemContent(item, Modifier.weight(1f).fillMaxHeight())
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
