package com.launchpad.notepad

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AuthPanel(cardBg: Color, accent: Color, errCol: Color, txt: Color, sub: Color, onOk: (LaunchpadUser) -> Unit) {
    val ctx = LocalContext.current
    var loginMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    Surface(shape = RoundedCornerShape(16.dp), color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val inactive = Color.Black.copy(alpha = 0.08f)
                Button(onClick = { loginMode = false; err = null }, colors = ButtonDefaults.buttonColors(containerColor = if (!loginMode) accent else inactive), modifier = Modifier.weight(1f)) {
                    Text("Register", color = if (!loginMode) Color.White else txt, fontSize = 13.sp)
                }
                Button(onClick = { loginMode = true; err = null }, colors = ButtonDefaults.buttonColors(containerColor = if (loginMode) accent else inactive), modifier = Modifier.weight(1f)) {
                    Text("Login", color = if (loginMode) Color.White else txt, fontSize = 13.sp)
                }
            }
            Text(if (loginMode) "Welcome back! Login cheyyuka" else "Launchpad account create cheyyuka (OTP venda)", fontSize = 12.sp, color = sub)
            if (!loginMode) OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it.filter { c -> c.isDigit() || c == '+' } }, label = { Text("Mobile / WhatsApp") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
            if (!loginMode) OutlinedTextField(email, { email = it }, label = { Text("Email ID") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(pin, { if (it.length <= 4) pin = it.filter(Char::isDigit) }, label = { Text("4-Digit PIN") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true, modifier = Modifier.fillMaxWidth())
            if (!loginMode) OutlinedTextField(code, { code = it }, label = { Text("Sync Code (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            err?.let { Text(it, color = errCol, fontSize = 12.sp) }
            Button(onClick = {
                val res = if (loginMode) AuthStore.login(ctx, phone, pin) else AuthStore.register(ctx, name, phone, email, pin, code)
                if (res is AuthResult.Success) onOk(res.user) else if (res is AuthResult.Error) err = res.message
            }, colors = ButtonDefaults.buttonColors(containerColor = accent), modifier = Modifier.fillMaxWidth().height(46.dp)) {
                Text(if (loginMode) "Login" else "Create Account", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
