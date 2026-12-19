package com.example.ui.screens.tools.online

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.network.FoodProductInfo
import com.example.network.OnlinePhase2Repository
import com.example.network.OnlineToolkitRepository
import com.example.ui.components.CameraBarcodeScannerDialog
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrange
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineFoodBarcodeScreen(
    baseRepo: OnlineToolkitRepository,
    phase2Repo: OnlinePhase2Repository,
    isOnline: Boolean,
    onRefreshConnectivity: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var inputQuery by rememberSaveable { mutableStateOf("3017620422003") }
    var products by remember { mutableStateOf<List<FoodProductInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showCameraScanner by remember { mutableStateOf(false) }

    fun queryFood(q: String = inputQuery) {
        val clean = q.trim()
        if (clean.isBlank()) return
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            val digits = clean.filter { it.isDigit() }
            if (digits.length >= 6 && digits.length == clean.length) {
                phase2Repo.lookupFoodByBarcode(digits).fold(
                    onSuccess = { products = listOf(it) },
                    onFailure = { errorMsg = it.message ?: "条形码查验失败" }
                )
            } else {
                phase2Repo.searchFoodByKeyword(clean).fold(
                    onSuccess = {
                        products = it
                        if (it.isEmpty()) errorMsg = "未找到相关食品成分信息，可尝试英文名称或条码数字"
                    },
                    onFailure = { errorMsg = it.message ?: "食品检索失败" }
                )
            }
            isLoading = false
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isLoading = true
                errorMsg = null
                baseRepo.decodeBarcodeFromUri(context, uri).fold(
                    onSuccess = { decoded ->
                        inputQuery = decoded
                        if (isOnline) queryFood(decoded)
                    },
                    onFailure = {
                        isLoading = false
                        errorMsg = it.message ?: "未能识别图片中的商品条形码"
                    }
                )
            }
        }
    }

    if (showCameraScanner) {
        CameraBarcodeScannerDialog(
            title = "扫描食品条形码",
            hintText = "将食品包装条形码放入框内（支持 EAN-13 / EAN-8 / UPC）",
            barcodeOnly = true,
            onDismiss = { showCameraScanner = false },
            onCodeDetected = { code ->
                showCameraScanner = false
                inputQuery = code
                if (isOnline) queryFood(code)
            }
        )
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "食品条码营养查验",
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                hapticEnabled = hapticEnabled
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OnlineStatusStrip(
                        isOnline = isOnline,
                        statusSubtitle = "接入 Open Food Facts 开源食品数据库，支持条码相册识别、Nutri-Score 与配料分析",
                        onRefresh = { onRefreshConnectivity() }
                    )
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = inputQuery,
                                onValueChange = { inputQuery = it },
                                label = { Text("输入商品条形码（如 EAN-13）或英文食品名称") },
                                leadingIcon = { Icon(Icons.Rounded.QrCodeScanner, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("food_query_input")
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "Nutella 条码" to "3017620422003",
                                    "可口可乐" to "5449000000996",
                                    "燕麦奶 Oatly" to "oatly",
                                    "黑巧克力" to "dark chocolate"
                                ).forEach { (label, value) ->
                                    AssistChip(
                                        onClick = {
                                            inputQuery = value
                                            if (isOnline) queryFood(value)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { showCameraScanner = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("food_camera_scan_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("相机扫码")
                                }
                                FilledTonalButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("food_album_scan_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("相册扫码")
                                }
                            }
                            Button(
                                onClick = { queryFood() },
                                enabled = isOnline && !isLoading && inputQuery.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("food_search_button")
                            ) {
                                Text(if (isLoading) "查验中…" else "查询营养配料")
                            }
                        }
                    }
                }

                if (isLoading) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在检索 Open Food Facts…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                items(products) { item ->
                    val scoreTint = when (item.nutriScore) {
                        "A", "B" -> AccentEmerald
                        "C" -> AccentAmber
                        "D" -> AccentOrange
                        "E" -> AccentCoral
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "${item.brands}" + (if (item.barcode.isNotBlank()) " · 条码 ${item.barcode}" else ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                item.nutriScore?.let { grade ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = scoreTint.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "Nutri $grade",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = scoreTint,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            val macros = listOfNotNull(
                                item.caloriesKcal?.let { "热量 ${it.toInt()} kcal" },
                                item.proteinG?.let { "蛋白 ${it}g" },
                                item.fatG?.let { "脂肪 ${it}g" },
                                item.sugarsG?.let { "糖 ${it}g" },
                                item.saltG?.let { "盐 ${it}g" }
                            ).joinToString(" · ")
                            if (macros.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        text = "每 100g 含量：$macros",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (!item.allergens.isNullOrBlank()) {
                                Text(
                                    text = "潜在过敏原：${item.allergens}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AccentCoral
                                )
                            }
                            if (!item.ingredients.isNullOrBlank()) {
                                Text(
                                    text = "配料表：${item.ingredients}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
