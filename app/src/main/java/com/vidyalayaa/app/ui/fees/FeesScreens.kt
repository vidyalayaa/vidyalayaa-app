package com.vidyalayaa.app.ui.fees

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InfoRow
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.LoadState
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatMoney
import com.vidyalayaa.app.util.formatNumber
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.todayIso
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

private fun Me.allows(permission: String): Boolean =
    school?.permissions?.contains(permission) == true

@Composable
fun FeesScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var sessions by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var sessionId by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var students by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var structures by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var routes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            val options = container.repo.feeOptions()
            sessions = options.objects("sessions")
            if (sessionId == null) {
                sessionId = sessions.firstOrNull { it["is_current"]?.toString() == "true" }?.string("id")
                    ?: sessions.firstOrNull()?.string("id")
            }
            structures = runCatching { container.api.get("/fees/structures").jsonObjects() }.getOrDefault(emptyList())
            routes = runCatching { container.api.get("/fees/routes").jsonObjects() }.getOrDefault(emptyList())
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(sessionId, search) {
        val id = sessionId ?: return@LaunchedEffect
        delay(if (search.isBlank()) 0 else 350)
        runCatching {
            container.repo.feeStudents(id, search)
        }.onSuccess {
            students = it
            error = null
        }.onFailure {
            if (students.isEmpty()) error = it.friendlyMessage()
            offline = it.isOffline()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("Fees", "Assessments, payments and transport")
        if (loading) {
            InlineLoading()
            return@Column
        }
        if (error != null && students.isEmpty()) {
            ErrorState(error!!, offline) { refresh++ }
            return@Column
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            if (sessions.size > 1) {
                Row(
                    Modifier.fillMaxWidth().horizontalScrollCompat(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    sessions.take(5).forEach { session ->
                        FilterChip(
                            selected = session.string("id") == sessionId,
                            onClick = { sessionId = session.string("id") },
                            label = { Text(session.nonBlank("name") ?: "Session") },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Find a student") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Students", students.size.toString(), modifier = Modifier.weight(1f))
                StatTile(
                    "Fee structures",
                    structures.size.toString(),
                    accent = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }
            SectionTitle("Students")
            if (students.isEmpty()) {
                EmptyState("No students match", "Choose a session or search by name or code.")
            }
            students.forEach { student ->
                val id = student.string("id").orEmpty()
                SurfaceCard(
                    modifier = Modifier.padding(bottom = 6.dp),
                    onClick = { if (id.isNotBlank()) nav.navigate("fee-student/$id") },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(student.nonBlank("name") ?: "Student", style = MaterialTheme.typography.titleMedium)
                            Text(
                                student.nonBlank("student_code").orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("Statement ›")
                    }
                }
            }
            if (structures.isNotEmpty()) {
                SectionTitle("Fee structures")
                SurfaceCard {
                    structures.take(10).forEach { structure ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    structure.nonBlank("name") ?: structure.nonBlank("fee_type") ?: "Structure",
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    listOfNotNull(
                                        structure.nonBlank("grade"),
                                        structure.nonBlank("category")?.pretty(),
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                structure.double("amount")?.let { formatMoney(it) }
                                    ?: structure.nonBlank("amount") ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            if (routes.isNotEmpty()) {
                SectionTitle("Transport routes")
                SurfaceCard {
                    routes.take(10).forEach { route ->
                        InfoRow(
                            route.nonBlank("name") ?: "Route",
                            route.double("amount")?.let { formatMoney(it) } ?: route.nonBlank("monthly_fee") ?: "—",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.horizontalScrollCompat(): Modifier {
    val state = rememberScrollState()
    return this.then(Modifier.horizontalScroll(state))
}

private fun kotlinx.serialization.json.JsonElement.jsonObjects(): List<JsonObject> {
    val body = this as? JsonObject ?: return emptyList()
    return body.objects("data").ifEmpty { body.objects("items") }
}

@Composable
fun FeeStudentScreen(
    container: AppContainer,
    me: Me,
    studentId: String,
    nav: NavHostController,
) {
    var sessionId by remember { mutableStateOf<String?>(null) }
    var sessions by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var refresh by remember { mutableStateOf(0) }
    var showPayment by remember { mutableStateOf(false) }
    var collecting by remember { mutableStateOf(false) }
    var paymentError by remember { mutableStateOf<String?>(null) }
    var paymentAmount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var reference by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val options = runCatching { container.repo.feeOptions() }.getOrNull()
        sessions = options?.objects("sessions").orEmpty()
        sessionId = sessions.firstOrNull { it["is_current"]?.toString() == "true" }?.string("id")
            ?: sessions.firstOrNull()?.string("id")
    }

    LaunchedEffect(sessionId, refresh) {
        val id = sessionId ?: return@LaunchedEffect
        state = LoadState.Loading
        try {
            state = LoadState.Ready(container.repo.feeStudent(studentId, id))
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("Fee statement", "Assessments, payments and transport", onBack = { nav.popBackStack() })
        if (sessions.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).horizontalScrollCompat(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                sessions.forEach { session ->
                    FilterChip(
                        selected = session.string("id") == sessionId,
                        onClick = { sessionId = session.string("id") },
                        label = { Text(session.nonBlank("name") ?: "Session") },
                    )
                }
            }
        }
        when (val current = state) {
            LoadState.Loading -> InlineLoading()
            is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
            is LoadState.Ready -> {
                val value = current.value
                val student = value.obj("student")
                val assessments = value.objects("assessments")
                val payments = value.objects("payments")
                val summary = value.objects("summary")
                val transport = value.objects("transport")
                Column(Modifier.padding(horizontal = 20.dp)) {
                    SurfaceCard {
                        Text(student?.nonBlank("name") ?: "Student", style = MaterialTheme.typography.titleLarge)
                        Text(
                            student?.nonBlank("student_code").orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        summary.groupBy { it.nonBlank("currency") ?: "INR" }.forEach { (currency, rows) ->
                            val billed = rows.sumOf { it.double("billed") ?: it.double("amount_due") ?: 0.0 }
                            val paid = rows.sumOf { it.double("paid") ?: it.double("amount_paid") ?: 0.0 }
                            val balance = rows.sumOf { it.double("balance") ?: 0.0 }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatTile("Billed", formatMoney(billed, currency), modifier = Modifier.weight(1f))
                                StatTile("Paid", formatMoney(paid, currency), modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Balance " + formatMoney(balance, currency),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (balance > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (me.allows("fees.write")) {
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    paymentError = null
                                    paymentAmount = ""
                                    showPayment = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Collect payment") }
                        }
                    }
                    SectionTitle("Assessments")
                    if (assessments.isEmpty()) EmptyState("No assessments in this session")
                    assessments.forEach { fee ->
                        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
                            Row {
                                Column(Modifier.weight(1f)) {
                                    Text(fee.nonBlank("fee_type") ?: "Fee", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        listOfNotNull(
                                            fee.nonBlank("installment_label"),
                                            fee.nonBlank("due_on")?.let { "Due " + formatDate(it) },
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        "Paid ${formatMoney(fee.double("amount_paid") ?: 0.0, fee.nonBlank("currency"))} of ${formatMoney(fee.double("amount_due") ?: 0.0, fee.nonBlank("currency"))}",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                StatusBadge(fee.nonBlank("status") ?: "—", fee.nonBlank("status") == "PAID")
                            }
                        }
                    }
                    SectionTitle("Payments")
                    if (payments.isEmpty()) EmptyState("No payments recorded")
                    payments.forEach { payment ->
                        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
                            Row {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        payment.nonBlank("receipt_no") ?: "Payment",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        formatMoney(payment.double("amount") ?: 0.0, payment.nonBlank("currency")) +
                                            " · " + formatDate(payment.nonBlank("payment_date")),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        (payment.nonBlank("payment_method") ?: "").pretty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusBadge(payment.nonBlank("status") ?: "PAID", payment.nonBlank("status") != "REVERSED")
                            }
                        }
                    }
                    if (transport.isNotEmpty()) {
                        SectionTitle("Transport")
                        SurfaceCard {
                            transport.forEach { row ->
                                InfoRow(row.nonBlank("route_name") ?: "Route", formatDate(row.nonBlank("starts_on")))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPayment) {
        AlertDialog(
            onDismissRequest = { if (!collecting) showPayment = false },
            title = { Text("Collect fee payment") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    LabeledField(
                        "Amount",
                        paymentAmount,
                        { paymentAmount = it },
                        keyboardType = KeyboardType.Decimal,
                    )
                    Spacer(Modifier.height(8.dp))
                    SelectField(
                        label = "Payment method",
                        value = method,
                        options = listOf("CASH", "UPI", "BANK_TRANSFER", "CARD", "CHEQUE", "OTHER"),
                        onChange = { method = it },
                    )
                    Spacer(Modifier.height(8.dp))
                    LabeledField("Reference (optional)", reference, { reference = it })
                    Spacer(Modifier.height(8.dp))
                    LabeledField("Note", note, { note = it }, singleLine = false)
                    paymentError?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !collecting,
                    onClick = {
                        val amount = paymentAmount.toDoubleOrNull()
                        if (amount == null || amount <= 0) {
                            paymentError = "Enter a valid amount."
                            return@TextButton
                        }
                        val session = sessionId
                        if (session == null) {
                            paymentError = "Choose an academic session."
                            return@TextButton
                        }
                        collecting = true
                        paymentError = null
                        val total = amount ?: 0.0
                        scope.launch {
                            try {
                                val open = (state as? LoadState.Ready)?.value?.objects("assessments").orEmpty()
                                    .filter { it.nonBlank("status") != "WAIVED" }
                                    .map { it to ((it.double("amount_due") ?: 0.0) - (it.double("amount_paid") ?: 0.0)) }
                                    .filter { it.second > 0 }
                                var remaining = total
                                val allocations = buildJsonArray {
                                    open.forEach { (fee, balanceDue) ->
                                        if (remaining <= 0) return@forEach
                                        val allocation = minOf(remaining, balanceDue)
                                        add(buildJsonObject {
                                            put("fee_id", fee.string("id").orEmpty())
                                            put("amount", allocation)
                                        })
                                        remaining -= allocation
                                    }
                                }
                                if (allocations.isEmpty()) {
                                    paymentError = "There is no outstanding balance to allocate."
                                    collecting = false
                                    return@launch
                                }
                                container.api.post(
                                    "/fees/payments",
                                    buildJsonObject {
                                        put("student_id", studentId)
                                        put("academic_session_id", session)
                                        put("payment_date", todayIso())
                                        put("payment_method", method)
                                        put("reference", reference.trim())
                                        put("note", note.trim())
                                        put("allocations", allocations)
                                    },
                                    idempotencyKey = UUID.randomUUID().toString(),
                                )
                                showPayment = false
                                refresh++
                            } catch (e: Throwable) {
                                paymentError = e.friendlyMessage()
                            } finally {
                                collecting = false
                            }
                        }
                    },
                ) {
                    if (collecting) CircularProgressIndicator(Modifier.height(16.dp), strokeWidth = 2.dp)
                    else Text("Record payment")
                }
            },
            dismissButton = { TextButton(onClick = { showPayment = false }) { Text("Cancel") } },
        )
    }
}
