package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.data.HistoryItem
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorApp(
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val historyList by viewModel.calculationHistory.collectAsStateWithLifecycle()
    var showHistoryDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            CalculatorBottomBar(
                currentMode = viewModel.currentMode,
                onModeSelected = { mode ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.currentMode = mode
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnimatedContent(
                targetState = viewModel.currentMode,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                },
                label = "ModeTransition"
            ) { mode ->
                when (mode) {
                    CalculatorMode.SCIENTIFIC -> {
                        ScientificCalculatorScreen(
                            viewModel = viewModel,
                            onShowHistory = { showHistoryDialog = true }
                        )
                    }
                    CalculatorMode.PROGRAMMER -> {
                        ProgrammerCalculatorScreen(viewModel = viewModel)
                    }
                    CalculatorMode.CONVERTER -> {
                        UnitConverterScreen(viewModel = viewModel)
                    }
                    CalculatorMode.FORMULA -> {
                        FormulaSolverScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }

    if (showHistoryDialog) {
        HistoryBottomSheet(
            historyList = historyList,
            onDismiss = { showHistoryDialog = false },
            onItemClicked = { item ->
                viewModel.appendToExpression(item.expression)
                showHistoryDialog = false
            },
            onClearHistory = { viewModel.clearHistory() },
            onDeleteHistoryItem = { id -> viewModel.deleteHistoryItem(id) }
        )
    }
}

@Composable
fun CalculatorBottomBar(
    currentMode: CalculatorMode,
    onModeSelected: (CalculatorMode) -> Unit
) {
    NavigationBar(
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
        tonalElevation = 8.dp
    ) {
        val items = listOf(
            NavigationItem(CalculatorMode.SCIENTIFIC, "Scientific", Icons.Default.Science, Icons.Outlined.Science),
            NavigationItem(CalculatorMode.PROGRAMMER, "Programmer", Icons.Default.Terminal, Icons.Outlined.Terminal),
            NavigationItem(CalculatorMode.CONVERTER, "Converter", Icons.Default.SwapHoriz, Icons.Outlined.SwapHoriz),
            NavigationItem(CalculatorMode.FORMULA, "Formulas", Icons.Default.Functions, Icons.Outlined.Functions)
        )

        items.forEach { item ->
            val isSelected = currentMode == item.mode
            NavigationBarItem(
                selected = isSelected,
                onClick = { onModeSelected(item.mode) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = { Text(item.label, fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                modifier = Modifier.testTag("nav_btn_${item.mode.name.lowercase()}")
            )
        }
    }
}

data class NavigationItem(
    val mode: CalculatorMode,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

// --- Mode 1: Scientific & Standard Calculator ---
@Composable
fun ScientificCalculatorScreen(
    viewModel: CalculatorViewModel,
    onShowHistory: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Radians / Degrees Toggle Button
            TextButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.toggleRadians()
                },
                modifier = Modifier.testTag("rad_deg_toggle")
            ) {
                Text(
                    text = if (viewModel.isRadians) "RAD" else "DEG",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // History Button
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onShowHistory()
                },
                modifier = Modifier.testTag("history_button")
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "Show history",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Display area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Horizontal scrolling mathematical expression
            Text(
                text = viewModel.expression.ifEmpty { "0" },
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Light,
                    textAlign = TextAlign.End
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState(), reverseScrolling = true)
                    .testTag("expression_display")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Dynamic Live Preview / Final Evaluation
            Text(
                text = viewModel.resultText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.End
                ),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("result_display")
            )
        }

        Divider(
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // Scientific Scrollable Panel
        val scientificButtons = listOf(
            "sin", "cos", "tan", "asin", "acos", "atan",
            "log", "ln", "√", "^", "π", "e", "(", ")"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            scientificButtons.forEach { label ->
                ScientificChipButton(
                    label = label,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.appendToExpression(label)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Keypad Grid
        val keypadButtons = listOf(
            listOf("C", "%", "⌫", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "=", "")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            keypadButtons.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { char ->
                        if (char.isNotEmpty()) {
                            val weight = if (char == "=") 2f else 1f
                            Box(modifier = Modifier.weight(weight)) {
                                CalculatorKey(
                                    char = char,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        when (char) {
                                            "C" -> viewModel.clearAll()
                                            "⌫" -> viewModel.deleteLast()
                                            "=" -> viewModel.finalizeEvaluation()
                                            else -> viewModel.appendToExpression(char)
                                        }
                                    }
                                )
                            }
                        } else {
                            // Blank space offset
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScientificChipButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(40.dp)
            .clickable(onClick = onClick)
            .testTag("btn_sci_$label"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun CalculatorKey(
    char: String,
    onClick: () -> Unit
) {
    val isOperator = char in listOf("÷", "×", "-", "+", "=", "C", "⌫", "%")
    val bgColor = if (char == "=") {
        EqualsButtonColor
    } else if (isOperator) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        if (isSystemInDarkTheme()) NumberButtonColorDark else NumberButtonColorLight
    }

    val textColor = if (char == "=") {
        Color.White
    } else if (isOperator) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onBackground
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable(onClick = onClick)
            .testTag("key_$char"),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        tonalElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = char,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

// --- Mode 2: Programmer / Binary Calculator ---
@Composable
fun ProgrammerCalculatorScreen(
    viewModel: CalculatorViewModel
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Programmer Calculator",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Bases View Panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BaseDisplayRow(
                    baseName = "HEX",
                    value = viewModel.hexValue,
                    isSelected = viewModel.programmerBase == Base.HEXADECIMAL,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.setProgrammerBaseType(Base.HEXADECIMAL)
                    }
                )
                BaseDisplayRow(
                    baseName = "DEC",
                    value = viewModel.decValue,
                    isSelected = viewModel.programmerBase == Base.DECIMAL,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.setProgrammerBaseType(Base.DECIMAL)
                    }
                )
                BaseDisplayRow(
                    baseName = "OCT",
                    value = viewModel.octValue,
                    isSelected = viewModel.programmerBase == Base.OCTAL,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.setProgrammerBaseType(Base.OCTAL)
                    }
                )
                BaseDisplayRow(
                    baseName = "BIN",
                    value = viewModel.binValue,
                    isSelected = viewModel.programmerBase == Base.BINARY,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.setProgrammerBaseType(Base.BINARY)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Keypad for Programmer Mode
        val currentBase = viewModel.programmerBase
        val keys = listOf(
            listOf("A", "B", "C", "D"),
            listOf("E", "F", "⌫", "C"),
            listOf("7", "8", "9", "4"),
            listOf("5", "6", "1", "2"),
            listOf("3", "0", "00", "01")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            keys.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { char ->
                        val isEnabled = isProgrammerKeyEnabled(char, currentBase)
                        val modifier = Modifier
                            .weight(1f)
                            .height(52.dp)

                        if (isEnabled) {
                            Surface(
                                modifier = modifier
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.handleProgrammerInput(char)
                                    }
                                    .testTag("prog_key_$char"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (char in listOf("⌫", "C")) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = char,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (char in listOf("⌫", "C")) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Surface(
                                modifier = modifier,
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = char,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun isProgrammerKeyEnabled(key: String, base: Base): Boolean {
    if (key in listOf("⌫", "C")) return true
    return when (base) {
        Base.BINARY -> key in listOf("0", "1", "00", "01")
        Base.OCTAL -> key in listOf("0", "1", "2", "3", "4", "5", "6", "7", "00")
        Base.DECIMAL -> key in listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "00")
        Base.HEXADECIMAL -> true
    }
}

@Composable
fun BaseDisplayRow(
    baseName: String,
    value: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = baseName,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// --- Mode 3: Unit Converter ---
@Composable
fun UnitConverterScreen(
    viewModel: CalculatorViewModel
) {
    var expandedFrom by remember { mutableStateOf(false) }
    var expandedTo by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Unit Converter",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Horizontal scrolling category chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConverterCategory.values().forEach { category ->
                val isSelected = viewModel.converterCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.onConverterCategoryChanged(category) },
                    label = { Text(category.name.lowercase().capitalize()) },
                    leadingIcon = {
                        val icon = when (category) {
                            ConverterCategory.LENGTH -> Icons.Default.Straighten
                            ConverterCategory.WEIGHT -> Icons.Default.Scale
                            ConverterCategory.TEMPERATURE -> Icons.Default.Thermostat
                            ConverterCategory.AREA -> Icons.Default.GridView
                        }
                        Icon(icon, contentDescription = category.name)
                    },
                    modifier = Modifier.testTag("chip_cat_${category.name.lowercase()}")
                )
            }
        }

        // Conversion fields
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Source section
                Column {
                    Text("From", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = viewModel.fromValue,
                            onValueChange = { viewModel.onConverterInputChanged(it) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("converter_from_input"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box {
                            Button(
                                onClick = { expandedFrom = true },
                                modifier = Modifier.testTag("from_unit_dropdown")
                            ) {
                                Text(viewModel.fromUnit)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "select unit")
                            }
                            DropdownMenu(
                                expanded = expandedFrom,
                                onDismissRequest = { expandedFrom = false }
                            ) {
                                viewModel.getUnitsForCategory(viewModel.converterCategory).forEach { unit ->
                                    DropdownMenuItem(
                                        text = { Text(unit) },
                                        onClick = {
                                            viewModel.onUnitChanged(isFrom = true, unit)
                                            expandedFrom = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Swap icon
                IconButton(
                    onClick = {
                        val temp = viewModel.fromUnit
                        viewModel.onUnitChanged(isFrom = true, viewModel.toUnit)
                        viewModel.onUnitChanged(isFrom = false, temp)
                    },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("unit_swap_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = "Swap units",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                // Destination section
                Column {
                    Text("To", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = viewModel.toValue,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("converter_to_output"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box {
                            Button(
                                onClick = { expandedTo = true },
                                modifier = Modifier.testTag("to_unit_dropdown")
                            ) {
                                Text(viewModel.toUnit)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "select unit")
                            }
                            DropdownMenu(
                                expanded = expandedTo,
                                onDismissRequest = { expandedTo = false }
                            ) {
                                viewModel.getUnitsForCategory(viewModel.converterCategory).forEach { unit ->
                                    DropdownMenuItem(
                                        text = { Text(unit) },
                                        onClick = {
                                            viewModel.onUnitChanged(isFrom = false, unit)
                                            expandedTo = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Mode 4: Formulas Solver ---
@Composable
fun FormulaSolverScreen(
    viewModel: CalculatorViewModel
) {
    var dropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Advanced Formulas Solver",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Dropdown Selector for Formulas
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { dropdownExpanded = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("formula_dropdown_trigger")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${viewModel.selectedFormula.title} (${viewModel.selectedFormula.formulaStr})",
                        fontWeight = FontWeight.Bold
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "select formula")
                }
            }
            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
                modifier = Modifier.fillMaxWidth(0.9f)
            ) {
                Formula.values().forEach { formula ->
                    DropdownMenuItem(
                        text = { Text("${formula.title} :  ${formula.formulaStr}") },
                        onClick = {
                            viewModel.onFormulaChanged(formula)
                            dropdownExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Display Inputs dynamically based on selected formula
        Text(
            text = "Solve parameters:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        viewModel.selectedFormula.inputs.forEach { key ->
            val cleanKey = key.split(" ")[0] // simple clean identifier
            val currentVal = viewModel.formulaInputs[cleanKey] ?: ""

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$key =",
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.width(110.dp)
                )
                OutlinedTextField(
                    value = currentVal,
                    onValueChange = { viewModel.onFormulaInputChanged(cleanKey, it) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = { Text("0.0") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("formula_input_$cleanKey")
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Outcome Card
        if (viewModel.formulaResult.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Success",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Result",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = viewModel.formulaResult,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        } else {
            // Visual feedback indicator for empty/unsolved form
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Enter inputs above to view solution automatically",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

// --- Mode 5: History Bottom Sheet ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryBottomSheet(
    historyList: List<HistoryItem>,
    onDismiss: () -> Unit,
    onItemClicked: (HistoryItem) -> Unit,
    onClearHistory: () -> Unit,
    onDeleteHistoryItem: (Long) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Calculation History",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (historyList.isNotEmpty()) {
                    TextButton(
                        onClick = onClearHistory,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("clear_history_btn")
                    ) {
                        Text("Clear All")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (historyList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HistoryToggleOff,
                            contentDescription = "Empty History",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No history yet",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.heightIn(max = 400.dp)
                ) {
                    items(historyList) { item ->
                        HistoryCard(
                            item = item,
                            onClick = { onItemClicked(item) },
                            onDelete = { onDeleteHistoryItem(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryCard(
    item: HistoryItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("history_item_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.expression,
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "= ${item.result}",
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_item_btn_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete item",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                )
            }
        }
    }
}

fun String.capitalize(): String {
    return replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}
