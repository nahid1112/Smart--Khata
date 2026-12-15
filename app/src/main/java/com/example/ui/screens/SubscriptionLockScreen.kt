package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.Shop
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.CrimsonDueBg
import com.example.util.BanglaFormat
import com.example.util.IntentActions

@Composable
fun SubscriptionLockScreen(
    shop: Shop,
    onSwitchShop: () -> Unit
) {
    val context = LocalContext.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(CrimsonDueBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.LockClock,
                        contentDescription = "সাবস্ক্রিপশন লক",
                        tint = CrimsonDue,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Text(
                    text = if (shop.suspended) "অ্যাপটি সাময়িকভাবে বন্ধ রাখা হয়েছে" else "মাসিক সাবস্ক্রিপশনের মেয়াদ শেষ",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrimsonDue,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "আপনার মাসিক সাবস্ক্রিপশনের মেয়াদ শেষ হয়ে গেছে। অ্যাপটি পুনরায় চালু করতে সফটওয়্যার কর্তৃপক্ষের সাথে যোগাযোগ করুন: ${BanglaFormat.toBanglaDigits(shop.devPhone)}",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "দোকান: ${shop.shopName} (${shop.shopCode})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "মেয়াদ শেষের তারিখ: ${BanglaFormat.formatDateNumeric(shop.expiryEpochMs)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "মাসিক বিল: ${BanglaFormat.formatTaka(shop.monthlyFee)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "পেমেন্ট মাধ্যম:\n${shop.devPaymentInfo}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Text(
                            text = "চিন্তার কোনো কারণ নেই — আপনার দোকানের সকল কাস্টমার, বকেয়া ও ভাউচার তথ্য ক্লাউডে সম্পূর্ণ নিরাপদ আছে। পেমেন্ট সম্পন্ন হলেই সাথে সাথে আনলক হয়ে যাবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { IntentActions.dialPhone(context, shop.devPhone) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("কল করুন")
                    }

                    OutlinedButton(
                        onClick = {
                            val msg = "আসসালামু আলাইকুম, আমার দোকান '${shop.shopName}' (${shop.shopCode}) এর 'ব্যবসার খাতা' সাবস্ক্রিপশন নবায়ন করতে চাই।"
                            IntentActions.sendWhatsApp(context, shop.devPhone, msg)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp")
                    }
                }

                TextButton(
                    onClick = onSwitchShop,
                    modifier = Modifier.testTag("lock_screen_switch_shop_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("অন্য দোকানে লগইন করুন")
                }
            }
        }
    }
}
