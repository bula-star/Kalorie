package com.example.kalorie

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Green = Color(0xFF27966B)
private val Background = Color(0xFFF5F8F6)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val prefs = remember { KaloriePreferences(applicationContext) }
            val dark by prefs.darkTheme.collectAsState()
            val scheme = if (dark) darkColorScheme(primary = Green)
            else lightColorScheme(primary = Green)
            MaterialTheme(colorScheme = scheme) {
                val ounces by prefs.useOunces.collectAsState()
                CompositionLocalProvider(LocalMassUnit provides if (ounces) MassUnit.OUNCE else MassUnit.GRAM) {
                    KalorieRoot(prefs = prefs)
                }
            }
        }
    }
}

/**
 * Jedno miejsce zarządzające uwierzytelnianiem i współdzielonym stanem aplikacji.
 * Wymaga istniejących plików AuthViewModel.kt i LoginScreen.kt.
 */
@Composable
fun KalorieRoot(prefs: KaloriePreferences) {
    val authViewModel: AuthViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel()
    val appViewModel: AppViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel()

    var guestMode by rememberSaveable { mutableStateOf(false) }
    val firebaseUserId = authViewModel.userId
    val activeUserId = when {
        firebaseUserId != null -> firebaseUserId
        guestMode -> "local"
        else -> null
    }

    // Ustawiamy profil w Room przed pokazaniem jego danych.
    val dataUserId by appViewModel.userId.collectAsState()
    LaunchedEffect(activeUserId) {
        if (activeUserId != null) appViewModel.setUser(activeUserId)
    }

    when {
        activeUserId == null -> LoginScreen(
            viewModel = authViewModel,
            onGuest = { guestMode = true }
        )
        dataUserId != activeUserId -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator() }
        else -> key(activeUserId) {
            KalorieApp(
                appViewModel = appViewModel,
                prefs = prefs,
                onLogout = {
                    guestMode = false
                    authViewModel.logout()
                },
                isGuest = firebaseUserId == null
            )
        }
    }
}

@Composable
fun KalorieApp(
    appViewModel: AppViewModel,
    prefs: KaloriePreferences,
    onLogout: () -> Unit,
    isGuest: Boolean
) {

    var selectedScreen by rememberSaveable {
        mutableIntStateOf(0)
    }

    var showAddMeal by remember {
        mutableStateOf(false)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,

        bottomBar = {
            if (!showAddMeal) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    NavigationBarItem(
                        selected = selectedScreen == 0,
                        onClick = { selectedScreen = 0 },
                        icon = {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = "Ekran główny"
                            )
                        },
                        label = { Text("Ekran główny") }
                    )

                    NavigationBarItem(
                        selected = selectedScreen == 1,
                        onClick = { selectedScreen = 1 },
                        icon = {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = "Historia"
                            )
                        },
                        label = { Text("Historia") }
                    )

                    NavigationBarItem(
                        selected = selectedScreen == 2,
                        onClick = { selectedScreen = 2 },
                        icon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Ustawienia"
                            )
                        },
                        label = { Text("Ustawienia") }
                    )
                }
            }
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(key(selectedScreen, showAddMeal) { rememberScrollState() })
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            if (showAddMeal) {
                AddMealScreen(
                    onBack = {
                        showAddMeal = false
                        selectedScreen = 0
                    },
                    appViewModel = appViewModel
                )
            } else {

                when (selectedScreen) {
                    0 -> DashboardScreen(
                        appViewModel = appViewModel,
                        prefs = prefs,
                        onAddMeal = { showAddMeal = true }
                    )

                    1 -> HistoryScreen(
                        appViewModel = appViewModel
                    )

                    2 -> {
                        SettingsScreen(prefs)
                        Button(
                            onClick = onLogout,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isGuest) "Wyjdź z trybu gościa" else "Wyloguj się")
                        }
                    }
                }
            }
        }
    }
}


// --------------------------
// EKRAN 1: PULPIT
// --------------------------

@Composable
fun DashboardScreen(
    appViewModel: AppViewModel,
    prefs: KaloriePreferences,
    onAddMeal: () -> Unit
) {
    val meals by appViewModel.meals.collectAsState()
    val goals by prefs.goals.collectAsState()
    val calendar = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val start = calendar.timeInMillis
    calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
    val end = calendar.timeInMillis
    val today = meals.filter { it.createdAt in start until end }
    val calories = today.sumOf { it.calories }
    val protein = today.sumOf { it.protein }
    val fat = today.sumOf { it.fat }
    val carbs = today.sumOf { it.carbs }
    val unit = LocalMassUnit.current
    fun progress(value: Double, goal: Double): Float =
        (value / goal).toFloat().coerceIn(0f, 1f)

    Text("Kalorie", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Green)
    Text("Twój dziennik żywieniowy", color = MaterialTheme.colorScheme.onSurfaceVariant)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Dzisiejsze kalorie", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("%.0f kcal".format(calories), fontSize = 36.sp,
                fontWeight = FontWeight.Bold, color = Green)
            Text("Cel: ${goals.calories} kcal")
            LinearProgressIndicator(
                progress = { progress(calories, goals.calories.toDouble()) },
                modifier = Modifier.fillMaxWidth().height(10.dp),
                color = Green
            )
            Text(
                if (calories > goals.calories)
                    "Przekroczono cel o %.0f kcal".format(calories - goals.calories)
                else "Pozostało %.0f kcal".format(goals.calories - calories)
            )
        }
    }
    StepCounterCard()
    Text("Makroskładniki", fontSize = 22.sp, fontWeight = FontWeight.Bold)
    MacroCard("Białko", unit.progressText(protein, goals.protein),
        progress(protein, goals.protein))
    MacroCard("Tłuszcze", unit.progressText(fat, goals.fat),
        progress(fat, goals.fat))
    MacroCard("Węglowodany", unit.progressText(carbs, goals.carbs),
        progress(carbs, goals.carbs))
    Button(
        onClick = onAddMeal,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(18.dp)
    ) { Text("+ Dodaj posiłek") }
}

@Composable
fun MacroCard(
    title: String,
    value: String,
    progress: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, fontWeight = FontWeight.Medium)
                Text(value, color = Color.Gray)
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = Green,
                trackColor = Color(0xFFE4EFE9)
            )
        }
    }
}

// --------------------------
// EKRAN 2: HISTORIA
// --------------------------


@Composable
fun HistoryScreen(appViewModel: AppViewModel) {

    val allMeals by appViewModel.meals.collectAsState()
    val userId by appViewModel.userId.collectAsState()
    val zone = java.time.ZoneId.systemDefault()
    val days = remember(allMeals, userId, zone) { mealsByDay(allMeals, userId, zone) }
    var selectedDay by rememberSaveable(userId) {
        mutableLongStateOf(java.time.LocalDate.now(zone).toEpochDay())
    }
    val date = java.time.LocalDate.ofEpochDay(selectedDay)
    val meals = days[date].orEmpty()
    var selectedMealId by rememberSaveable(userId) { mutableStateOf<String?>(null) }

    val selectedMeal = meals.find {
        it.id == selectedMealId
    }

    if (selectedMeal != null) {
        androidx.activity.compose.BackHandler { selectedMealId = null }
        MealDetailsScreen(
            meal = selectedMeal,
            onBack = {
                selectedMealId = null
            }
        )
    } else {
        Text(
            text = "Historia posiłków",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        HistoryCalendar(date, days) { selectedDay = it.toEpochDay() }

        meals.forEach { meal ->
            Card(
                onClick = {
                    selectedMealId = meal.id
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = meal.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "%.0f kcal".format(
                                meal.calories
                            ),
                            color = Green
                        )

                        Text(
                            text = java.text.SimpleDateFormat(
                                "dd.MM.yyyy HH:mm",
                                java.util.Locale.forLanguageTag("pl-PL")
                            ).format(
                                java.util.Date(meal.createdAt)
                            ),
                            color = Color.Gray
                        )
                    }

                    Text(
                        text = "Zobacz ›",
                        color = Green
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryCard(
    mealType: String,
    mealName: String,
    calories: String,
    time: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    mealType,
                    fontSize = 22.sp,
                    color = Green,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    time,
                    color = Color.Gray
                )
            }

            Text(
                mealName,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                calories,
                color = Green,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// --------------------------
// EKRAN 3: USTAWIENIA
// --------------------------


@Composable
fun AddMealScreen(
    onBack: () -> Unit,
    appViewModel: AppViewModel
) {

    val unit = LocalMassUnit.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    var mealName by remember { mutableStateOf("") }
    var grams by remember(unit) { mutableStateOf(unit.reference.toString()) }
    var selectedProduct by remember {
        mutableStateOf<FoodProduct?>(null)
    }

    val ingredients = remember {
        mutableStateListOf<MealIngredient>()
    }

    val total = ingredients.fold(Nutrition()) { sum, item ->
        sum + item.nutrition
    }

    TextButton(onClick = onBack) {
        Text("← Wróć")
    }

    Text(
        "Nowy posiłek",
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        color = Green
    )

    OutlinedTextField(
        value = mealName,
        onValueChange = { mealName = it },
        label = { Text("Nazwa posiłku") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )

    fun selectProduct(product: FoodProduct) {
        selectedProduct = product
        message = ""
    }

    if (selectedProduct == null) {
        ProductSearch(appViewModel, ::selectProduct)
        ManualProductForm(::selectProduct)
    } else {
        TextButton(onClick = { selectedProduct = null }) { Text("Zmień produkt") }
    }

    if (selectedProduct != null) {
        Text("Wybrano: ${selectedProduct?.name}")
        OutlinedTextField(
            value = grams,
            onValueChange = { grams = it },
            label = { Text("Ilość (${unit.symbol})") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            onClick = {
                val amount = grams
                    .replace(',', '.')
                    .toDoubleOrNull()

                val product = selectedProduct

                if (product != null &&
                    amount != null &&
                    amount.isFinite() &&
                    amount > 0
                ) {
                    ingredients.add(
                        MealIngredient(product, unit.toGrams(amount))
                    )
                    selectedProduct = null
                    grams = unit.reference.toString()
                    message = ""
                } else {
                    message = "Podaj poprawną masę porcji."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("+ Dodaj produkt")
        }
    }

    Text(
        "Składniki posiłku",
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold
    )

    ingredients.forEach { ingredient ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(ingredient.product.name)
                    Text(
                        unit.format(ingredient.grams),
                        color = Color.Gray
                    )
                }
                TextButton(
                    onClick = { ingredients.remove(ingredient) }
                ) {
                    Text("Usuń")
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Podsumowanie",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text("Kalorie: %.1f kcal".format(total.calories))
            Text("Białko: ${unit.format(total.protein)}")
            Text("Tłuszcze: ${unit.format(total.fat)}")
            Text("Węglowodany: ${unit.format(total.carbs)}")
            Text("Błonnik: ${unit.format(total.fiber)}")
        }
    }

    Button(
        onClick = {
            saving = true
            message = ""

            val savedIngredients = ingredients.toList()
            val meal = MealEntity(
                id = java.util.UUID.randomUUID().toString(),
                userId = appViewModel.userId.value,
                name = mealName.trim(),
                createdAt = System.currentTimeMillis(),
                calories = total.calories,
                protein = total.protein,
                fat = total.fat,
                carbs = total.carbs,
                fiber = total.fiber,
                ingredientsJson = ingredientsToJson(savedIngredients)
            )

            scope.launch {
                val result = appViewModel.saveMeal(meal, savedIngredients)
                saving = false

                if (result.isSuccess) {
                    onBack()
                } else {
                    message = "Nie udało się zapisać posiłku."
                }
            }
        },
        enabled = !saving && mealName.isNotBlank() && ingredients.isNotEmpty(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (saving) "Zapisywanie..." else "Zapisz posiłek")
    }

    if (message.isNotBlank()) {
        Text(
            message,
            color = MaterialTheme.colorScheme.error
        )
    }
}
