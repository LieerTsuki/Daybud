package com.example.lifemanager.ui.subscription

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.lifemanager.domain.model.BillingCycle
import com.example.lifemanager.domain.usecase.SubscriptionRules
import java.time.LocalDate
import com.example.lifemanager.ui.settings.displayDate

@Composable
internal fun SubscriptionEditor(editor: SubscriptionEditorState, model: SubscriptionViewModel, pendingNotificationLabel: String? = null, canMutate: Boolean = true) {
    val editorGeneration = editor.generation
    val editable = !editor.isSaving && canMutate
    var showOptions by remember(editor.sessionId) { mutableStateOf(false) }
    AlertDialog(onDismissRequest = { model.closeEditor(editorGeneration) }, title = {
        EditorDialogTitle(if (editor.original == null) "新建订阅" else "编辑订阅", pendingNotificationLabel)
    },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { SubscriptionFormSection("订阅信息") {
                    EditField("订阅名称", editor.name, editable) { value -> model.updateEditor(editorGeneration) { it.copy(name = value) } }
                    OutlinedTextField(editor.amount, { value -> model.updateEditor(editorGeneration) { it.copy(amount = value) } },
                        Modifier.fillMaxWidth(), label = { Text("金额") }, singleLine = true, enabled = editable,
                        prefix = { Text(if (editor.currency == "CNY") "¥" else editor.currency) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = MaterialTheme.shapes.medium)
                } }
                item { SubscriptionFormSection("计费周期") {
                    BillingCycle.entries.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { cycle -> FilterChip(editor.billingCycle == cycle,
                                onClick = { model.updateEditor(editorGeneration) { it.copy(billingCycle = cycle) } },
                                modifier = Modifier.weight(1f), label = { Text(cycleLabel(cycle)) }, enabled = editable) }
                        }
                    }
                } }
                item { SubscriptionFormSection("扣费安排") {
                    SubscriptionDateInput("下次扣费日期", editor.nextBillingDate, editable) { value -> model.updateEditor(editorGeneration) { it.copy(nextBillingDate = value) } }
                    SubscriptionDateInput("开始日期", editor.startDate, editable) { value -> model.updateEditor(editorGeneration) { it.copy(startDate = value) } }
                } }
                if (editor.billingCycle == BillingCycle.MONTHLY) item {
                    AnnualQuoteCalculator(editor.amount, editor.currency)
                }
                if (editor.original == null) item {
                    TextButton({ showOptions = !showOptions }) {
                        Text("币种与分类 · ${editor.currency}  ${if (showOptions) "⌃" else "⌄"}")
                    }
                }
                if (editor.original == null && showOptions) item {
                    SubscriptionFormSection("保存后币种与分类固定") {
                        EditField("币种代码（如 CNY、USD）", editor.currency, editable) { value ->
                            model.updateEditor(editorGeneration) { it.copy(currency = value.trim().uppercase().take(3)) }
                        }
                        EditField("分类（可选）", editor.category, editable) { value ->
                            model.updateEditor(editorGeneration) { it.copy(category = value) }
                        }
                    }
                }
                item { Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("扣费当天 09:00 提醒", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("提前提醒也在当地 09:00 发送。旧版已选的提前提醒会恢复，取消勾选后保存即可关闭。所有提醒受设置中的订阅提醒开关控制。", style = MaterialTheme.typography.bodySmall)
                    }
                } }
                listOf(1, 3, 7).forEach { day -> item {
                    FilterChip(selected = day in editor.reminderDays, modifier = Modifier.fillMaxWidth(),
                        onClick = { model.updateEditor(editorGeneration) {
                            it.copy(reminderDays = if (day in it.reminderDays) it.reminderDays - day else it.reminderDays + day)
                        } }, label = { Text("提前 $day 天") },
                        enabled = editable && !editor.isLoadingReminders && editor.preferencesError == null)
                } }
                if (editor.isLoadingReminders) item { Text(if (editor.original == null) "正在读取新建订阅偏好…" else "正在读取提醒配置…") }
                editor.preferencesError?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
                if (editor.original?.isActive == false) item { Text("此订阅已取消；保存编辑后仍保持取消状态。") }
                editor.validationMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = { TextButton(onClick = { model.saveSubscription(editorGeneration) }, enabled = editable && !editor.isLoadingReminders && editor.preferencesError == null) { Text("保存订阅") } },
        dismissButton = { TextButton(onClick = { model.closeEditor(editorGeneration) }, enabled = !editor.isSaving) { Text("取消") } },
    )
}

@Composable
internal fun PaymentEditor(editor: PaymentEditorState, model: SubscriptionViewModel, pendingNotificationLabel: String? = null, canMutate: Boolean = true) {
    val editorGeneration = editor.generation
    val editable = !editor.isSaving && canMutate
    AlertDialog(onDismissRequest = { model.closePaymentEditor(editorGeneration) }, title = {
        EditorDialogTitle(if (editor.editingId == 0L) "记录实际扣费" else "编辑实际扣费", pendingNotificationLabel)
    },
        text = { LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { OutlinedTextField(editor.amount, { value -> model.updatePaymentEditor(editorGeneration) { it.copy(amount = value) } },
                Modifier.fillMaxWidth(), label = { Text("实际金额") }, singleLine = true, enabled = editable,
                prefix = { Text(if (editor.currency == "CNY") "¥" else editor.currency) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = MaterialTheme.shapes.medium) }
            item { SubscriptionDateInput("扣费日期", editor.paidAt, editable) { value -> model.updatePaymentEditor(editorGeneration) { it.copy(paidAt = value) } } }
            item { EditField("扣费备注", editor.note, editable) { value -> model.updatePaymentEditor(editorGeneration) { it.copy(note = value) } } }
            item { Text("该记录只更新实际支出，不改变订阅计费日期。") }
            editor.validationMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        } },
        confirmButton = { TextButton(onClick = { model.savePayment(editorGeneration) }, enabled = editable) { Text("保存扣费") } },
        dismissButton = { TextButton(onClick = { model.closePaymentEditor(editorGeneration) }, enabled = !editor.isSaving) { Text("取消") } },
    )
}

@Composable
private fun EditorDialogTitle(title: String, pendingNotificationLabel: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title)
        pendingNotificationLabel?.let { label ->
            Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("通知请求：$label", style = MaterialTheme.typography.titleSmall)
                    Text("保存或关闭当前编辑后查看", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
internal fun SubscriptionDetail(state: SubscriptionUiState, model: SubscriptionViewModel) {
    val renderedGeneration = state.generation
    val canMutate = state.isAvailable && !state.isMaintaining && !state.isBusy
    val subscription = state.subscriptions.firstOrNull { it.id == state.detailId }
    var confirm by remember(renderedGeneration, state.detailId) { mutableStateOf<String?>(null) }
    var deletingPayment by remember(renderedGeneration, state.detailId) { mutableStateOf<Long?>(null) }
    if (subscription == null) {
        AlertDialog(onDismissRequest = { model.closeDetail(renderedGeneration) }, title = { Text("订阅详情") }, text = { Text(if (state.isLoading) "正在读取…" else "订阅不存在或已删除") }, confirmButton = { TextButton(onClick = { model.closeDetail(renderedGeneration) }) { Text("关闭") } })
        return
    }
    AlertDialog(onDismissRequest = { model.closeDetail(renderedGeneration) }, title = { Text(subscription.appName) }, text = {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.errorMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            item { Text("${moneyText(subscription.amountMinor, subscription.currency)} / ${cycleLabel(subscription.billingCycle)}") }
            subscription.category?.takeIf { it.isNotBlank() }?.let { category -> item { Text("分类：$category") } }
            item { Text("开始：${displayDate(subscription.startDate)}") }
            item { Text("下次扣费：${SubscriptionRules.effectiveNextBillingDate(subscription, LocalDate.now())?.let { displayDate(it) } ?: "已停止"}") }
            item { Text(if (subscription.isActive) {
                val advance = state.detailReminderDays.sorted().joinToString("、")
                "提醒：当天 09:00" + advance.takeIf { it.isNotEmpty() }?.let { "，提前 $it 天" }.orEmpty()
            } else "已停止提醒") }
            subscription.cancelDate?.let { day -> item { Text("取消日期：${displayDate(day)}") } }
            item { Row(Modifier.horizontalScroll(rememberScrollState())) {
                TextButton(onClick = { model.openEditor(subscription, renderedGeneration) }, enabled = canMutate) { Text("编辑") }
                TextButton(onClick = { confirm = if (subscription.isActive) "cancel" else "restore" }, enabled = canMutate) { Text(if (subscription.isActive) "取消订阅" else "恢复订阅") }
                TextButton(onClick = { confirm = "delete" }, enabled = canMutate) { Text("删除订阅") }
            } }
            if (subscription.billingCycle == BillingCycle.MONTHLY) item {
                AnnualQuoteCalculator(amountText(subscription.amountMinor, subscription.currency), subscription.currency)
            }
            item { Text("实际扣费历史", style = MaterialTheme.typography.titleMedium) }
            item { TextButton(onClick = { model.openPaymentEditor(subscription.id, generation = renderedGeneration) }, enabled = canMutate) { Text("记录实际扣费") } }
            val payments = state.payments.filter { it.subscriptionId == subscription.id }.sortedWith(compareByDescending<com.example.lifemanager.domain.model.SubscriptionPayment> { it.paidAt }.thenByDescending { it.id })
            if (payments.isEmpty()) item { Text("还没有手工扣费记录") }
            payments.forEach { payment -> item {
                Text("${displayDate(payment.paidAt)}　${moneyText(payment.amountMinor, payment.currency)}")
                payment.note?.let { Text(it) }
                Row {
                    TextButton(onClick = { model.openPaymentEditor(subscription.id, payment, renderedGeneration) }, enabled = canMutate) { Text("编辑扣费") }
                    TextButton(onClick = { deletingPayment = payment.id }, enabled = canMutate) { Text("删除扣费") }
                }
            } }
        }
    }, confirmButton = { TextButton(onClick = { model.closeDetail(renderedGeneration) }) { Text("关闭") } })
    confirm?.let { action -> ConfirmAction(
        title = when (action) { "delete" -> "删除订阅？"; "cancel" -> "取消订阅？"; else -> "恢复订阅？" },
        message = when (action) { "delete" -> "订阅、全部实际扣费历史和提醒配置将被删除，无法撤销。"; "cancel" -> "停止未来提醒与预测，保留订阅和全部扣费历史。"; else -> "恢复费用预测，并按原配置重新安排未来提醒。" },
        onDismiss = { confirm = null }, onConfirm = {
            when (action) { "delete" -> model.deleteSubscription(subscription.id, renderedGeneration); "cancel" -> model.cancelSubscription(subscription.id, renderedGeneration); else -> model.restoreSubscription(subscription.id, renderedGeneration) }
            confirm = null
        },
    ) }
    deletingPayment?.let { id -> ConfirmAction("删除扣费记录？", "只删除这条实际扣费记录，预计费用不会改变。", { deletingPayment = null }, { model.deletePayment(id, renderedGeneration); deletingPayment = null }) }
}

@Composable
private fun AnnualQuoteCalculator(monthly: String, currency: String) {
    var expanded by remember(currency) { mutableStateOf(false) }
    var annual by remember(currency) { mutableStateOf("") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton({ expanded = !expanded }) { Text(if (expanded) "收起测算" else "月付与年付对比") }
        if (expanded) {
            OutlinedTextField(annual, { annual = it }, Modifier.fillMaxWidth(),
                label = { Text("年付报价（$currency）") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            val result = compareAnnualQuote(monthly, annual, currency)
            if (result != null) {
                Text("月付 12 次合计 ${moneyText(result.twelveMonthsMinor, currency)}")
                Text(when {
                    result.savingsMinor > 0 -> "年付可省 ${moneyText(result.savingsMinor, currency)}"
                    result.savingsMinor < 0 -> "月付可省 ${moneyText(-result.savingsMinor, currency)}"
                    else -> "两种付费方式费用相同"
                }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
            } else if (annual.isNotBlank()) Text("请检查月费、年费及币种精度，金额需为有效正数。", color = MaterialTheme.colorScheme.error)
            Text("按当前月费连续支付 12 次估算。报价仅供比较，不会记入账单。", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EditField(label: String, value: String, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, modifier = Modifier.fillMaxWidth(), label = { Text(label) }, enabled = enabled,
        shape = MaterialTheme.shapes.medium)
}

@Composable
private fun SubscriptionFormSection(title: String, content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun ConfirmAction(title: String, message: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("确认") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } })
}
