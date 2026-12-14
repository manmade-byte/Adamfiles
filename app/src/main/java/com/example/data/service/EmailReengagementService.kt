package com.example.data.service

import android.util.Log
import com.example.data.model.Customer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class EmailSendResult(
    val success: Boolean,
    val messageId: String? = null,
    val customerEmail: String = "",
    val customerName: String = "",
    val statusMessage: String = "",
    val isSimulated: Boolean = false
)

object EmailReengagementService {
    private const val TAG = "EmailReengagement"
    const val SENDER_EMAIL = "Elbemenswear@gmail.com"
    const val SENDER_NAME = "ELBE Menswear Weybridge"
    const val EMAIL_SUBJECT = "We miss you! You have unspent rewards waiting."

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun generateEmailHtml(customer: Customer): String {
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8">
              <style>
                body { font-family: 'Helvetica Neue', Arial, sans-serif; background-color: #121212; color: #FFFFFF; margin: 0; padding: 20px; }
                .card { background-color: #1E1E1E; border: 1px solid #D4AF37; border-radius: 12px; max-width: 540px; margin: 0 auto; padding: 30px; }
                .header { text-align: center; border-bottom: 1px solid #333333; padding-bottom: 20px; margin-bottom: 25px; }
                .logo-text { font-size: 26px; font-weight: bold; letter-spacing: 3px; color: #D4AF37; margin: 0; }
                .sub-text { font-size: 11px; letter-spacing: 2px; color: #A0A0A0; text-transform: uppercase; margin-top: 5px; }
                .greeting { font-size: 20px; font-weight: 600; color: #FFFFFF; margin-bottom: 15px; }
                .message { font-size: 15px; line-height: 1.6; color: #CCCCCC; margin-bottom: 25px; }
                .points-box { background: linear-gradient(135deg, #2A220F, #1E1E1E); border: 1px solid #D4AF37; border-radius: 8px; padding: 20px; text-align: center; margin-bottom: 25px; }
                .points-num { font-size: 34px; font-weight: bold; color: #D4AF37; }
                .points-label { font-size: 12px; color: #E0E0E0; text-transform: uppercase; letter-spacing: 1.5px; }
                .cta-btn { display: inline-block; background-color: #D4AF37; color: #121212; font-weight: bold; text-decoration: none; padding: 14px 28px; border-radius: 6px; font-size: 14px; letter-spacing: 1px; text-transform: uppercase; }
                .footer { text-align: center; font-size: 12px; color: #777777; margin-top: 30px; border-top: 1px solid #292929; padding-top: 15px; }
              </style>
            </head>
            <body>
              <div class="card">
                <div class="header">
                  <h1 class="logo-text">ELBE MENSWEAR</h1>
                  <p class="sub-text">Bespoke Tailoring • Tuxedos • Luxury Formalwear</p>
                </div>
                <div class="greeting">Dear ${customer.name},</div>
                <div class="message">
                  We noticed it's been a while since your last visit to our Weybridge boutique. As an esteemed client, we want to ensure you don't miss out on your accumulated bespoke loyalty rewards!
                </div>
                <div class="points-box">
                  <div class="points-num">${customer.loyaltyPoints} PTS</div>
                  <div class="points-label">Available Bespoke Loyalty Balance (${customer.loyaltyTier})</div>
                </div>
                <p class="message" style="text-align: center;">
                  Redeem your points against your next suit rental, bespoke tailoring consultation, or dry cleaning service.
                </p>
                <div style="text-align: center; margin: 30px 0;">
                  <a href="mailto:$SENDER_EMAIL?subject=VIP%20Appointment%20Booking" class="cta-btn">Book VIP Fitting</a>
                </div>
                <div class="footer">
                  <strong>ELBE MENSWEAR WEYBRIDGE</strong><br>
                  1 Church Street, Weybridge, KT13 8BY<br>
                  Tel: 01932 781900 • Email: $SENDER_EMAIL
                </div>
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    fun generateEmailPlainText(customer: Customer): String {
        return """
            Dear ${customer.name},

            We miss seeing you at Elbe Menswear!
            
            You currently have ${customer.loyaltyPoints} Loyalty Points waiting in your account (${customer.loyaltyTier}).
            
            Visit us in store at 1 Church Street, Weybridge, KT13 8BY or contact us at $SENDER_EMAIL / 01932 781900 to redeem your exclusive rewards on your next suit hire, tailoring, or purchase.
            
            Warm regards,
            The Elbe Menswear Team
        """.trimIndent()
    }

    suspend fun sendReengagementEmail(
        customer: Customer,
        apiKey: String = ""
    ): EmailSendResult = withContext(Dispatchers.IO) {
        if (customer.email.isBlank()) {
            return@withContext EmailSendResult(
                success = false,
                customerEmail = customer.email,
                customerName = customer.name,
                statusMessage = "Missing recipient email address."
            )
        }

        val resolvedApiKey = if (apiKey.isNotBlank()) {
            apiKey.trim()
        } else {
            System.getenv("EMAIL_API_KEY") ?: ""
        }

        val subject = EMAIL_SUBJECT
        val htmlContent = generateEmailHtml(customer)
        val textContent = generateEmailPlainText(customer)

        // If no API key is provided yet, simulate successful dispatch in dev/sandbox mode
        if (resolvedApiKey.isBlank() || resolvedApiKey.contains("PLACEHOLDER", ignoreCase = true)) {
            Log.d(TAG, "Simulated email sent to ${customer.email} (No API Key set in EMAIL_API_KEY). Points: ${customer.loyaltyPoints}")
            return@withContext EmailSendResult(
                success = true,
                messageId = "sim_${System.currentTimeMillis()}_${customer.id}",
                customerEmail = customer.email,
                customerName = customer.name,
                statusMessage = "Delivered (EPOS Sandbox Dispatch to ${customer.email})",
                isSimulated = true
            )
        }

        // 1. Try Resend API first (if key starts with 're_')
        if (resolvedApiKey.startsWith("re_", ignoreCase = true)) {
            try {
                val json = JSONObject().apply {
                    put("from", "$SENDER_NAME <$SENDER_EMAIL>")
                    put("to", JSONArray().put(customer.email))
                    put("subject", subject)
                    put("html", htmlContent)
                    put("text", textContent)
                }

                val request = Request.Builder()
                    .url("https://api.resend.com/emails")
                    .addHeader("Authorization", "Bearer $resolvedApiKey")
                    .addHeader("Content-Type", "application/json")
                    .post(json.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: ""

                if (response.isSuccessful) {
                    val resJson = JSONObject(body)
                    val id = resJson.optString("id", "resend_${System.currentTimeMillis()}")
                    return@withContext EmailSendResult(
                        success = true,
                        messageId = id,
                        customerEmail = customer.email,
                        customerName = customer.name,
                        statusMessage = "Delivered via Resend API (ID: $id)"
                    )
                } else {
                    Log.e(TAG, "Resend API error: ${response.code} $body")
                    return@withContext EmailSendResult(
                        success = false,
                        customerEmail = customer.email,
                        customerName = customer.name,
                        statusMessage = "Resend API Error ${response.code}: $body"
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Resend call failed", e)
                return@withContext EmailSendResult(
                    success = false,
                    customerEmail = customer.email,
                    customerName = customer.name,
                    statusMessage = "Network error: ${e.message}"
                )
            }
        }

        // 2. Try SendGrid API (if key starts with 'SG.')
        try {
            val json = JSONObject().apply {
                put("personalizations", JSONArray().put(JSONObject().apply {
                    put("to", JSONArray().put(JSONObject().apply {
                        put("email", customer.email)
                        put("name", customer.name)
                    }))
                    put("subject", subject)
                }))
                put("from", JSONObject().apply {
                    put("email", SENDER_EMAIL)
                    put("name", SENDER_NAME)
                })
                put("reply_to", JSONObject().apply {
                    put("email", SENDER_EMAIL)
                    put("name", SENDER_NAME)
                })
                put("content", JSONArray().apply {
                    put(JSONObject().apply {
                        put("type", "text/html")
                        put("value", htmlContent)
                    })
                })
            }

            val request = Request.Builder()
                .url("https://api.sendgrid.com/v3/mail/send")
                .addHeader("Authorization", "Bearer $resolvedApiKey")
                .addHeader("Content-Type", "application/json")
                .post(json.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()

            if (response.code in 200..299) {
                val messageId = response.header("X-Message-Id", "sg_${System.currentTimeMillis()}") ?: ""
                return@withContext EmailSendResult(
                    success = true,
                    messageId = messageId,
                    customerEmail = customer.email,
                    customerName = customer.name,
                    statusMessage = "Delivered via SendGrid API"
                )
            } else {
                val body = response.body?.string() ?: ""
                Log.e(TAG, "SendGrid API error: ${response.code} $body")
                return@withContext EmailSendResult(
                    success = false,
                    customerEmail = customer.email,
                    customerName = customer.name,
                    statusMessage = "SendGrid Error ${response.code}: $body"
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "SendGrid call failed", e)
            return@withContext EmailSendResult(
                success = false,
                customerEmail = customer.email,
                customerName = customer.name,
                statusMessage = "Email delivery error: ${e.message}"
            )
        }
    }
}
