package com.example.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HistoryDatabase
import com.example.data.HistoryItem
import com.example.data.HistoryRepository
import com.example.util.ExpressionEvaluator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToLong

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: HistoryRepository

    init {
        val database = HistoryDatabase.getDatabase(application)
        repository = HistoryRepository(database.historyDao())
    }

    // --- Calculation History (Room) ---
    val calculationHistory: StateFlow<List<HistoryItem>> = repository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    // --- Mode Management ---
    var currentMode by mutableStateOf(CalculatorMode.SCIENTIFIC)

    // --- Scientific & Standard Mode State ---
    var expression by mutableStateOf("")
        private set
    var resultText by mutableStateOf("0")
        private set
    var isRadians by mutableStateOf(true)
        private set

    fun appendToExpression(value: String) {
        // If appending a trig function or log, automatically append the opening parenthesis
        val toAppend = when (value) {
            "sin", "cos", "tan", "asin", "acos", "atan", "log", "ln", "√" -> "$value("
            else -> value
        }
        expression += toAppend
        evaluateLiveExpression()
    }

    fun deleteLast() {
        if (expression.isNotEmpty()) {
            expression = expression.dropLast(1)
            evaluateLiveExpression()
        }
    }

    fun clearAll() {
        expression = ""
        resultText = "0"
    }

    fun toggleRadians() {
        isRadians = !isRadians
        evaluateLiveExpression()
    }

    private fun evaluateLiveExpression() {
        if (expression.isEmpty()) {
            resultText = "0"
            return
        }
        try {
            // Count matching parentheses and insert closing ones implicitly for live evaluation
            var tempExpression = expression
            val openCount = tempExpression.count { it == '(' }
            val closeCount = tempExpression.count { it == ')' }
            if (openCount > closeCount) {
                tempExpression += ")".repeat(openCount - closeCount)
            }
            val evaluator = ExpressionEvaluator(isRadians)
            val evalResult = evaluator.evaluate(tempExpression)
            resultText = formatResult(evalResult)
        } catch (e: Exception) {
            // Live evaluation doesn't show errors immediately unless finalized
        }
    }

    fun finalizeEvaluation() {
        if (expression.isEmpty()) return
        try {
            // Close any unmatched parentheses
            var finalExpression = expression
            val openCount = finalExpression.count { it == '(' }
            val closeCount = finalExpression.count { it == ')' }
            if (openCount > closeCount) {
                finalExpression += ")".repeat(openCount - closeCount)
                expression = finalExpression
            }

            val evaluator = ExpressionEvaluator(isRadians)
            val evalResult = evaluator.evaluate(finalExpression)
            val formattedResult = formatResult(evalResult)
            
            // Save to database
            viewModelScope.launch {
                repository.insert(HistoryItem(expression = expression, result = formattedResult))
            }

            expression = formattedResult
            resultText = formattedResult
        } catch (e: Exception) {
            resultText = e.message ?: "Error"
        }
    }

    private fun formatResult(value: Double): String {
        if (value.isNaN()) return "NaN"
        if (value.isInfinite()) return "Infinity"
        // Return rounded double to 8 decimal places max, avoiding trailing zeros
        val rounded = (value * 1e8).roundToLong() / 1e8
        val str = rounded.toString()
        return if (str.endsWith(".0")) str.dropLast(2) else str
    }

    // --- Programmer Mode State ---
    var programmerInput by mutableStateOf("0")
        private set
    var programmerBase by mutableStateOf(Base.DECIMAL)
        private set

    var decValue by mutableStateOf("0")
        private set
    var binValue by mutableStateOf("0")
        private set
    var octValue by mutableStateOf("0")
        private set
    var hexValue by mutableStateOf("0")
        private set

    fun setProgrammerBaseType(base: Base) {
        programmerBase = base
        updateProgrammerConversions()
    }

    fun handleProgrammerInput(input: String) {
        if (input == "C") {
            programmerInput = "0"
        } else if (input == "⌫") {
            programmerInput = if (programmerInput.length > 1) programmerInput.dropLast(1) else "0"
        } else {
            if (programmerInput == "0" && input != ".") {
                programmerInput = input
            } else {
                programmerInput += input
            }
        }
        updateProgrammerConversions()
    }

    private fun updateProgrammerConversions() {
        try {
            val num: Long = when (programmerBase) {
                Base.DECIMAL -> programmerInput.toLongOrNull(10) ?: 0L
                Base.BINARY -> programmerInput.toLongOrNull(2) ?: 0L
                Base.OCTAL -> programmerInput.toLongOrNull(8) ?: 0L
                Base.HEXADECIMAL -> programmerInput.uppercase(Locale.getDefault()).toLongOrNull(16) ?: 0L
            }
            decValue = num.toString(10)
            binValue = num.toString(2).padStart(8, '0')
            octValue = num.toString(8)
            hexValue = num.toString(16).uppercase(Locale.getDefault())
        } catch (e: Exception) {
            decValue = "Error"
            binValue = "Error"
            octValue = "Error"
            hexValue = "Error"
        }
    }

    // --- Unit Converter State ---
    var converterCategory by mutableStateOf(ConverterCategory.LENGTH)
    var fromUnit by mutableStateOf("m")
    var toUnit by mutableStateOf("km")
    var fromValue by mutableStateOf("1")
    var toValue by mutableStateOf("0.001")

    fun onConverterCategoryChanged(category: ConverterCategory) {
        converterCategory = category
        val units = getUnitsForCategory(category)
        fromUnit = units.getOrNull(0) ?: ""
        toUnit = units.getOrNull(1) ?: units.getOrNull(0) ?: ""
        performUnitConversion()
    }

    fun onUnitChanged(isFrom: Boolean, unit: String) {
        if (isFrom) {
            fromUnit = unit
        } else {
            toUnit = unit
        }
        performUnitConversion()
    }

    fun onConverterInputChanged(value: String) {
        fromValue = value
        performUnitConversion()
    }

    fun performUnitConversion() {
        val inputDouble = fromValue.toDoubleOrNull() ?: 0.0
        val result = when (converterCategory) {
            ConverterCategory.LENGTH -> convertLength(inputDouble, fromUnit, toUnit)
            ConverterCategory.WEIGHT -> convertWeight(inputDouble, fromUnit, toUnit)
            ConverterCategory.TEMPERATURE -> convertTemperature(inputDouble, fromUnit, toUnit)
            ConverterCategory.AREA -> convertArea(inputDouble, fromUnit, toUnit)
        }
        toValue = formatResult(result)
    }

    fun getUnitsForCategory(category: ConverterCategory): List<String> {
        return when (category) {
            ConverterCategory.LENGTH -> listOf("m", "km", "cm", "mm", "inch", "ft", "yd", "mile")
            ConverterCategory.WEIGHT -> listOf("g", "kg", "mg", "lb", "oz")
            ConverterCategory.TEMPERATURE -> listOf("°C", "°F", "K")
            ConverterCategory.AREA -> listOf("m²", "km²", "ft²", "acre", "hectare")
        }
    }

    private fun convertLength(value: Double, from: String, to: String): Double {
        // Base is meter
        val inMeters = when (from) {
            "m" -> value
            "km" -> value * 1000.0
            "cm" -> value * 0.01
            "mm" -> value * 0.001
            "inch" -> value * 0.0254
            "ft" -> value * 0.3048
            "yd" -> value * 0.9144
            "mile" -> value * 1609.344
            else -> value
        }
        return when (to) {
            "m" -> inMeters
            "km" -> inMeters / 1000.0
            "cm" -> inMeters / 0.01
            "mm" -> inMeters / 0.001
            "inch" -> inMeters / 0.0254
            "ft" -> inMeters / 0.3048
            "yd" -> inMeters / 0.9144
            "mile" -> inMeters / 1609.344
            else -> inMeters
        }
    }

    private fun convertWeight(value: Double, from: String, to: String): Double {
        // Base is gram
        val inGrams = when (from) {
            "g" -> value
            "kg" -> value * 1000.0
            "mg" -> value * 0.001
            "lb" -> value * 453.59237
            "oz" -> value * 28.349523
            else -> value
        }
        return when (to) {
            "g" -> inGrams
            "kg" -> inGrams / 1000.0
            "mg" -> inGrams / 0.001
            "lb" -> inGrams / 453.59237
            "oz" -> inGrams / 28.349523
            else -> inGrams
        }
    }

    private fun convertTemperature(value: Double, from: String, to: String): Double {
        val inCelsius = when (from) {
            "°C" -> value
            "°F" -> (value - 32.0) * 5.0 / 9.0
            "K" -> value - 273.15
            else -> value
        }
        return when (to) {
            "°C" -> inCelsius
            "°F" -> inCelsius * 9.0 / 5.0 + 32.0
            "K" -> inCelsius + 273.15
            else -> inCelsius
        }
    }

    private fun convertArea(value: Double, from: String, to: String): Double {
        // Base is square meter
        val inSqMeters = when (from) {
            "m²" -> value
            "km²" -> value * 1000000.0
            "ft²" -> value * 0.092903
            "acre" -> value * 4046.856
            "hectare" -> value * 10000.0
            else -> value
        }
        return when (to) {
            "m²" -> inSqMeters
            "km²" -> inSqMeters / 1000000.0
            "ft²" -> inSqMeters / 0.092903
            "acre" -> inSqMeters / 4046.856
            "hectare" -> inSqMeters / 10000.0
            else -> inSqMeters
        }
    }

    // --- Scientific Formula Solver State ---
    var selectedFormula by mutableStateOf(Formula.QUADRATIC)
    var formulaInputs = mutableMapOf<String, String>()
    var formulaResult by mutableStateOf("")

    fun onFormulaChanged(formula: Formula) {
        selectedFormula = formula
        formulaInputs.clear()
        formulaResult = ""
    }

    fun onFormulaInputChanged(key: String, value: String) {
        formulaInputs[key] = value
        solveFormula()
    }

    fun solveFormula() {
        try {
            formulaResult = when (selectedFormula) {
                Formula.QUADRATIC -> {
                    val a = formulaInputs["a"]?.toDoubleOrNull() ?: 0.0
                    val b = formulaInputs["b"]?.toDoubleOrNull() ?: 0.0
                    val c = formulaInputs["c"]?.toDoubleOrNull() ?: 0.0
                    if (a == 0.0) {
                        "Coefficient 'a' cannot be 0"
                    } else {
                        val discriminant = b * b - 4 * a * c
                        if (discriminant < 0) {
                            "No real roots (Complex roots)"
                        } else if (discriminant == 0.0) {
                            val x = -b / (2 * a)
                            "x = ${formatResult(x)}"
                        } else {
                            val x1 = (-b + kotlin.math.sqrt(discriminant)) / (2 * a)
                            val x2 = (-b - kotlin.math.sqrt(discriminant)) / (2 * a)
                            "x1 = ${formatResult(x1)}\nx2 = ${formatResult(x2)}"
                        }
                    }
                }
                Formula.NEWTON_LAW -> {
                    val m = formulaInputs["m"]?.toDoubleOrNull() ?: 0.0
                    val a = formulaInputs["a"]?.toDoubleOrNull() ?: 0.0
                    val f = m * a
                    "Force (F) = ${formatResult(f)} N"
                }
                Formula.OHM_LAW -> {
                    val i = formulaInputs["i"]?.toDoubleOrNull() ?: 0.0
                    val r = formulaInputs["r"]?.toDoubleOrNull() ?: 0.0
                    val v = i * r
                    "Voltage (V) = ${formatResult(v)} V"
                }
                Formula.CIRCLE_AREA -> {
                    val r = formulaInputs["r"]?.toDoubleOrNull() ?: 0.0
                    val area = kotlin.math.PI * r * r
                    "Area (A) = ${formatResult(area)} units²"
                }
                Formula.PYTHAGORAS -> {
                    val a = formulaInputs["a"]?.toDoubleOrNull() ?: 0.0
                    val b = formulaInputs["b"]?.toDoubleOrNull() ?: 0.0
                    val c = kotlin.math.sqrt(a * a + b * b)
                    "Hypotenuse (c) = ${formatResult(c)}"
                }
                Formula.BMI -> {
                    val w = formulaInputs["w"]?.toDoubleOrNull() ?: 0.0
                    val h = formulaInputs["h"]?.toDoubleOrNull() ?: 0.0
                    if (h == 0.0) {
                        "Height cannot be 0"
                    } else {
                        val bmi = w / (h * h)
                        val category = when {
                            bmi < 18.5 -> "Underweight"
                            bmi < 25.0 -> "Normal weight"
                            bmi < 30.0 -> "Overweight"
                            else -> "Obese"
                        }
                        "BMI = ${formatResult(bmi)}\nCategory: $category"
                    }
                }
            }
        } catch (e: Exception) {
            formulaResult = "Error: ${e.message}"
        }
    }
}

enum class CalculatorMode {
    SCIENTIFIC, PROGRAMMER, CONVERTER, FORMULA
}

enum class Base {
    DECIMAL, BINARY, OCTAL, HEXADECIMAL
}

enum class ConverterCategory {
    LENGTH, WEIGHT, TEMPERATURE, AREA
}

enum class Formula(val title: String, val formulaStr: String, val inputs: List<String>) {
    QUADRATIC("Quadratic Formula", "ax² + bx + c = 0", listOf("a", "b", "c")),
    NEWTON_LAW("Newton's 2nd Law", "F = m · a", listOf("m (mass)", "a (acceleration)")),
    OHM_LAW("Ohm's Law", "V = I · R", listOf("i (current)", "r (resistance)")),
    CIRCLE_AREA("Area of Circle", "A = π · r²", listOf("r (radius)")),
    PYTHAGORAS("Pythagorean Theorem", "c = √(a² + b²)", listOf("a (side)", "b (side)")),
    BMI("Body Mass Index", "BMI = w / h²", listOf("w (weight in kg)", "h (height in meters)"))
}
