package com.rupeeledger.app.kharcha.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.ui.theme.KharchaColors

/**
 * Google Play's "prominent disclosure": shown inside the app, before Android's own SMS permission
 * prompt, saying what is read, why, and where it goes. The system prompt only opens after "Allow".
 * Every statement here must stay true to the code: raw SMS text is never stored or uploaded, only
 * the entry built from it (amount, merchant, bank, last digits, reference).
 */
@Composable
fun SmsDisclosureDialog(onAllow: () -> Unit, onNotNow: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNotNow,
        containerColor = KharchaColors.Surface,
        icon = { Icon(Icons.Rounded.Sms, contentDescription = null, tint = KharchaColors.Primary) },
        title = {
            Text(
                "Let Kharcha read bank SMS?",
                fontWeight = FontWeight.Bold,
                color = KharchaColors.Ink
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Kharcha reads the SMS your bank and card companies send, to add your payments and " +
                        "income automatically.",
                    fontSize = 15.sp,
                    color = KharchaColors.Ink
                )
                Point("What it takes from a bank SMS: amount, date, merchant, bank name, the last digits of your account or card, and the reference number.")
                Point("Only SMS received after you installed Kharcha. Personal messages and OTPs are skipped and nothing from them is kept.")
                Point("SMS are read on this phone only. The message text is never saved, uploaded or shared. Only the entries are saved, and backed up to your own Google Drive.")
                Point("You can say no and add payments yourself, or turn this off later in phone Settings.")
            }
        },
        confirmButton = {
            TextButton(onClick = onAllow) {
                Text("Allow", color = KharchaColors.Primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onNotNow) {
                Text("Not now", color = KharchaColors.Ink)
            }
        }
    )
}

@Composable
private fun Point(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("•", fontSize = 14.sp, color = KharchaColors.Primary, fontWeight = FontWeight.Bold)
        Text(text, fontSize = 14.sp, color = KharchaColors.TextMuted, modifier = Modifier.padding(end = 4.dp))
    }
}
