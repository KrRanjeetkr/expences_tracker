package com.rupeeledger.app.kharcha.ui.welcome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.kharcha.ui.components.KharchaPrimaryButton
import com.rupeeledger.app.kharcha.ui.components.KharchaProgressBar
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors

/**
 * Exact Welcome screen matching screenshots/01-welcome.png & design/Main.dc.html.
 */
@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KharchaColors.Primary)
            .statusBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 32.dp)
    ) {
        // Brand logo row
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(KharchaColors.Accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wallet,
                    contentDescription = "Kharcha logo",
                    tint = KharchaColors.Ink,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Kharcha",
                fontFamily = DisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = Color.White
            )
        }

        Spacer(Modifier.height(34.dp))

        // Overlapping rotated hero illustration cards (not an image)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(332.dp)
        ) {
            // Back dark "By category" card rotated -6 deg
            Surface(
                modifier = Modifier
                    .offset(x = 18.dp, y = 18.dp)
                    .width(236.dp)
                    .height(160.dp)
                    .graphicsLayer { rotationZ = -6f },
                shape = RoundedCornerShape(22.dp),
                color = KharchaColors.DarkCardAlt,
                border = BorderStroke(1.dp, KharchaColors.DarkBorderAlt)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "By category",
                        fontSize = 12.sp,
                        color = KharchaColors.OnDarkMuted,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(80.dp)) {
                                drawArc(KharchaColors.FoodChart, -90f, 115f, useCenter = true)
                                drawArc(KharchaColors.BillsChart, 25f, 90f, useCenter = true)
                                drawArc(KharchaColors.ShoppingChart, 115f, 72f, useCenter = true)
                                drawArc(KharchaColors.TransportChart, 187f, 50f, useCenter = true)
                                drawArc(KharchaColors.FunChart, 237f, 33f, useCenter = true)
                                drawCircle(KharchaColors.DarkCardAlt, radius = 25.dp.toPx())
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniLegendRow(KharchaColors.FoodChart, "Food 32%")
                            MiniLegendRow(KharchaColors.BillsChart, "Bills 25%")
                            MiniLegendRow(KharchaColors.ShoppingChart, "Shopping 20%")
                        }
                    }
                }
            }

            // Green top-right "Salary +₹85,000" pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .height(36.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(KharchaColors.IncomeSoft)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    tint = KharchaColors.IncomeOnPill,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Salary +₹85,000",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KharchaColors.IncomeOnPill
                )
            }

            // Foreground white "Spent this month ₹38,450" card rotated +3 deg
            Surface(
                modifier = Modifier
                    .offset(x = 24.dp, y = 118.dp)
                    .width(292.dp)
                    .graphicsLayer { rotationZ = 3f },
                shape = RoundedCornerShape(22.dp),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Spent this month",
                        fontSize = 13.sp,
                        color = KharchaColors.TextMuted,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "₹38,450",
                        fontFamily = DisplayFont,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = KharchaColors.Ink
                    )
                    KharchaProgressBar(
                        progress = 0.64f,
                        fillColor = KharchaColors.Primary,
                        trackColor = KharchaColors.TrackLight,
                        height = 8.dp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "₹21,550 left",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KharchaColors.Ink
                        )
                        Text(
                            text = "9 days to go",
                            fontSize = 13.sp,
                            color = KharchaColors.TextMuted
                        )
                    }
                }
            }

            // Bottom-left dark "Lunch order −₹486" pill
            Row(
                modifier = Modifier
                    .offset(x = 0.dp, y = 282.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(KharchaColors.DarkCardAlt)
                    .border(1.dp, KharchaColors.DarkBorderAlt, RoundedCornerShape(99.dp))
                    .padding(start = 6.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(KharchaColors.FoodTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = null,
                        tint = KharchaColors.FoodInk,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "Lunch order \u2212₹486",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = "Every rupee,\naccounted for.",
            fontFamily = DisplayFont,
            fontSize = 40.sp,
            lineHeight = 44.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
            color = Color.White
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Log expenses in seconds, set budgets that stick and see exactly where your money goes.",
            fontSize = 16.sp,
            lineHeight = 24.sp,
            color = KharchaColors.OnDarkMuted
        )

        Spacer(Modifier.weight(1f))

        KharchaPrimaryButton(
            text = "Get started",
            containerColor = KharchaColors.Accent,
            contentColor = KharchaColors.Ink,
            onClick = onGetStarted
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onGetStarted,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, KharchaColors.DarkBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = "I already have an account",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun MiniLegendRow(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = KharchaColors.OnDarkSoft,
            maxLines = 1
        )
    }
}
