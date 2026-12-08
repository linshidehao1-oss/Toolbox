package com.example.ui.screens.tools.efficiency

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

data class UnitItem(
    val id: String,
    val label: String,
    val toBase: (Double) -> Double,
    val fromBase: (Double) -> Double
) {
    companion object {
        fun linear(id: String, label: String, factorToBase: Double) = UnitItem(
            id = id,
            label = label,
            toBase = { it * factorToBase },
            fromBase = { it / factorToBase }
        )
    }
}

data class UnitCategory(val name: String, val units: List<UnitItem>)

object UnitCatalog {
    val categories = listOf(
        UnitCategory(
            name = "长度",
            units = listOf(
                UnitItem.linear("mm", "毫米 (mm)", 0.001),
                UnitItem.linear("cm", "厘米 (cm)", 0.01),
                UnitItem.linear("m", "米 (m)", 1.0),
                UnitItem.linear("km", "千米 (km)", 1000.0),
                UnitItem.linear("inch", "英寸 (in)", 0.0254),
                UnitItem.linear("ft", "英尺 (ft)", 0.3048),
                UnitItem.linear("mile", "英里 (mi)", 1609.344)
            )
        ),
        UnitCategory(
            name = "重量",
            units = listOf(
                UnitItem.linear("mg", "毫克 (mg)", 0.001),
                UnitItem.linear("g", "克 (g)", 1.0),
                UnitItem.linear("kg", "千克 (kg)", 1000.0),
                UnitItem.linear("jin", "市斤 (斤)", 500.0),
                UnitItem.linear("lb", "磅 (lb)", 453.59237),
                UnitItem.linear("oz", "盎司 (oz)", 28.3495231),
                UnitItem.linear("ton", "公吨 (t)", 1_000_000.0)
            )
        ),
        UnitCategory(
            name = "面积",
            units = listOf(
                UnitItem.linear("cm2", "平方厘米", 0.0001),
                UnitItem.linear("m2", "平方米 (㎡)", 1.0),
                UnitItem.linear("mu", "亩", 666.6666667),
                UnitItem.linear("ha", "公顷 (ha)", 10_000.0),
                UnitItem.linear("km2", "平方千米", 1_000_000.0),
                UnitItem.linear("sqft", "平方英尺", 0.092903)
            )
        ),
        UnitCategory(
            name = "体积",
            units = listOf(
                UnitItem.linear("ml", "毫升 (mL)", 1.0),
                UnitItem.linear("l", "升 (L)", 1000.0),
                UnitItem.linear("m3", "立方米 (m³)", 1_000_000.0),
                UnitItem.linear("floz", "美制液盎司", 29.57353),
                UnitItem.linear("gal", "美制加仑", 3785.41178)
            )
        ),
        UnitCategory(
            name = "温度",
            units = listOf(
                UnitItem("c", "摄氏度 (°C)", { it }, { it }),
                UnitItem("f", "华氏度 (°F)", { (it - 32.0) * 5.0 / 9.0 }, { it * 9.0 / 5.0 + 32.0 }),
                UnitItem("k", "开尔文 (K)", { it - 273.15 }, { it + 273.15 })
            )
        ),
        UnitCategory(
            name = "速度",
            units = listOf(
                UnitItem.linear("ms", "米/秒 (m/s)", 1.0),
                UnitItem.linear("kmh", "千米/时 (km/h)", 1.0 / 3.6),
                UnitItem.linear("mph", "英里/时 (mph)", 0.44704),
                UnitItem.linear("knot", "节 (kn)", 0.514444)
            )
        ),
        UnitCategory(
            name = "存储",
            units = listOf(
                UnitItem.linear("b", "字节 (B)", 1.0),
                UnitItem.linear("kb", "KB", 1024.0),
                UnitItem.linear("mb", "MB", 1024.0 * 1024.0),
                UnitItem.linear("gb", "GB", 1024.0 * 1024.0 * 1024.0),
                UnitItem.linear("tb", "TB", 1024.0 * 1024.0 * 1024.0 * 1024.0)
            )
        )
    )
}

@Composable
fun UnitConverterScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var categoryIdx by rememberSaveable { mutableIntStateOf(0) }
    val category = UnitCatalog.categories[categoryIdx.coerceIn(0, UnitCatalog.categories.lastIndex)]
    var fromIdx by rememberSaveable { mutableIntStateOf(2.coerceAtMost(category.units.lastIndex)) }
    var toIdx by rememberSaveable { mutableIntStateOf(3.coerceAtMost(category.units.lastIndex)) }
    var inputText by rememberSaveable { mutableStateOf("1") }

    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val inputNum = inputText.toDoubleOrNull()
    val fromUnit = category.units[fromIdx.coerceIn(0, category.units.lastIndex)]
    val toUnit = category.units[toIdx.coerceIn(0, category.units.lastIndex)]
    val baseVal = inputNum?.let { fromUnit.toBase(it) }
    val convertedVal = baseVal?.let { formatConvertedNumber(toUnit.fromBase(it)) } ?: "—"

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "单位换算",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UnitCatalog.categories.forEachIndexed { index, cat ->
                        FilterChip(
                            selected = categoryIdx == index,
                            onClick = {
                                if (categoryIdx != index) {
                                    categoryIdx = index
                                    val nextCat = UnitCatalog.categories[index]
                                    fromIdx = 1.coerceAtMost(nextCat.units.lastIndex)
                                    toIdx = 2.coerceAtMost(nextCat.units.lastIndex)
                                }
                            },
                            label = { Text(cat.name) },
                            modifier = Modifier.testTag("unit_cat_${cat.name}")
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UnitSelectorRow(
                            label = "从",
                            selectedUnit = fromUnit,
                            units = category.units,
                            onSelect = { fromIdx = it },
                            tagPrefix = "unit_from"
                        )
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { raw ->
                                inputText = sanitizeSignedDecimal(raw)
                            },
                            label = { Text("输入数值") },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = {
                                            inputText = if (inputText.startsWith("-")) {
                                                inputText.removePrefix("-")
                                            } else {
                                                "-$inputText"
                                            }
                                        }
                                    ) {
                                        Text("±", fontWeight = FontWeight.Bold)
                                    }
                                    if (inputText.isNotEmpty()) {
                                        IconButton(onClick = { inputText = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "清空")
                                        }
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unit_input_field")
                        )

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    val tmp = fromIdx
                                    fromIdx = toIdx
                                    toIdx = tmp
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("unit_swap_button")
                            ) {
                                Icon(Icons.Rounded.SwapVert, contentDescription = "交换单位")
                            }
                        }

                        UnitSelectorRow(
                            label = "到",
                            selectedUnit = toUnit,
                            units = category.units,
                            onSelect = { toIdx = it },
                            tagPrefix = "unit_to"
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "换算结果 (${toUnit.label})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = convertedVal,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("unit_result_text")
                                    )
                                }
                                if (convertedVal != "—") {
                                    FilledTonalIconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(convertedVal))
                                            scope.launch { snackbarHostState.showSnackbar("已复制结果：$convertedVal") }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "复制换算结果")
                                    }
                                }
                            }
                        }
                    }
                }

                if (baseVal != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "同类别全部换算对照",
                                style = MaterialTheme.typography.titleMedium
                            )
                            category.units.forEach { unit ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = unit.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatConvertedNumber(unit.fromBase(baseVal)),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun UnitSelectorRow(
    label: String,
    selectedUnit: UnitItem,
    units: List<UnitItem>,
    onSelect: (Int) -> Unit,
    tagPrefix: String
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.titleMedium)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("${tagPrefix}_dropdown")
            ) {
                Text(selectedUnit.label)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                units.forEachIndexed { idx, unit ->
                    DropdownMenuItem(
                        text = { Text(unit.label) },
                        onClick = {
                            onSelect(idx)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

fun formatConvertedNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "—"
    return runCatching {
        BigDecimal.valueOf(value)
            .setScale(6, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }.getOrDefault(value.toString())
}

private fun sanitizeSignedDecimal(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    raw.forEachIndexed { idx, c ->
        when {
            c == '-' && idx == 0 -> sb.append(c)
            c.isDigit() -> sb.append(c)
            c == '.' && !hasDot -> {
                hasDot = true
                sb.append(c)
            }
        }
    }
    return sb.toString().take(18)
}
