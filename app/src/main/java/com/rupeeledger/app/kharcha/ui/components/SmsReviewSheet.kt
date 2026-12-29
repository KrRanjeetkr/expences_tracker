package com.rupeeledger.app.kharcha.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors
import java.time.LocalDate
import java.time.ZoneId

/**
 * Bottom sheet that lets the user review SMS transactions parsed (but not yet saved) from the
 * inbox or pasted text, toggle which to keep, and commit only the selected ones.
 */
@Composable
fun SmsReviewSheet(
    items: List<KharchaTransaction>,
    today: LocalDate,
    zoneId: ZoneId,
    onConfirm: (List<KharchaTransaction>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // id -> included? (all included by default)
    val selection = remember(items) {
        mutableStateMapOf<String, Boolean>().apply {
            items.forEach { put(it.id, true) }
        }
    }
    val selectedCount = selection.count { it.value }
    val allSelected = selectedCount == items.size && items.isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KharchaColors.Surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Review SMS",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = KharchaColors.Ink
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${items.size} found · tap to include or skip",
                        fontSize = 13.sp,
                        color = KharchaColors.TextMuted
                    )
                }
                Text(
                    text = if (allSelected) "Clear all" else "Select all",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KharchaColors.Link,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            val target = !allSelected
                            items.forEach { selection[it.id] = target }
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.id }) { tx ->
                    SmsReviewRow(
                        tx = tx,
                        today = today,
                        zoneId = zoneId,
                        selected = selection[tx.id] ?: false,
                        onToggle = { selection[tx.id] = !(selection[tx.id] ?: false) }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(KharchaColors.SegmentTrack)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancel",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KharchaColors.Ink
                    )
                }
                KharchaPrimaryButton(
                    text = if (selectedCount > 0) "Add $selectedCount" else "Add none",
                    onClick = { onConfirm(items.filter { selection[it.id] == true }) },
                    enabled = selectedCount > 0,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SmsReviewRow(
    tx: KharchaTransaction,
    today: LocalDate,
    zoneId: ZoneId,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val cat = tx.category
    val isIncome = tx.type == TxType.INCOME
    val meta = buildString {
        append(KharchaFormatters.formatHomeMetaDate(tx.timestampMillis, today, zoneId))
        append(" · ")
        append(tx.paymentMethod.label)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) KharchaColors.Bg else KharchaColors.Surface)
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconTile(category = cat, size = 40.dp, radius = 12.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.title.ifBlank { cat.displayName },
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = KharchaColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = meta,
                fontSize = 12.sp,
                color = KharchaColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = KharchaFormatters.formatSigned(tx.amount, tx.type),
            fontFamily = DisplayFont,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isIncome) KharchaColors.Income else KharchaColors.Ink
        )
        Spacer(Modifier.width(6.dp))
        Checkbox(
            checked = selected,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = KharchaColors.Primary,
                uncheckedColor = KharchaColors.TextMuted,
                checkmarkColor = KharchaColors.Surface
            )
        )
    }
}
