package com.vidyalayaa.app.ui.fees

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.push.NotificationBus
import com.vidyalayaa.app.ui.components.InfoRow
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.ShowDatePickerDialog
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatMoney
import com.vidyalayaa.app.util.pretty
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale

fun normalizeFeeStatusLabel(status: String): String = when (status.uppercase()) {
    "PAID" -> "Paid"
    "OVERDUE" -> "Overdue"
    "PARTIAL", "PARTIALLY_PAID" -> "Partially Paid"
    "WAIVED" -> "Waived"
    "VOIDED" -> "Voided"
    else -> "Pending"
}

@Composable
fun MonthlyFeeStatusCardList(
    monthly: List<JsonObject>,
    gatewayEnabled: Boolean,
    onPayMonth: ((List<String>) -> Unit)? = null,
) {
    if (monthly.isEmpty()) return
    val palette = MaterialTheme.brand
    SectionTitle("Month-wise fee status (${monthly.size})")
    monthly.forEach { m ->
        val label = m.nonBlank("label") ?: m.nonBlank("month") ?: "Month"
        val cur = m.nonBlank("currency") ?: "INR"
        val due = m.double("total_due") ?: 0.0
        val paid = m.double("amount_paid") ?: 0.0
        val bal = m.double("balance") ?: 0.0
        val status = m.nonBlank("status") ?: "PENDING"
        val feeIds = m.objects("fees")
            .filter { (it.double("amount_due") ?: 0.0) > (it.double("amount_paid") ?: 0.0) }
            .mapNotNull { it.string("id") }

        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Due ${formatDate(m.nonBlank("due_on"))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                }
                StatusBadge(normalizeFeeStatusLabel(status), positive = status.equals("PAID", ignoreCase = true))
            }
            Spacer(Modifier.height(6.dp))
            InfoRow("Total", formatMoney(due, cur))
            InfoRow("Paid", formatMoney(paid, cur))
            InfoRow("Balance", formatMoney(bal, cur))
            val disc = m.double("discount_amount") ?: 0.0
            val late = m.double("late_fee_amount") ?: 0.0
            if (disc > 0.0) InfoRow("Concessions / Discounts", "-${formatMoney(disc, cur)}")
            if (late > 0.0) InfoRow("Late fees", "+${formatMoney(late, cur)}")
            if (gatewayEnabled && onPayMonth != null && bal > 0.0 && feeIds.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { onPayMonth(feeIds) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Pay online") }
            }
        }
    }
}

@Composable
fun OnlineFeePayDialog(
    container: AppContainer,
    studentId: String,
    academicSessionId: String,
    openFees: List<JsonObject>,
    preselectedIds: List<String>? = null,
    gateway: JsonObject,
    onDismiss: () -> Unit,
    onSettled: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val payable = remember(openFees) {
        openFees.filter {
            it.nonBlank("voided_at") == null &&
                it.nonBlank("status") != "WAIVED" &&
                (it.double("amount_due") ?: 0.0) > (it.double("amount_paid") ?: 0.0)
        }
    }
    var selectedAmounts by remember(payable, preselectedIds) {
        mutableStateOf(
            payable.mapNotNull { f ->
                val id = f.string("id") ?: return@mapNotNull null
                if (preselectedIds != null && !preselectedIds.contains(id)) return@mapNotNull null
                val bal = ((f.double("amount_due") ?: 0.0) - (f.double("amount_paid") ?: 0.0)).coerceAtLeast(0.0)
                if (bal <= 0.0) return@mapNotNull null
                id to String.format(Locale.US, "%.2f", bal)
            }.toMap(),
        )
    }
    var method by remember { mutableStateOf("ONLINE") }
    var note by remember { mutableStateOf("") }
    var createdOrder by remember { mutableStateOf<JsonObject?>(null) }
    var paymentIdInput by remember { mutableStateOf("") }
    var signatureInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val provider = gateway.nonBlank("provider") ?: "SIGNED_CHECKOUT"

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Pay fees online ($provider)") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val order = createdOrder
                if (order == null) {
                    Text(
                        "Fees are marked paid only after gateway payment confirmation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                    payable.forEach { f ->
                        val fid = f.string("id").orEmpty()
                        val bal = ((f.double("amount_due") ?: 0.0) - (f.double("amount_paid") ?: 0.0)).coerceAtLeast(0.0)
                        val checked = selectedAmounts.containsKey(fid)
                        Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceMuted, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { c ->
                                            selectedAmounts = if (c) {
                                                selectedAmounts + (fid to String.format(Locale.US, "%.2f", bal))
                                            } else {
                                                selectedAmounts - fid
                                            }
                                        },
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(f.nonBlank("fee_type") ?: "Fee", style = MaterialTheme.typography.titleSmall)
                                        Text("Due ${formatDate(f.nonBlank("due_on"))} · Bal ${formatMoney(bal)}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                    }
                                }
                                if (checked) {
                                    LabeledField(
                                        "Pay amount",
                                        selectedAmounts[fid].orEmpty(),
                                        { v -> selectedAmounts = selectedAmounts + (fid to v) },
                                        keyboardType = KeyboardType.Decimal,
                                    )
                                }
                            }
                        }
                    }
                    SelectField(
                        label = "Method",
                        value = method,
                        options = listOf("ONLINE", "UPI", "CARD", "BANK_TRANSFER"),
                        onChange = { method = it },
                    )
                    LabeledField("Note (optional)", note, { note = it })
                } else {
                    val ordId = order.nonBlank("gateway_order_id").orEmpty()
                    val checkoutUrl = order.nonBlank("checkout_url").orEmpty()
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceMuted, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Order: $ordId", style = MaterialTheme.typography.titleSmall)
                            Text("Amount: ${formatMoney(order.double("amount") ?: 0.0, order.nonBlank("currency"))} · Pending confirmation", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (checkoutUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val sep = if (checkoutUrl.contains("?")) "&" else "?"
                                val url = "$checkoutUrl${sep}order_id=${Uri.encode(ordId)}"
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Open payment checkout") }
                    }
                    LabeledField("Gateway payment ID", paymentIdInput, { paymentIdInput = it })
                    if (provider != "STRIPE") {
                        LabeledField("Gateway signature (HMAC)", signatureInput, { signatureInput = it })
                    }
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            if (createdOrder == null) {
                Button(
                    enabled = !busy && selectedAmounts.isNotEmpty(),
                    onClick = {
                        val lines = selectedAmounts.entries.mapNotNull { (k, raw) ->
                            val v = raw.toDoubleOrNull() ?: return@mapNotNull null
                            if (v > 0.0) k to v else null
                        }
                        if (lines.isEmpty()) {
                            error = "Select at least one installment with a positive amount."
                            return@Button
                        }
                        busy = true
                        error = null
                        scope.launch {
                            runCatching {
                                container.repo.createOnlineFeeOrder(
                                    buildJsonObject {
                                        put("student_id", studentId)
                                        put("academic_session_id", academicSessionId)
                                        put("payment_method", method)
                                        put("note", note.trim())
                                        put("idempotency_key", java.util.UUID.randomUUID().toString())
                                        put("allocations", buildJsonArray {
                                            lines.forEach { (fid, amt) ->
                                                add(buildJsonObject {
                                                    put("fee_id", fid)
                                                    put("amount", amt)
                                                })
                                            }
                                        })
                                    },
                                )
                            }.onSuccess { createdOrder = it }.onFailure { error = it.friendlyMessage() }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text(if (busy) "Starting…" else "Proceed") }
            } else {
                Button(
                    enabled = !busy && paymentIdInput.isNotBlank() && (provider == "STRIPE" || signatureInput.isNotBlank()),
                    onClick = {
                        val ord = createdOrder ?: return@Button
                        busy = true
                        error = null
                        scope.launch {
                            runCatching {
                                container.repo.verifyOnlineFeePayment(
                                    buildJsonObject {
                                        put("intent_id", ord.string("intent_id").orEmpty())
                                        put("gateway_order_id", ord.nonBlank("gateway_order_id").orEmpty())
                                        put("gateway_payment_id", paymentIdInput.trim())
                                        put("gateway_signature", if (provider == "STRIPE") "stripe_verify" else signatureInput.trim())
                                        put("payment_method", method)
                                    },
                                )
                            }.onSuccess {
                                NotificationBus.emitUpdated()
                                onSettled()
                            }.onFailure { error = it.friendlyMessage() }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text(if (busy) "Verifying…" else "Verify payment") }
            }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun FeeAdjustmentDialog(
    container: AppContainer,
    fee: JsonObject,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf("DISCOUNT") }
    var mode by remember { mutableStateOf("FIXED") }
    var value by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Adjust ${fee.nonBlank("fee_type") ?: "fee"}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField("Type", kind, listOf("DISCOUNT", "SCHOLARSHIP", "CONCESSION", "LATE_FEE"), onChange = { kind = it })
                SelectField("Mode", mode, listOf("FIXED", "PERCENTAGE"), onChange = { mode = it })
                LabeledField(if (mode == "PERCENTAGE") "Rate (%)" else "Amount", value, { value = it }, keyboardType = KeyboardType.Decimal)
                LabeledField("Title", title, { title = it })
                LabeledField("Reason", reason, { reason = it }, singleLine = false)
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && (value.toDoubleOrNull() ?: 0.0) > 0.0 && title.isNotBlank() && reason.trim().length >= 3,
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            container.repo.applyFeeAdjustment(
                                buildJsonObject {
                                    put("fee_id", fee.string("id").orEmpty())
                                    put("kind", kind)
                                    put("mode", mode)
                                    put("value", value.toDouble())
                                    put("title", title.trim())
                                    put("reason", reason.trim())
                                },
                            )
                        }.onSuccess {
                            NotificationBus.emitUpdated()
                            onSaved("${kind.pretty()} applied.")
                        }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Applying…" else "Apply") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun FeeConcessionDialog(
    container: AppContainer,
    studentId: String,
    sessionId: String,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf("SCHOLARSHIP") }
    var mode by remember { mutableStateOf("PERCENTAGE") }
    var value by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Add standing concession") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField("Kind", kind, listOf("DISCOUNT", "SCHOLARSHIP", "CONCESSION"), onChange = { kind = it })
                SelectField("Mode", mode, listOf("PERCENTAGE", "FIXED"), onChange = { mode = it })
                SelectField("Category", category, listOf("", "TUITION", "ADMISSION", "EXAMINATION", "ANNUAL", "TRANSPORT", "OTHER"), onChange = { category = it })
                LabeledField(if (mode == "PERCENTAGE") "Rate (%)" else "Amount", value, { value = it }, keyboardType = KeyboardType.Decimal)
                LabeledField("Title", title, { title = it })
                LabeledField("Reason", reason, { reason = it }, singleLine = false)
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && (value.toDoubleOrNull() ?: 0.0) > 0.0 && title.isNotBlank() && reason.trim().length >= 3,
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            container.repo.createFeeConcession(
                                buildJsonObject {
                                    put("student_id", studentId)
                                    put("academic_session_id", sessionId)
                                    put("kind", kind)
                                    put("mode", mode)
                                    put("value", value.toDouble())
                                    if (category.isNotBlank()) put("category", category)
                                    put("title", title.trim())
                                    put("reason", reason.trim())
                                },
                            )
                        }.onSuccess {
                            NotificationBus.emitUpdated()
                            onSaved("Standing ${kind.pretty()} added.")
                        }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun FeeStudentStructureDialog(
    container: AppContainer,
    studentId: String,
    sessionId: String,
    expectedVersion: Int,
    defaultStart: String,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("Individual Fee Plan") }
    var label by remember { mutableStateOf("Custom Tuition") }
    var category by remember { mutableStateOf("TUITION") }
    var amount by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf("MONTHLY") }
    var dueDate by remember { mutableStateOf(defaultStart) }
    var autoGenerate by remember { mutableStateOf(true) }
    var pickDate by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Student fee plan (v${expectedVersion + 1})") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Plan name", name, { name = it })
                SelectField("Category", category, listOf("TUITION", "ADMISSION", "EXAMINATION", "ANNUAL", "TRANSPORT", "OTHER"), onChange = { category = it })
                LabeledField("Item label", label, { label = it })
                LabeledField("Amount", amount, { amount = it }, keyboardType = KeyboardType.Decimal)
                SelectField("Schedule", frequency, listOf("MONTHLY", "QUARTERLY", "HALF_YEARLY", "ANNUAL", "ONE_TIME", "CUSTOM"), onChange = { frequency = it })
                OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("First due date: ${formatDate(dueDate)}")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = autoGenerate, onCheckedChange = { autoGenerate = it })
                    Text("Auto-generate student fee dues", style = MaterialTheme.typography.bodySmall)
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && (amount.toDoubleOrNull() ?: 0.0) > 0.0 && name.isNotBlank() && label.isNotBlank(),
                onClick = {
                    val amt = amount.toDouble()
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            container.repo.saveStudentFeeStructure(
                                buildJsonObject {
                                    put("student_id", studentId)
                                    put("academic_session_id", sessionId)
                                    put("name", name.trim())
                                    put("expected_version", expectedVersion)
                                    put("auto_generate", autoGenerate)
                                    put("note", "")
                                    put("items", buildJsonArray {
                                        add(buildJsonObject {
                                            put("category", category)
                                            put("label", label.trim())
                                            put("amount", amt)
                                            put("frequency", frequency)
                                            put("first_due_on", dueDate)
                                            if (frequency == "CUSTOM") {
                                                put("custom_schedule", buildJsonArray {
                                                    add(buildJsonObject {
                                                        put("due_on", dueDate)
                                                        put("amount", amt)
                                                    })
                                                })
                                            }
                                        })
                                    })
                                },
                            )
                        }.onSuccess {
                            NotificationBus.emitUpdated()
                            onSaved("Student fee plan saved.")
                        }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save plan") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
    if (pickDate) {
        ShowDatePickerDialog(dueDate, { pickDate = false }) { dueDate = it; pickDate = false }
    }
}

@Composable
fun FeeUpdatePaymentDialog(
    container: AppContainer,
    payment: JsonObject,
    isAdmin: Boolean,
    today: String,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val pid = payment.string("id").orEmpty()
    var status by remember { mutableStateOf("PAID") }
    var date by remember { mutableStateOf(payment.nonBlank("payment_date")?.take(10) ?: today) }
    var method by remember { mutableStateOf(payment.nonBlank("payment_method") ?: "CASH") }
    var reference by remember { mutableStateOf(payment.nonBlank("reference").orEmpty()) }
    var note by remember { mutableStateOf(payment.nonBlank("note").orEmpty()) }
    var receiptNo by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var pickDate by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Update ${payment.nonBlank("receipt_no") ?: "payment"}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField("Status", status, listOf("PAID", "REVERSED"), onChange = { status = it })
                OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Payment date: ${formatDate(date)}")
                }
                if (status == "PAID") {
                    SelectField("Method", method, listOf("CASH", "UPI", "BANK_TRANSFER", "CARD", "CHEQUE", "ONLINE", "OTHER"), onChange = { method = it })
                    LabeledField("Transaction / Ref ID", reference, { reference = it })
                    LabeledField("Note", note, { note = it })
                    if (isAdmin) LabeledField("New receipt no (optional)", receiptNo, { receiptNo = it })
                }
                LabeledField("Audit reason (min 5 chars)", reason, { reason = it }, singleLine = false)
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && reason.trim().length >= 5,
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            container.repo.updateFeePayment(
                                pid,
                                buildJsonObject {
                                    put("payment_date", date)
                                    put("payment_method", method)
                                    put("reference", reference.trim())
                                    put("note", note.trim())
                                    if (isAdmin && receiptNo.isNotBlank()) put("receipt_no", receiptNo.trim())
                                    put("status", status)
                                    put("reason", reason.trim())
                                    put("idempotency_key", java.util.UUID.randomUUID().toString())
                                },
                            )
                        }.onSuccess {
                            NotificationBus.emitUpdated()
                            onSaved("Payment updated ($status).")
                        }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Update payment") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
    if (pickDate) {
        ShowDatePickerDialog(date, { pickDate = false }) { date = it; pickDate = false }
    }
}

@Composable
fun FeeGatewaySettingsTab(
    container: AppContainer,
    initial: JsonObject?,
    isAdmin: Boolean,
    onSaved: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val late = initial?.obj("auto_late_fee")
    var provider by remember(initial) { mutableStateOf(initial?.nonBlank("provider") ?: "SIGNED_CHECKOUT") }
    var enabled by remember(initial) { mutableStateOf(initial?.bool("enabled") ?: false) }
    var mode by remember(initial) { mutableStateOf(initial?.nonBlank("mode") ?: "TEST") }
    var publicKey by remember(initial) { mutableStateOf(initial?.nonBlank("public_key").orEmpty()) }
    var secret by remember { mutableStateOf("") }
    var webhookSecret by remember { mutableStateOf("") }
    var checkoutUrl by remember(initial) { mutableStateOf(initial?.nonBlank("checkout_url").orEmpty()) }
    var autoReminders by remember(initial) { mutableStateOf(initial?.bool("auto_reminders") ?: true) }
    var lateEnabled by remember(initial) { mutableStateOf(late?.bool("enabled") ?: false) }
    var lateMode by remember(initial) { mutableStateOf(late?.nonBlank("mode") ?: "FIXED") }
    var lateValue by remember(initial) { mutableStateOf(late?.double("value")?.toString() ?: "50") }
    var graceDays by remember(initial) { mutableStateOf(late?.int("grace_days")?.toString() ?: "5") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    SurfaceCard {
        Text("Online gateway & fee automation", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        SelectField("Provider", provider, listOf("SIGNED_CHECKOUT", "RAZORPAY", "STRIPE"), onChange = { if (isAdmin) provider = it })
        Spacer(Modifier.height(8.dp))
        SelectField("Mode", mode, listOf("TEST", "LIVE"), onChange = { if (isAdmin) mode = it })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = enabled, onCheckedChange = { if (isAdmin) enabled = it }, enabled = isAdmin)
            Text("Enable parent online payments")
        }
        if (isAdmin) {
            LabeledField("Public / API Key", publicKey, { publicKey = it })
            Spacer(Modifier.height(6.dp))
            LabeledField("Secret key (blank = keep existing)", secret, { secret = it })
            Spacer(Modifier.height(6.dp))
            LabeledField("Webhook secret (optional)", webhookSecret, { webhookSecret = it })
            Spacer(Modifier.height(6.dp))
            LabeledField("Hosted checkout URL (optional)", checkoutUrl, { checkoutUrl = it })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = autoReminders, onCheckedChange = { if (isAdmin) autoReminders = it }, enabled = isAdmin)
            Text("Send automated fee due reminders")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = lateEnabled, onCheckedChange = { if (isAdmin) lateEnabled = it }, enabled = isAdmin)
            Text("Auto-apply late fee after grace period")
        }
        if (lateEnabled && isAdmin) {
            SelectField("Late fee mode", lateMode, listOf("FIXED", "PERCENTAGE"), onChange = { lateMode = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Value", lateValue, { lateValue = it }, keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                LabeledField("Grace days", graceDays, { graceDays = it }, keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
            }
        }
        error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
        if (isAdmin) {
            Spacer(Modifier.height(10.dp))
            Button(
                enabled = !busy,
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            container.repo.saveFeeGateway(
                                buildJsonObject {
                                    put("provider", provider)
                                    put("enabled", enabled)
                                    put("mode", mode)
                                    put("public_key", publicKey.trim())
                                    if (secret.isNotBlank()) put("secret", secret.trim())
                                    if (webhookSecret.isNotBlank()) put("webhook_secret", webhookSecret.trim())
                                    put("checkout_url", checkoutUrl.trim())
                                    put("auto_reminders", autoReminders)
                                    put("auto_late_fee", buildJsonObject {
                                        put("enabled", lateEnabled)
                                        put("mode", lateMode)
                                        put("value", lateValue.toDoubleOrNull() ?: 50.0)
                                        put("grace_days", graceDays.toIntOrNull() ?: 5)
                                    })
                                },
                            )
                        }.onSuccess {
                            secret = ""
                            webhookSecret = ""
                            onSaved("Gateway and automation configuration saved.")
                        }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (busy) "Saving…" else "Save gateway settings") }
        }
    }
}

@Composable
fun FeeAnalyticsExtrasSection(
    report: JsonObject,
    onSelectStudent: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val defaulters = report.objects("defaulters")
    if (defaulters.isNotEmpty()) {
        SectionTitle("Defaulters & overdue balances (${defaulters.size})")
        defaulters.forEach { d ->
            val sid = d.string("student_id").orEmpty()
            val cur = d.nonBlank("currency") ?: "INR"
            SurfaceCard(onClick = { if (sid.isNotBlank()) onSelectStudent(sid) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(d.nonBlank("student_name") ?: "Student", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${d.nonBlank("student_code") ?: ""} · ${d.nonBlank("class_label") ?: "—"} · Oldest due ${formatDate(d.nonBlank("oldest_due_on"))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(formatMoney(d.double("overdue_amount") ?: 0.0, cur), color = palette.dangerInk, fontWeight = FontWeight.SemiBold)
                        Text("Bal ${formatMoney(d.double("total_outstanding") ?: 0.0, cur)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    val monthly = report.objects("monthly_analytics")
    if (monthly.isNotEmpty()) {
        SectionTitle("Month-wise collections analytics")
        SurfaceCard {
            monthly.forEachIndexed { idx, m ->
                if (idx > 0) HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 6.dp))
                val cur = m.nonBlank("currency") ?: "INR"
                InfoRow(
                    m.nonBlank("month") ?: "—",
                    "Col ${formatMoney(m.double("collected") ?: 0.0, cur)} / Exp ${formatMoney(m.double("expected") ?: 0.0, cur)}",
                )
            }
        }
    }

    val methods = report.objects("method_breakdown")
    if (methods.isNotEmpty()) {
        SectionTitle("Collections by payment method")
        SurfaceCard {
            methods.forEachIndexed { idx, mb ->
                if (idx > 0) HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 6.dp))
                InfoRow(
                    "${(mb.nonBlank("payment_method") ?: "").pretty()} (${mb.int("payments_count") ?: 0})",
                    formatMoney(mb.double("total_amount") ?: 0.0, mb.nonBlank("currency")),
                )
            }
        }
    }
}
