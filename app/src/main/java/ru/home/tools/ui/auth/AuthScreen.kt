package ru.home.tools.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.home.tools.container
import ru.home.tools.data.AuthResult
import ru.home.tools.data.DemoData
import ru.home.tools.data.Registration
import ru.home.tools.data.UserRepository
import ru.home.tools.model.EntranceCode
import ru.home.tools.ui.components.BuildingBadge
import ru.home.tools.ui.components.Skyline
import ru.home.tools.ui.profile.RulesText
import ru.home.tools.ui.theme.StatusColors

data class AuthUiState(
    val register: Boolean = false,
    val name: String = "",
    val login: String = "",
    val password: String = "",
    val code: String = "",
    val apartment: String = "",
    val phone: String = "",
    val rulesAccepted: Boolean = false,
    val codeMatch: EntranceCode? = null,
    val error: String? = null,
    val busy: Boolean = false,
)

class AuthViewModel(private val users: UserRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state = _state.asStateFlow()

    fun edit(block: AuthUiState.() -> AuthUiState) = _state.update { it.block().copy(error = null) }

    fun onCode(code: String) {
        val digits = code.filter(Char::isDigit).take(4)
        _state.update { it.copy(code = digits, codeMatch = null, error = null) }
        if (digits.length == 4) viewModelScope.launch {
            val match = users.findCode(digits)
            _state.update { if (it.code == digits) it.copy(codeMatch = match) else it }
        }
    }

    fun submit() = run {
        val s = _state.value
        if (s.register) {
            users.register(Registration(s.name, s.login, s.password, s.code, s.apartment, s.phone, s.rulesAccepted))
        } else {
            users.login(s.login, s.password)
        }
    }

    fun demo() = run { users.demoLogin() }

    private fun run(action: suspend () -> AuthResult) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val result = action()
            _state.update { it.copy(busy = false, error = (result as? AuthResult.Error)?.message) }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { AuthViewModel(container.users) } }
    }
}

@Composable
fun AuthScreen(vm: AuthViewModel = viewModel(factory = AuthViewModel.Factory)) {
    val s by vm.state.collectAsStateWithLifecycle()
    var showPassword by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .imePadding(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF8F2F14), MaterialTheme.colorScheme.primary)))
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 28.dp),
        ) {
            Column {
                Text("У соседа", style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text(
                    "Дрели, стремянки и пылесосы у соседей по дому. Ул. Болотниковская, 36 · корпуса 36к1–36к6",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(top = 6.dp),
                )
                Spacer(Modifier.height(20.dp))
                Skyline(Modifier.fillMaxWidth().height(110.dp), lit = s.codeMatch?.building)
            }
        }

        Card(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .offset(y = (-16).dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = !s.register, onClick = { vm.edit { copy(register = false) } }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Вход") }
                    SegmentedButton(selected = s.register, onClick = { vm.edit { copy(register = true) } }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Регистрация") }
                }
                if (s.register) {
                    Field(s.name, { v -> vm.edit { copy(name = v) } }, "Имя и фамилия", Icons.Outlined.Person)
                }
                Field(s.login, { v -> vm.edit { copy(login = v) } }, "Логин", Icons.Outlined.AlternateEmail, keyboard = KeyboardType.Email)
                OutlinedTextField(
                    value = s.password,
                    onValueChange = { v -> vm.edit { copy(password = v) } },
                    label = { Text("Пароль") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Показать пароль")
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (s.register) {
                    OutlinedTextField(
                        value = s.code,
                        onValueChange = vm::onCode,
                        label = { Text("Код подъезда") },
                        leadingIcon = { Icon(Icons.Outlined.Key, null) },
                        trailingIcon = { s.codeMatch?.let { Icon(Icons.Outlined.CheckCircle, null, tint = StatusColors.free) } },
                        supportingText = {
                            val match = s.codeMatch
                            when {
                                match != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    BuildingBadge(match.building)
                                    Text("  ${match.building.title}, подъезд ${match.entrance}", color = StatusColors.free)
                                }
                                s.code.length == 4 -> Text("Код не найден", color = MaterialTheme.colorScheme.error)
                                else -> Text("Код висит у лифта или его подскажет администратор дома")
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Field(s.apartment, { v -> vm.edit { copy(apartment = v) } }, "Квартира", Icons.Outlined.Home, keyboard = KeyboardType.Number, modifier = Modifier.weight(0.8f))
                        Field(s.phone, { v -> vm.edit { copy(phone = v) } }, "Телефон", Icons.Outlined.Phone, keyboard = KeyboardType.Phone, modifier = Modifier.weight(1.2f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(s.rulesAccepted, onCheckedChange = { v -> vm.edit { copy(rulesAccepted = v) } })
                        Text("Принимаю ", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "правила аренды",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { showRules = true },
                        )
                    }
                }
                s.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                Button(onClick = vm::submit, enabled = !s.busy, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(12.dp)) {
                    if (s.busy) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    else Text(if (s.register) "Зарегистрироваться" else "Войти")
                }
                TextButton(onClick = vm::demo, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Войти как гость (демо)") }
            }
        }

        Text(
            "Демо-аккаунты: ${DemoData.GUEST_LOGIN} / ${DemoData.PASSWORD} — жилец, ${DemoData.ADMIN_LOGIN} / ${DemoData.ADMIN_PASSWORD} — администратор. " +
                "Код подъезда для регистрации: 4821 (36к1, подъезд 2).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        )
    }

    if (showRules) {
        AlertDialog(
            onDismissRequest = { showRules = false },
            title = { Text("Правила аренды") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { RulesText() } },
            confirmButton = {
                TextButton(onClick = { vm.edit { copy(rulesAccepted = true) }; showRules = false }) { Text("Принимаю") }
            },
            dismissButton = { TextButton(onClick = { showRules = false }) { Text("Закрыть") } },
        )
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboard: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, null) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        singleLine = true,
        modifier = modifier,
    )
}
