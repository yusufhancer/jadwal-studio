package com.jadwalstudio.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jadwalstudio.app.R
import com.jadwalstudio.app.data.SchoolIdentityResult
import com.jadwalstudio.app.ui.theme.BgCream
import com.jadwalstudio.app.ui.theme.LoraFontFamily
import com.jadwalstudio.app.ui.theme.SageGreen
import com.jadwalstudio.app.ui.theme.TextDark
import com.jadwalstudio.app.ui.theme.White
import kotlinx.coroutines.delay

val ExactCurvedHeaderShape = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height * 0.70f)
    cubicTo(
        size.width * 0.85f, size.height * 0.74f,
        size.width * 0.76f, size.height * 1.0f,
        size.width * 0.64f, size.height * 1.0f
    )
    cubicTo(
        size.width * 0.51f, size.height * 1.0f,
        size.width * 0.44f, size.height * 0.67f,
        0f, size.height * 0.67f
    )
    close()
}

@Composable
fun AuthHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ExactCurvedHeaderShape)
            .background(SageGreen)
            .statusBarsPadding()
            .height(104.dp)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_header),
                contentDescription = "Logo Header",
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "JadwalStudio",
                    color = White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = LoraFontFamily
                )
                Text(
                    text = "Personal planner",
                    color = White.copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic
                )
            }
        }
    }
}

// ---------------------- LOGIN SCREEN ----------------------
@Composable
fun LoginScreen(
    onLoginSuccess: (String, String, Boolean) -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCream)
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AuthHeader()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .padding(horizontal = 24.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ilustrasi_login),
                contentDescription = "Ilustrasi Login",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Selamat Datang",
                color = SageGreen,
                fontSize = 25.sp,
                fontFamily = LoraFontFamily,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "NIS / NIP atau Gmail",
                    color = TextDark,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = { Text("Masukkan NIS, NIP, atau Gmail", color = Color.Gray, fontSize = 13.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SageGreen.copy(alpha = 0.6f),
                        focusedContainerColor = BgCream,
                        unfocusedContainerColor = BgCream
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Password",
                    color = TextDark,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = { Text("Masukkan password (min. 8 karakter)", color = Color.Gray, fontSize = 13.5.sp) },
                    singleLine = true,
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle password",
                                tint = Color.Gray
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SageGreen.copy(alpha = 0.6f),
                        focusedContainerColor = BgCream,
                        unfocusedContainerColor = BgCream
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = rememberMe,
                            onCheckedChange = { rememberMe = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = SageGreen,
                                checkmarkColor = White
                            )
                        )
                        Text(
                            text = "Ingat saya",
                            color = TextDark,
                            fontSize = 12.5.sp
                        )
                    }

                    Text(
                        text = "Lupa Password?",
                        color = TextDark,
                        fontSize = 12.5.sp,
                        modifier = Modifier.clickable { onNavigateToForgotPassword() }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { onLoginSuccess(email.trim(), password, rememberMe) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SageGreen,
                        contentColor = White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "MASUK",
                        color = White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Belum punya akun? ",
                        color = Color.DarkGray,
                        fontSize = 13.5.sp
                    )
                    Text(
                        text = "Daftar",
                        color = SageGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.clickable { onNavigateToRegister() }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// ---------------------- REGISTER SCREEN ----------------------
@Composable
fun RegisterScreen(
    onRegisterSuccess: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onRegisterFull: ((name: String, email: String, password: String, confirmation: String, role: String, identityNumber: String, className: String) -> Unit)? = null,
    onLookupIdentity: suspend (String) -> SchoolIdentityResult? = { null },
    onNavigateToLogin: () -> Unit
) {
    var selectedRole by remember { mutableStateOf("student") }
    var identityInput by remember { mutableStateOf("") }
    var lookupResult by remember { mutableStateOf<SchoolIdentityResult?>(null) }
    var lookingUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isConfirmVisible by remember { mutableStateOf(false) }
    var agreeTerms by remember { mutableStateOf(true) }

    LaunchedEffect(identityInput) {
        val cleanDigits = identityInput.filter { it.isDigit() }
        if (cleanDigits.length < 4) {
            lookupResult = null
            lookingUp = false
            return@LaunchedEffect
        }
        lookingUp = true
        delay(280)
        val res = runCatching { onLookupIdentity(cleanDigits) }.getOrNull()
        lookupResult = res
        if (res != null) {
            selectedRole = res.role
        }
        lookingUp = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCream)
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AuthHeader()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ilustrasi_register),
                contentDescription = "Ilustrasi Register",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Buat Akun Sekolah",
                color = SageGreen,
                fontSize = 23.sp,
                fontFamily = LoraFontFamily,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Role Selector: Pelajar (NIS) vs Pengajar (NIP)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFEDE8DF)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("student" to "Pelajar / Pribadi (NIS)", "teacher" to "Pengajar / Guru (NIP)").forEach { (rVal, rLabel) ->
                        val active = selectedRole == rVal
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (selectedRole != rVal) {
                                        selectedRole = rVal
                                        if (lookupResult != null && lookupResult?.role != rVal) {
                                            identityInput = ""
                                            lookupResult = null
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) SageGreen else Color.Transparent
                        ) {
                            Text(
                                text = rLabel,
                                color = if (active) White else TextDark,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val idLabel = if (selectedRole == "teacher") "NIP Guru SMKN 8" else "NIS Siswa SMKN 8"
                val idPlaceholder = if (selectedRole == "teacher") "Masukkan NIP (tanpa/dengan spasi)" else "Contoh: 11834"
                OutlinedTextField(
                    value = identityInput,
                    onValueChange = { identityInput = it },
                    label = { Text(idLabel, fontSize = 12.sp) },
                    placeholder = { Text(idPlaceholder, color = Color.Gray, fontSize = 13.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailingIcon = {
                        if (lookingUp) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = SageGreen
                            )
                        } else if (lookupResult != null) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Terverifikasi",
                                tint = SageGreen
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SageGreen.copy(alpha = 0.6f),
                        focusedContainerColor = BgCream,
                        unfocusedContainerColor = BgCream
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                val digitsCount = identityInput.count { it.isDigit() }
                if (lookupResult != null) {
                    val res = lookupResult!!
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE8EFEA),
                        border = BorderStroke(1.dp, Color(0xFFC5D8CD))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = res.fullName,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1F352E)
                            )
                            Text(
                                text = if (res.role == "teacher") {
                                    "Pengajar • ${res.classOrSubject}"
                                } else {
                                    "Pelajar • Kelas ${res.classOrSubject}"
                                },
                                fontSize = 12.sp,
                                color = Color(0xFF4F7366),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else if (digitsCount >= 4 && !lookingUp) {
                    Text(
                        text = "NIS / NIP belum terdaftar di data direktori SMKN 8 Semarang.",
                        fontSize = 11.5.sp,
                        color = Color(0xFFD9534F)
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Gmail (untuk Reset Password)", fontSize = 12.sp) },
                    placeholder = { Text("Masukkan alamat Gmail aktif", color = Color.Gray, fontSize = 13.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SageGreen.copy(alpha = 0.6f),
                        focusedContainerColor = BgCream,
                        unfocusedContainerColor = BgCream
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password", fontSize = 12.sp) },
                    placeholder = { Text("Minimal 8 karakter", color = Color.Gray, fontSize = 13.sp) },
                    singleLine = true,
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle password",
                                tint = Color.Gray
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SageGreen.copy(alpha = 0.6f),
                        focusedContainerColor = BgCream,
                        unfocusedContainerColor = BgCream
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Konfirmasi Password", fontSize = 12.sp) },
                    placeholder = { Text("Ulangi password", color = Color.Gray, fontSize = 13.sp) },
                    singleLine = true,
                    visualTransformation = if (isConfirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { isConfirmVisible = !isConfirmVisible }) {
                            Icon(
                                imageVector = if (isConfirmVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle confirm password",
                                tint = Color.Gray
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SageGreen.copy(alpha = 0.6f),
                        focusedContainerColor = BgCream,
                        unfocusedContainerColor = BgCream
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = agreeTerms,
                        onCheckedChange = { agreeTerms = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = SageGreen,
                            checkmarkColor = White
                        )
                    )
                    Text(
                        text = "Saya setuju dengan Syarat & Ketentuan dan Kebijakan Privasi",
                        color = TextDark,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }

                Button(
                    onClick = {
                        val verified = lookupResult
                        if (onRegisterFull != null && verified != null) {
                            onRegisterFull(
                                verified.fullName,
                                email.trim(),
                                password,
                                confirmPassword,
                                verified.role,
                                verified.identityNumber,
                                verified.classOrSubject
                            )
                        } else if (verified != null) {
                            onRegisterSuccess(verified.fullName, email.trim(), password, confirmPassword)
                        }
                    },
                    enabled = agreeTerms && lookupResult != null && !lookingUp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SageGreen,
                        contentColor = White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "DAFTAR",
                        color = White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("Sudah punya akun? ", color = Color.DarkGray, fontSize = 13.5.sp)
                    Text(
                        text = "Masuk",
                        color = SageGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.clickable { onNavigateToLogin() }
                    )
                }
            }
        }
    }
}

// ---------------------- FORGOT PASSWORD SCREEN ----------------------
@Composable
fun ForgotPasswordScreen(
    onNavigateBack: () -> Unit,
    onSendCode: () -> Unit = {},
    onSendResetEmail: ((String) -> Unit)? = null
) {
    var email by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCream)
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AuthHeader()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(min = 130.dp, max = 230.dp)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ilustrasi_forgot_password),
                    contentDescription = "Ilustrasi Lupa Password",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Lupa Password?",
                color = SageGreen,
                fontSize = 25.sp,
                fontFamily = LoraFontFamily,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Tenang, kami akan membantu kamu\nmendapatkan kembali akses ke akunmu.",
                color = Color.DarkGray,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Email", color = TextDark, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = { Text("Masukkan email", color = Color.Gray, fontSize = 13.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SageGreen.copy(alpha = 0.6f),
                        focusedContainerColor = BgCream,
                        unfocusedContainerColor = BgCream
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (onSendResetEmail != null) onSendResetEmail(email.trim())
                        else onSendCode()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SageGreen,
                        contentColor = White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "KIRIM KODE",
                        color = White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("Sudah ingat password? ", color = Color.DarkGray, fontSize = 13.5.sp)
                    Text(
                        text = "Kembali",
                        color = SageGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.clickable { onNavigateBack() }
                    )
                }
            }
        }
    }
}
