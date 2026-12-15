package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.model.Customer
import com.example.model.Shop
import com.example.model.Voucher
import java.net.URLEncoder

object IntentActions {
    fun normalizeBdPhoneForWhatsApp(rawPhone: String): String {
        val digits = BanglaFormat.toAsciiDigits(rawPhone).filter { it.isDigit() }
        return when {
            digits.startsWith("880") -> digits
            digits.startsWith("0") -> "88$digits"
            digits.isNotEmpty() -> "880$digits"
            else -> ""
        }
    }

    fun dialPhone(context: Context, rawPhone: String) {
        val digits = BanglaFormat.toAsciiDigits(rawPhone).filter { it.isDigit() || it == '+' }
        if (digits.isBlank()) {
            Toast.makeText(context, "ফোন নম্বর পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "ডায়ালার চালু করা যায়নি", Toast.LENGTH_SHORT).show() }
    }

    fun sendSms(context: Context, rawPhone: String, message: String) {
        val digits = BanglaFormat.toAsciiDigits(rawPhone).filter { it.isDigit() || it == '+' }
        if (digits.isBlank()) {
            Toast.makeText(context, "ফোন নম্বর পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$digits")).apply {
            putExtra("sms_body", message)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "এসএমএস অ্যাপ পাওয়া যায়নি", Toast.LENGTH_SHORT).show() }
    }

    fun sendWhatsApp(context: Context, rawPhone: String, message: String) {
        val waPhone = normalizeBdPhoneForWhatsApp(rawPhone)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val url = if (waPhone.isNotBlank()) {
            "https://wa.me/$waPhone?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }
            .onFailure {
                shareText(context, message)
            }
    }

    fun shareText(context: Context, message: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
        }.onFailure {
            copyText(context, message, "মেসেজ কপি করা হয়েছে")
        }
    }

    fun copyText(context: Context, text: String, toastMessage: String = "কপি করা হয়েছে") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("ByabsharKhata", text))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    fun buildDueReminderMessage(shop: Shop, customer: Customer): String {
        val codeBn = BanglaFormat.toBanglaDigits(customer.customerCode)
        val dueBn = BanglaFormat.formatTaka(customer.totalDue)
        return buildString {
            appendLine("আসসালামু আলাইকুম ${customer.name} ভাই/আপা,")
            appendLine("${shop.shopName}-এ আপনার আইডি (#$codeBn) এর মোট বকেয়া: $dueBn।")
            appendLine("অনুগ্রহ করে সুবিধামতো সময়ে বকেয়া পরিশোধ করার অনুরোধ রইলো। ধন্যবাদ।")
        }.trim()
    }

    fun buildVoucherReceiptMessage(shop: Shop, voucher: Voucher): String {
        val codeBn = BanglaFormat.toBanglaDigits(voucher.customerCode)
        return buildString {
            appendLine("🧾 *${shop.shopName}*")
            appendLine("মেমো নং: ${BanglaFormat.toBanglaDigits(voucher.voucherNo)}")
            appendLine("তারিখ: ${BanglaFormat.formatDateTimeReadable(voucher.dateEpochMs)}")
            appendLine("কাস্টমার: ${voucher.customerName} (আইডি: #$codeBn)")
            if (voucher.items.isNotEmpty()) {
                appendLine("----------------")
                appendLine("পণ্যের তালিকা:")
                voucher.items.forEachIndexed { idx, item ->
                    val sl = BanglaFormat.toBanglaDigits(idx + 1)
                    val qty = BanglaFormat.toBanglaDigits(item.qty)
                    val rate = BanglaFormat.formatTaka(item.unitPrice)
                    val total = BanglaFormat.formatTaka(item.lineTotal)
                    appendLine("$sl. ${item.productName} ($qty ${item.unit} × $rate) = $total")
                }
                appendLine("----------------")
            } else if (voucher.itemsSummary.isNotBlank()) {
                appendLine("বিবরণ: ${voucher.itemsSummary}")
            }
            if (voucher.purchaseTotal > 0) {
                appendLine("আজকের কেনাকাটা: ${BanglaFormat.formatTaka(voucher.purchaseTotal)}")
            }
            if (voucher.previousDue > 0) {
                appendLine("পূর্বের বকেয়া: ${BanglaFormat.formatTaka(voucher.previousDue)}")
            }
            appendLine("সর্বমোট পাওনা: ${BanglaFormat.formatTaka(voucher.grandTotal)}")
            appendLine("জমা / পরিশোধ: ${BanglaFormat.formatTaka(voucher.paidAmount)}")
            appendLine("*বর্তমান মোট বকেয়া: ${BanglaFormat.formatTaka(voucher.newDue)}*")
            append("ধন্যবাদ! (প্রস্তুতকারক: ${voucher.createdByName})")
        }
    }

    fun buildStaffInviteMessage(shop: Shop): String {
        val inviteUrl = "https://byabsharkhata.app/join?shop=${shop.shopCode}"
        val deepLink = "byabsharkhata://join?shop=${shop.shopCode}"
        return buildString {
            appendLine("📱 *${shop.shopName}* — স্টাফ জয়েন্ট লগইন আমন্ত্রণ")
            appendLine("")
            appendLine("দোকানের হিসাব একসাথে রাখতে 'ব্যবসার খাতা' অ্যাপে নিচের তথ্য দিয়ে স্টাফ লগইন করুন:")
            appendLine("🏪 দোকান কোড: ${shop.shopCode}")
            appendLine("🔑 স্টাফ পিন: ${BanglaFormat.toBanglaDigits(shop.staffPin)}")
            appendLine("🔗 সরাসরি লিংক: $inviteUrl")
            append("অথবা অ্যাপ লিংক: $deepLink")
        }
    }
}
