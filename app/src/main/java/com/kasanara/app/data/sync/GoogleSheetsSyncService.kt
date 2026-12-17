package com.kasanara.app.data.sync

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import androidx.room.withTransaction
import com.kasanara.app.BuildConfig
import com.kasanara.app.data.db.BudgetEntity
import com.kasanara.app.data.db.CategoryEntity
import com.kasanara.app.data.db.KasanaraDatabase
import com.kasanara.app.data.db.TransactionEntity
import com.kasanara.app.data.db.WalletEntity
import com.kasanara.app.data.repository.DomainCalculations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant

data class GoogleSheetsConfig(
    val clientId: String,
    val spreadsheetId: String,
    val isConnected: Boolean,
    val autoSync: Boolean
)

data class SyncResult(
    val pushed: Int,
    val pulled: Int,
    val spreadsheetId: String
)

class GoogleSheetsSyncService(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("kasanara_sheets_prefs", Context.MODE_PRIVATE)
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val REDIRECT_URI = "com.kasanara.app:/oauth2redirect"
        private const val SCOPE = "https://www.googleapis.com/auth/drive.file"
        private const val DRIVE_API = "https://www.googleapis.com/drive/v3/files"
        private const val SHEETS_API = "https://sheets.googleapis.com/v4/spreadsheets"

        private val WALLET_COLS = listOf("id", "name", "wallet_type", "currency", "initial_balance", "current_balance", "is_deleted", "updated_at")
        private val CAT_COLS = listOf("id", "name", "category_type", "color", "is_deleted", "updated_at")
        private val BUDGET_COLS = listOf("id", "name", "category", "wallet", "amount_limit", "period", "start_date", "end_date", "is_deleted", "updated_at")
        private val TX_COLS = listOf("id", "transaction_type", "amount", "date", "description", "wallet", "target_wallet", "category", "budget", "is_deleted", "updated_at")
    }

    fun getConfig(): GoogleSheetsConfig = GoogleSheetsConfig(
        clientId = (prefs.getString("client_id", "") ?: "").ifBlank { BuildConfig.GOOGLE_CLIENT_ID },
        spreadsheetId = prefs.getString("spreadsheet_id", "") ?: "",
        isConnected = !prefs.getString("access_token", "").isNullOrBlank() ||
            !prefs.getString("refresh_token", "").isNullOrBlank(),
        autoSync = prefs.getBoolean("auto_sync", true)
    )

    fun saveConfig(clientId: String? = null, spreadsheetId: String? = null, autoSync: Boolean? = null) {
        prefs.edit().apply {
            if (clientId != null) putString("client_id", clientId.trim())
            if (spreadsheetId != null) putString("spreadsheet_id", spreadsheetId.trim())
            if (autoSync != null) putBoolean("auto_sync", autoSync)
        }.apply()
    }

    fun disconnect() {
        prefs.edit()
            .remove("access_token")
            .remove("refresh_token")
            .remove("expires_at")
            .apply()
    }

    fun launchGoogleSignIn(context: Context, clientIdInput: String = "") {
        val cid = clientIdInput.trim().ifBlank { BuildConfig.GOOGLE_CLIENT_ID.trim() }
        require(cid.isNotBlank()) { "Konfigurasi Google Client ID belum diisi oleh pengembang." }
        saveConfig(clientId = cid)

        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val verifier = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        prefs.edit().putString("pkce_verifier", verifier).apply()

        val authUri = Uri.parse("https://accounts.google.com/o/oauth2/v2/auth").buildUpon()
            .appendQueryParameter("client_id", cid)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("scope", SCOPE)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("access_type", "offline")
            .appendQueryParameter("prompt", "consent")
            .build()

        CustomTabsIntent.Builder().build().launchUrl(context, authUri)
    }

    suspend fun handleOAuthRedirect(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        if (uri.scheme != "com.kasanara.app") return@withContext false
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) throw IllegalStateException("Login Google dibatalkan: $error")
        val code = uri.getQueryParameter("code") ?: throw IllegalStateException("Kode otorisasi tidak ditemukan.")
        val cid = prefs.getString("client_id", "") ?: ""
        val verifier = prefs.getString("pkce_verifier", "") ?: ""
        require(cid.isNotBlank() && verifier.isNotBlank()) { "Sesi OAuth kedaluwarsa, silakan ulangi." }

        val body = FormBody.Builder()
            .add("client_id", cid)
            .add("code", code)
            .add("code_verifier", verifier)
            .add("redirect_uri", REDIRECT_URI)
            .add("grant_type", "authorization_code")
            .build()

        val req = Request.Builder().url("https://oauth2.googleapis.com/token").post(body).build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string() ?: ""
            if (!resp.isSuccessful) throw IllegalStateException("Gagal tukar token (${resp.code}): $raw")
            saveTokenJson(json.parseToJsonElement(raw).jsonObject)
        }
        true
    }

    private fun saveTokenJson(obj: JsonObject) {
        val access = obj["access_token"]?.jsonPrimitive?.content
        val refresh = obj["refresh_token"]?.jsonPrimitive?.content
        val expiresIn = obj["expires_in"]?.jsonPrimitive?.content?.toLongOrNull() ?: 3600L
        prefs.edit().apply {
            if (!access.isNullOrBlank()) putString("access_token", access)
            if (!refresh.isNullOrBlank()) putString("refresh_token", refresh)
            putLong("expires_at", System.currentTimeMillis() + expiresIn * 1000L - 30_000L)
        }.apply()
    }

    private fun getValidAccessToken(): String {
        val access = prefs.getString("access_token", "") ?: ""
        val expiresAt = prefs.getLong("expires_at", 0L)
        if (access.isNotBlank() && System.currentTimeMillis() < expiresAt) return access

        val refresh = prefs.getString("refresh_token", "") ?: ""
        val cid = prefs.getString("client_id", "") ?: ""
        if (refresh.isBlank() || cid.isBlank()) {
            throw IllegalStateException("Sesi Google berakhir. Silakan hubungkan ulang akun Google.")
        }
        val body = FormBody.Builder()
            .add("client_id", cid)
            .add("refresh_token", refresh)
            .add("grant_type", "refresh_token")
            .build()
        val req = Request.Builder().url("https://oauth2.googleapis.com/token").post(body).build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string() ?: ""
            if (!resp.isSuccessful) throw IllegalStateException("Gagal refresh token (${resp.code}).")
            val obj = json.parseToJsonElement(raw).jsonObject
            saveTokenJson(obj)
            return obj["access_token"]?.jsonPrimitive?.content
                ?: throw IllegalStateException("Token akses kosong.")
        }
    }

    private fun ensureSpreadsheet(token: String): String {
        val savedId = prefs.getString("spreadsheet_id", "") ?: ""
        if (savedId.isNotBlank()) return savedId

        val q = URLEncoder.encode(
            "name='Kasanara - Data' and mimeType='application/vnd.google-apps.spreadsheet' and trashed=false",
            "UTF-8"
        )
        val searchReq = Request.Builder()
            .url("$DRIVE_API?q=$q&fields=files(id,name)")
            .addHeader("Authorization", "Bearer $token")
            .build()
        client.newCall(searchReq).execute().use { resp ->
            if (resp.isSuccessful) {
                val files = json.parseToJsonElement(resp.body?.string() ?: "{}").jsonObject["files"]?.jsonArray
                val existingId = files?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
                if (!existingId.isNullOrBlank()) {
                    saveConfig(spreadsheetId = existingId)
                    return existingId
                }
            }
        }

        val createBody = buildJsonObject {
            put("properties", buildJsonObject { put("title", "Kasanara - Data") })
            put("sheets", buildJsonArray {
                listOf("Wallets", "Categories", "Budgets", "Transactions").forEach { title ->
                    add(buildJsonObject { put("properties", buildJsonObject { put("title", title) }) })
                }
            })
        }.toString().toRequestBody("application/json".toMediaType())

        val createReq = Request.Builder()
            .url(SHEETS_API)
            .post(createBody)
            .addHeader("Authorization", "Bearer $token")
            .build()
        client.newCall(createReq).execute().use { resp ->
            val raw = resp.body?.string() ?: ""
            if (!resp.isSuccessful) throw IllegalStateException("Gagal membuat Spreadsheet (${resp.code}): $raw")
            val newId = json.parseToJsonElement(raw).jsonObject["spreadsheetId"]?.jsonPrimitive?.content
                ?: throw IllegalStateException("ID Spreadsheet tidak diterima.")
            saveConfig(spreadsheetId = newId)
            return newId
        }
    }

    private fun readSheetRows(token: String, sheetId: String, tab: String): List<List<String>> {
        val req = Request.Builder()
            .url("$SHEETS_API/$sheetId/values/$tab!A1:Z5000")
            .addHeader("Authorization", "Bearer $token")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val values = json.parseToJsonElement(resp.body?.string() ?: "{}").jsonObject["values"]?.jsonArray
                ?: return emptyList()
            return values.map { row -> row.jsonArray.map { it.jsonPrimitive.content } }
        }
    }

    private fun writeSheetRows(token: String, sheetId: String, tab: String, header: List<String>, rows: List<List<String>>) {
        val clearReq = Request.Builder()
            .url("$SHEETS_API/$sheetId/values/$tab!A1:Z5000:clear")
            .post("{}".toRequestBody("application/json".toMediaType()))
            .addHeader("Authorization", "Bearer $token")
            .build()
        client.newCall(clearReq).execute().close()

        val allValues = listOf(header) + rows
        val payload = buildJsonObject {
            put("values", JsonArray(allValues.map { r -> JsonArray(r.map { JsonPrimitive(it) }) }))
        }.toString().toRequestBody("application/json".toMediaType())

        val putReq = Request.Builder()
            .url("$SHEETS_API/$sheetId/values/$tab!A1?valueInputOption=RAW")
            .put(payload)
            .addHeader("Authorization", "Bearer $token")
            .build()
        client.newCall(putReq).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Gagal menulis tab $tab (${resp.code}).")
        }
    }

    private fun parseNum(v: String?): Double {
        if (v.isNullOrBlank()) return 0.0
        val cleaned = v.replace(Regex("[^0-9.-]"), "")
        return cleaned.toDoubleOrNull() ?: 0.0
    }

    suspend fun syncTwoWay(db: KasanaraDatabase): SyncResult = withContext(Dispatchers.IO) {
        val token = getValidAccessToken()
        val sheetId = ensureSpreadsheet(token)
        var pulled = 0
        var pushed = 0

        val now = Instant.now().toString()

        // 1. Wallets
        val remoteWallets = readSheetRows(token, sheetId, "Wallets").drop(1).mapNotNull { r ->
            val id = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            WalletEntity(
                id = id,
                name = r.getOrNull(1) ?: "Dompet",
                walletType = r.getOrNull(2)?.ifBlank { "bank" } ?: "bank",
                currency = r.getOrNull(3)?.ifBlank { "IDR" } ?: "IDR",
                initialBalance = parseNum(r.getOrNull(4)),
                currentBalance = parseNum(r.getOrNull(5)),
                isDeleted = r.getOrNull(6).equals("true", ignoreCase = true),
                updatedAt = r.getOrNull(7)?.ifBlank { now } ?: now
            )
        }
        val localWallets = db.walletDao().getActive()
        val mergedWallets = mergeByUpdatedAt(localWallets, remoteWallets, { it.id }, { it.updatedAt }) { pulled++ }

        // 2. Categories
        val remoteCats = readSheetRows(token, sheetId, "Categories").drop(1).mapNotNull { r ->
            val id = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            CategoryEntity(
                id = id,
                name = r.getOrNull(1) ?: "Kategori",
                categoryType = r.getOrNull(2)?.ifBlank { "expense" } ?: "expense",
                color = r.getOrNull(3)?.ifBlank { "#E85D35" } ?: "#E85D35",
                isDeleted = r.getOrNull(4).equals("true", ignoreCase = true),
                updatedAt = r.getOrNull(5)?.ifBlank { now } ?: now
            )
        }
        val localCats = db.categoryDao().getActive()
        val mergedCats = mergeByUpdatedAt(localCats, remoteCats, { it.id }, { it.updatedAt }) { pulled++ }

        // 3. Budgets
        val remoteBudgets = readSheetRows(token, sheetId, "Budgets").drop(1).mapNotNull { r ->
            val id = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            BudgetEntity(
                id = id,
                name = r.getOrNull(1) ?: "Anggaran",
                category = r.getOrNull(2) ?: "",
                wallet = r.getOrNull(3)?.takeIf { it.isNotBlank() },
                amountLimit = parseNum(r.getOrNull(4)),
                period = r.getOrNull(5)?.ifBlank { "monthly" } ?: "monthly",
                startDate = r.getOrNull(6) ?: "",
                endDate = r.getOrNull(7) ?: "",
                isDeleted = r.getOrNull(8).equals("true", ignoreCase = true),
                updatedAt = r.getOrNull(9)?.ifBlank { now } ?: now
            )
        }
        val localBudgets = db.budgetDao().getActive()
        val mergedBudgets = mergeByUpdatedAt(localBudgets, remoteBudgets, { it.id }, { it.updatedAt }) { pulled++ }

        // 4. Transactions
        val remoteTxs = readSheetRows(token, sheetId, "Transactions").drop(1).mapNotNull { r ->
            val id = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            TransactionEntity(
                id = id,
                transactionType = r.getOrNull(1)?.ifBlank { "expense" } ?: "expense",
                amount = parseNum(r.getOrNull(2)),
                date = r.getOrNull(3) ?: "",
                description = r.getOrNull(4) ?: "",
                wallet = r.getOrNull(5) ?: "",
                targetWallet = r.getOrNull(6)?.takeIf { it.isNotBlank() },
                category = r.getOrNull(7)?.takeIf { it.isNotBlank() },
                budget = r.getOrNull(8)?.takeIf { it.isNotBlank() },
                isDeleted = r.getOrNull(9).equals("true", ignoreCase = true),
                updatedAt = r.getOrNull(10)?.ifBlank { now } ?: now
            )
        }
        val localTxs = db.transactionDao().getActive()
        val mergedTxs = mergeByUpdatedAt(localTxs, remoteTxs, { it.id }, { it.updatedAt }) { pulled++ }

        val recalcWallets = DomainCalculations.recalculateWalletBalances(mergedWallets, mergedTxs, now)

        db.withTransaction {
            db.walletDao().upsertAll(recalcWallets)
            db.categoryDao().upsertAll(mergedCats)
            db.budgetDao().upsertAll(mergedBudgets)
            db.transactionDao().upsertAll(mergedTxs)
        }

        // Push merged active rows to Google Sheets
        val activeW = recalcWallets.filter { !it.isDeleted }
        val activeC = mergedCats.filter { !it.isDeleted }
        val activeB = mergedBudgets.filter { !it.isDeleted }
        val activeT = mergedTxs.filter { !it.isDeleted }

        writeSheetRows(token, sheetId, "Wallets", WALLET_COLS, activeW.map {
            listOf(it.id, it.name, it.walletType, it.currency, it.initialBalance.toString(), it.currentBalance.toString(), it.isDeleted.toString(), it.updatedAt)
        })
        writeSheetRows(token, sheetId, "Categories", CAT_COLS, activeC.map {
            listOf(it.id, it.name, it.categoryType, it.color, it.isDeleted.toString(), it.updatedAt)
        })
        writeSheetRows(token, sheetId, "Budgets", BUDGET_COLS, activeB.map {
            listOf(it.id, it.name, it.category, it.wallet ?: "", it.amountLimit.toString(), it.period, it.startDate, it.endDate, it.isDeleted.toString(), it.updatedAt)
        })
        writeSheetRows(token, sheetId, "Transactions", TX_COLS, activeT.map {
            listOf(it.id, it.transactionType, it.amount.toString(), it.date, it.description, it.wallet, it.targetWallet ?: "", it.category ?: "", it.budget ?: "", it.isDeleted.toString(), it.updatedAt)
        })
        pushed = activeW.size + activeC.size + activeB.size + activeT.size

        SyncResult(pushed = pushed, pulled = pulled, spreadsheetId = sheetId)
    }

    private inline fun <T> mergeByUpdatedAt(
        local: List<T>,
        remote: List<T>,
        idOf: (T) -> String,
        updatedOf: (T) -> String,
        onPulled: () -> Unit
    ): List<T> {
        val map = LinkedHashMap<String, T>()
        local.forEach { map[idOf(it)] = it }
        remote.forEach { r ->
            val id = idOf(r)
            val l = map[id]
            if (l == null || updatedOf(r) > updatedOf(l)) {
                map[id] = r
                onPulled()
            }
        }
        return map.values.toList()
    }
}
