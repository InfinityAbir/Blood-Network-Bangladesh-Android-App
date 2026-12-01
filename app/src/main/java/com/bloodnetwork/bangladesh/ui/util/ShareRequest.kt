package com.bloodnetwork.bangladesh.ui.util

import android.content.Context
import android.content.Intent
import com.bloodnetwork.bangladesh.R

/**
 * Shares a blood request as plain text (WhatsApp, Messenger, Facebook, SMS...). Contact phone is
 * included only when the requester shares their own request, never for someone else's.
 */
object ShareRequest {
    fun share(
        context: Context,
        bloodGroup: String,
        units: Int,
        hospital: String,
        location: String,
        neededBy: String,
        urgency: String?,
        contactPhone: String?,
        bangla: Boolean,
    ) {
        val link = context.getString(R.string.play_store_url)
        val urgent = when (urgency) {
            "Critical" -> if (bangla) "অত্যন্ত জরুরি · " else "CRITICAL · "
            "Urgent" -> if (bangla) "জরুরি · " else "URGENT · "
            else -> ""
        }
        val text = if (bangla) buildString {
            appendLine("🩸 ${urgent}$bloodGroup রক্ত প্রয়োজন")
            appendLine("$units ব্যাগ · $hospital")
            if (location.isNotBlank()) appendLine("📍 $location")
            if (neededBy.isNotBlank()) appendLine("📅 প্রয়োজন: $neededBy")
            if (!contactPhone.isNullOrBlank()) appendLine("📞 যোগাযোগ: $contactPhone")
            appendLine()
            appendLine("ব্লাড নেটওয়ার্ক বিডি অ্যাপে দাতা হিসেবে যোগ দিন বা সাহায্য করুন:")
            append(link)
        } else buildString {
            appendLine("🩸 ${urgent}$bloodGroup blood needed")
            appendLine("$units bag(s) · $hospital")
            if (location.isNotBlank()) appendLine("📍 $location")
            if (neededBy.isNotBlank()) appendLine("📅 Needed by: $neededBy")
            if (!contactPhone.isNullOrBlank()) appendLine("📞 Contact: $contactPhone")
            appendLine()
            appendLine("Can you donate or help spread the word? Join Blood Network BD:")
            append(link)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(
            Intent.createChooser(intent, if (bangla) "অনুরোধ শেয়ার করুন" else "Share request")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
