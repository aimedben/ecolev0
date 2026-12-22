package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.licensing.ActivationOutcome
import com.example.licensing.AimedCodeConstants
import com.example.licensing.LicenseFailureReason
import com.example.licensing.LicenseStatus
import com.example.ui.components.HorizonBluePalette
import com.example.ui.components.HorizonBoltIcon
import com.example.ui.components.HorizonBottomCornerWaves
import com.example.ui.components.HorizonGraduationSquircleIcon
import com.example.ui.components.HorizonPrimaryBluePillButton
import com.example.ui.i18n.HorizonStrings
import com.example.ui.i18n.LocalHorizonStrings
import com.example.ui.theme.ErrorRedBgSoft
import com.example.ui.theme.ErrorRedDark
import com.example.ui.theme.ErrorRedMid
import com.example.ui.theme.ResponsiveModalDialog

@Composable
fun ActivationScreen(
    licenseStatus: LicenseStatus,
    currentLanguage: String,
    onSelectLanguage: (String) -> Unit,
    onSubmitActivationCode: (String) -> ActivationOutcome,
    onQuickAccess: () -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    val context = LocalContext.current
    val isDarkTheme = MaterialTheme.colorScheme.background.red < 0.2f
    val lang = currentLanguage.uppercase()

    var activationErrorMessage by remember { mutableStateOf<String?>(null) }
    var activationCodeInput by remember { mutableStateOf("") }

    LaunchedEffect(licenseStatus) {
        val unlicensed = licenseStatus as? LicenseStatus.Unlicensed
        if (unlicensed != null &&
            unlicensed.reason != LicenseFailureReason.MISSING_LICENSE &&
            activationErrorMessage == null
        ) {
            activationErrorMessage = mapFailureReasonToMessage(unlicensed.reason, strings)
        }
    }

    val secureAccessSubtitle = when (lang) {
        "AR" -> "وصول آمن"
        "EN" -> "Secure Access"
        else -> "Accès sécurisé"
    }
    val verifyButtonText = when (lang) {
        "AR" -> "تحقق"
        "EN" -> "Verify"
        else -> "Vérifier"
    }
    val quickAccessLabel = when (lang) {
        "AR" -> "دخول سريع"
        "EN" -> "Quick Access"
        else -> "Accès rapide"
    }
    val orLabel = when (lang) {
        "AR" -> "أو"
        "EN" -> "or"
        else -> "ou"
    }
    val codePlaceholder = when (lang) {
        "AR" -> "أدخل الرمز..."
        "EN" -> "Enter code..."
        else -> "Saisir le code..."
    }

    val bgTop = if (isDarkTheme) Color(0xFF0A1224) else HorizonBluePalette.IceBgTop
    val bgBottom = if (isDarkTheme) Color(0xFF0F1A33) else Color.White
    val titleColor = if (isDarkTheme) Color.White else HorizonBluePalette.DeepNavy
    val mutedColor = if (isDarkTheme) Color(0xFFCBD5E1) else HorizonBluePalette.SlateSubtitle
    val cardBg = if (isDarkTheme) Color(0xFF15223E) else Color.White
    val dividerColor = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else HorizonBluePalette.DividerLight

    val emptyCodeMessage = when (lang) {
        "AR" -> "يرجى إدخال رمز التفعيل"
        "EN" -> "Please enter an activation code"
        else -> "Veuillez saisir un code d'activation"
    }

    val submitCode: () -> Unit = {
        val trimmed = activationCodeInput.trim()
        if (trimmed.isEmpty()) {
            activationErrorMessage = emptyCodeMessage
        } else {
            when (val outcome = onSubmitActivationCode(trimmed)) {
                is ActivationOutcome.Success -> activationErrorMessage = null
                is ActivationOutcome.Failure -> {
                    activationErrorMessage = mapFailureReasonToMessage(outcome.reason, strings)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .testTag("activation_screen")
    ) {
        // Subtle soft curved background shapes matching Screen 2
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = HorizonBluePalette.SkyMist.copy(alpha = if (isDarkTheme) 0.08f else 0.72f),
                radius = w * 0.42f,
                center = Offset(w * 0.12f, h * 0.04f)
            )
            drawCircle(
                color = HorizonBluePalette.SkyMist.copy(alpha = if (isDarkTheme) 0.06f else 0.55f),
                radius = w * 0.30f,
                center = Offset(w * 0.94f, h * 0.24f)
            )
            val subtleWave = Path().apply {
                moveTo(0f, h * 0.16f)
                cubicTo(w * 0.28f, h * 0.22f, w * 0.65f, h * 0.10f, w, h * 0.19f)
                lineTo(w, 0f)
                lineTo(0f, 0f)
                close()
            }
            drawPath(
                path = subtleWave,
                color = HorizonBluePalette.SkySoft.copy(alpha = if (isDarkTheme) 0.05f else 0.14f)
            )
        }

        // Bottom layered blue corner waves
        HorizonBottomCornerWaves(
            height = 78.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isCompact = maxWidth < 560.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isCompact) 20.dp else 32.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Row: Circular Back button (left) + Lock Aimed Code (right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cardBg,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, dividerColor),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("activation_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.licenseBackToOptionsButton,
                                tint = HorizonBluePalette.RoyalBlueMid,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = HorizonBluePalette.RoyalBlueMid,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Aimed Code",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Centered Squircle Icon inside Concentric Rings + Title + Subtitle
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizonGraduationSquircleIcon(
                        iconSize = if (isCompact) 96.dp else 108.dp,
                        showConcentricRings = true
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = strings.appName,
                        fontSize = if (isCompact) 36.sp else 40.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = (-0.6).sp
                    )
                    Text(
                        text = secureAccessSubtitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = mutedColor,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Main Activation Form Container (Developer Card + Field + Verify + ou + Quick Access)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Preserved Developer Info Card matching Screen 2
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, dividerColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = HorizonBluePalette.RoyalBlueMid,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = splitLabelValueAnnotated(strings.licenseDeveloperLabel, mutedColor, titleColor),
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            HorizontalDivider(
                                color = dividerColor,
                                modifier = Modifier.padding(start = 32.dp)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .testTag("call_developer_button")
                                    .clickable {
                                        val dialIntent = Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.parse("tel:${AimedCodeConstants.DEVELOPER_PHONE}")
                                        )
                                        runCatching { context.startActivity(dialIntent) }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = strings.licenseCallDeveloperButton,
                                    tint = HorizonBluePalette.RoyalBlueMid,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = splitLabelValueAnnotated(strings.licenseDeveloperPhoneLabel, mutedColor, titleColor),
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Activation Code Section (label + soft pill input + verify pill)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = HorizonBluePalette.RoyalBlueMid,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = strings.licenseCodeInputLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mutedColor
                            )
                        }

                        ActivationCodePillField(
                            value = activationCodeInput,
                            placeholder = codePlaceholder,
                            errorMessage = activationErrorMessage,
                            isDarkTheme = isDarkTheme,
                            onValueChange = {
                                activationCodeInput = it
                                if (activationErrorMessage != null) activationErrorMessage = null
                            },
                            onSubmit = submitCode
                        )
                    }

                    // Verify button (always vibrant royal-blue gradient matching mockup)
                    HorizonPrimaryBluePillButton(
                        text = verifyButtonText,
                        onClick = submitCode,
                        enabled = true,
                        solidArrowCircle = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_activation_code_button")
                    )

                    // Minimal "ou" divider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = dividerColor)
                        Text(
                            text = orLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = HorizonBluePalette.MutedLabel
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = dividerColor)
                    }

                    // Outlined Quick Access Pill Button (white fill matching mockup)
                    OutlinedButton(
                        onClick = onQuickAccess,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDarkTheme) cardBg else Color.White
                        ),
                        border = BorderStroke(1.6.dp, HorizonBluePalette.RoyalBlueMid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("quick_access_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                HorizonBoltIcon(
                                    tint = HorizonBluePalette.RoyalBlueMid,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = quickAccessLabel,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HorizonBluePalette.RoyalBlueMid
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = HorizonBluePalette.RoyalBlueMid,
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.CenterEnd)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(78.dp))
            }
        }
    }
}

@Composable
private fun ActivationCodePillField(
    value: String,
    placeholder: String,
    errorMessage: String?,
    isDarkTheme: Boolean,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val strings = LocalHorizonStrings.current
    val pillBg = if (isDarkTheme) Color(0xFF1B2B4B) else HorizonBluePalette.InputPillBg
    val textColor = if (isDarkTheme) Color.White else HorizonBluePalette.DeepNavy
    val hintColor = if (isDarkTheme) Color(0xFF94A3B8) else HorizonBluePalette.MutedLabel
    val borderStroke = when {
        errorMessage != null -> BorderStroke(1.2.dp, ErrorRedMid)
        else -> BorderStroke(1.dp, Color.Transparent)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(50),
            color = pillBg,
            border = borderStroke,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (errorMessage != null) ErrorRedDark else HorizonBluePalette.RoyalBlueMid,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = hintColor,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(HorizonBluePalette.RoyalBlueMid),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activation_code_input")
                    )
                }
                if (value.isNotEmpty()) {
                    IconButton(
                        onClick = { onValueChange("") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeDesc,
                            tint = hintColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(12.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = errorMessage != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            errorMessage?.let { errMsg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ErrorRedBgSoft,
                    border = BorderStroke(1.dp, ErrorRedMid.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activation_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = ErrorRedDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ErrorRedDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AimedCodeLicenseRenewDialog(
    onSubmitActivationCode: (String) -> ActivationOutcome,
    onDismiss: () -> Unit
) {
    val strings = LocalHorizonStrings.current
    val isDarkTheme = MaterialTheme.colorScheme.background.red < 0.2f
    var codeInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val submit: () -> Unit = {
        val trimmed = codeInput.trim()
        if (trimmed.isNotEmpty()) {
            when (val outcome = onSubmitActivationCode(trimmed)) {
                is ActivationOutcome.Success -> {
                    errorMessage = null
                    onDismiss()
                }
                is ActivationOutcome.Failure -> {
                    errorMessage = mapFailureReasonToMessage(outcome.reason, strings)
                }
            }
        }
    }

    ResponsiveModalDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(HorizonBluePalette.RoyalBlueMid.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = HorizonBluePalette.RoyalBlueMid,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = strings.licenseCodeSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeDesc)
                }
            }

            ActivationCodePillField(
                value = codeInput,
                placeholder = strings.licenseCodeInputPlaceholder,
                errorMessage = errorMessage,
                isDarkTheme = isDarkTheme,
                onValueChange = {
                    codeInput = it
                    if (errorMessage != null) errorMessage = null
                },
                onSubmit = submit
            )

            HorizonPrimaryBluePillButton(
                text = strings.validateButton,
                onClick = submit,
                enabled = codeInput.isNotBlank()
            )
        }
    }
}

fun mapFailureReasonToMessage(reason: LicenseFailureReason, strings: HorizonStrings): String =
    when (reason) {
        LicenseFailureReason.MISSING_LICENSE -> strings.licenseNotActivatedBody
        LicenseFailureReason.INVALID_FORMAT -> strings.licenseErrorInvalidFormat
        LicenseFailureReason.UNSUPPORTED_PROTOCOL -> strings.licenseErrorUnsupportedProtocol
        LicenseFailureReason.INVALID_SIGNATURE -> strings.licenseErrorInvalidSignature
        LicenseFailureReason.PACKAGE_MISMATCH -> strings.licenseErrorPackageMismatch
        LicenseFailureReason.DEVICE_MISMATCH -> strings.licenseErrorDeviceMismatch
        LicenseFailureReason.KEYSTORE_POSSESSION_FAILED -> strings.licenseErrorKeystoreFailed
        LicenseFailureReason.EXPIRED -> strings.licenseErrorExpired
        LicenseFailureReason.CLOCK_TAMPERED -> strings.licenseErrorClockTampered
        LicenseFailureReason.INVALID_ACTIVATION_CODE -> strings.licenseErrorInvalidCode
    }

private fun splitLabelValueAnnotated(
    raw: String,
    labelColor: Color,
    valueColor: Color
) = buildAnnotatedString {
    val idx = raw.indexOf(':')
    if (idx in 1 until raw.lastIndex) {
        withStyle(SpanStyle(color = labelColor, fontWeight = FontWeight.Medium)) {
            append(raw.substring(0, idx + 1))
        }
        withStyle(SpanStyle(color = valueColor, fontWeight = FontWeight.ExtraBold)) {
            append(raw.substring(idx + 1))
        }
    } else {
        withStyle(SpanStyle(color = valueColor, fontWeight = FontWeight.Bold)) {
            append(raw)
        }
    }
}
