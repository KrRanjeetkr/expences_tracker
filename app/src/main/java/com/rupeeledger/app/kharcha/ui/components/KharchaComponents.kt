package com.rupeeledger.app.kharcha.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.model.KharchaCategory
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors

@Composable
fun KharchaCard(
    modifier: Modifier = Modifier,
    radius: Dp = 20.dp,
    border: BorderStroke? = null,
    backgroundColor: Color = KharchaColors.Surface,
    paddingHorizontal: Dp = 20.dp,
    paddingVertical: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    if (onClick != null) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = backgroundColor,
            border = border,
            onClick = onClick
        ) {
            Column(
                modifier = Modifier.padding(horizontal = paddingHorizontal, vertical = paddingVertical),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = backgroundColor,
            border = border
        ) {
            Column(
                modifier = Modifier.padding(horizontal = paddingHorizontal, vertical = paddingVertical),
                content = content
            )
        }
    }
}

@Composable
fun KharchaIconTile(
    icon: ImageVector,
    tint: Color,
    backgroundColor: Color,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    radius: Dp = 14.dp,
    contentDescription: String? = null
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun KharchaTransactionRow(
    transaction: KharchaTransaction,
    metaText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cat = transaction.category
    val isIncome = transaction.type == TxType.INCOME
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(KharchaColors.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KharchaIconTile(
            icon = cat.icon,
            tint = cat.ink,
            backgroundColor = cat.tint,
            size = 44.dp,
            iconSize = 20.dp,
            radius = 14.dp,
            contentDescription = cat.displayName
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.title.ifBlank { cat.displayName },
                style = MaterialTheme.typography.bodyLarge,
                color = KharchaColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (transaction.receiptUri != null) {
                    Icon(
                        Icons.Rounded.ReceiptLong,
                        contentDescription = "Has receipt photo",
                        tint = KharchaColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = KharchaColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        // Credit (income) shows green, debit (expense) shows red, each next to the
        // payment-source logo (bank for UPI/net banking, card for credit/debit card, etc.).
        val amountColor = if (isIncome) KharchaColors.Income else KharchaColors.Expense
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = transaction.paymentMethod.icon,
                contentDescription = transaction.paymentMethod.label,
                tint = amountColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = KharchaFormatters.formatSigned(transaction.amount, transaction.type),
                fontFamily = DisplayFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = amountColor
            )
        }
    }
}

@Composable
fun KharchaProgressBar(
    progress: Float,
    fillColor: Color,
    trackColor: Color = KharchaColors.TrackLight,
    height: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(99.dp))
            .background(trackColor)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(99.dp))
                    .background(fillColor)
            )
        }
    }
}

@Composable
fun KharchaSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(KharchaColors.SegmentTrack)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) KharchaColors.Surface else Color.Transparent)
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) KharchaColors.Ink else KharchaColors.TextMuted,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Exact toggle spec (§5.7): 48x28 track, ink ON with lime knob, #D5DAE3 OFF with white knob.
 */
@Composable
fun KharchaToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    contentDescription: String = "",
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) KharchaColors.Primary else KharchaColors.ToggleOffTrack,
        label = "toggleTrack"
    )
    val knobColor by animateColorAsState(
        targetValue = if (checked) KharchaColors.Accent else KharchaColors.Surface,
        label = "toggleKnob"
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        label = "toggleOffset"
    )

    Box(
        modifier = modifier
            .height(44.dp)
            .width(52.dp)
            .semantics {
                this.role = Role.Switch
                this.toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
                if (contentDescription.isNotBlank()) this.contentDescription = contentDescription
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(if (enabled) trackColor else trackColor.copy(alpha = 0.55f))
        ) {
            Box(
                modifier = Modifier
                    .offset(x = knobOffset, y = 3.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(knobColor)
            )
        }
    }
}

@Composable
fun KharchaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = KharchaColors.Primary,
    contentColor: Color = KharchaColors.Surface,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = KharchaColors.SegmentTrack,
            disabledContentColor = KharchaColors.TextMuted
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        // Explicit colour: the theme's labelLarge style hard-codes TextMuted, and a style colour
        // beats the Button's contentColor, which made the label grey on the green button.
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) contentColor else KharchaColors.TextMuted,
            maxLines = 1
        )
    }
}

@Composable
fun KharchaSectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    metaText: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = KharchaColors.Ink
        )
        when {
            actionText != null && onActionClick != null -> {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KharchaColors.Link,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onActionClick)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
            metaText != null -> {
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = KharchaColors.TextMuted
                )
            }
        }
    }
}

@Composable
fun KharchaEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    KharchaCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KharchaIconTile(
                icon = icon,
                tint = KharchaColors.TextMuted,
                backgroundColor = KharchaColors.Bg,
                size = 52.dp,
                iconSize = 24.dp,
                radius = 16.dp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = KharchaColors.Ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KharchaColors.TextMuted,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                KharchaPrimaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.width(180.dp)
                )
            }
        }
    }
}

@Composable
fun CategoryIconTile(category: KharchaCategory, size: Dp = 44.dp, radius: Dp = 14.dp) {
    KharchaIconTile(
        icon = category.icon,
        tint = category.ink,
        backgroundColor = category.tint,
        size = size,
        iconSize = if (size >= 40.dp) 20.dp else 18.dp,
        radius = radius,
        contentDescription = category.displayName
    )
}
