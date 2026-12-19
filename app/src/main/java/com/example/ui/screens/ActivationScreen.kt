package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.camera.BiometricCameraController
import com.example.camera.BoundCameraHandles
import com.example.licensing.ActivationOutcome
import com.example.licensing.AimedCodeConstants
import com.example.licensing.LicenseFailureReason
import com.example.licensing.LicenseStatus
import com.example.licensing.QrCodeGenerator
import com.example.metrics.PerformanceMetricsTracker
import com.example.ui.components.ActivationCalculator
import com.example.ui.i18n.HorizonStrings
import com.example.ui.i18n.LocalHorizonStrings
import com.example.ui.theme.CyanFrame
import com.example.ui.theme.ErrorRedBgSoft
import com.example.ui.theme.ErrorRedDark
import com.example.ui.theme.ErrorRedMid
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.ResponsiveModalDialog
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextPrimaryNavy
import com.example.ui.theme.TextSecondarySlate
import com.example.vision.FaceRecognitionEngine
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ActivationScreen(
    licenseStatus: LicenseStatus,
    currentLanguage: String,
    faceEngine: FaceRecognitionEngine,
    metricsTracker: PerformanceMetricsTracker,
    onSelectLanguage: (String) -> Unit,
    onBuildActivationRequestQrJson: () -> String,
    onSubmitScannedLicenseQr: (String) -> ActivationOutcome,
    onSubmitActivationCode: (String) -> ActivationOutcome = {
        ActivationOutcome.Failure(LicenseFailureReason.INVALID_ACTIVATION_CODE)
    },
    modifier: Modifier = Modifier
) {
    val strings = LocalHorizonStrings.current
    val context = LocalContext.current
    val isDarkTheme = MaterialTheme.colorScheme.background.red < 0.2f

    var showRequestQrStep by remember { mutableStateOf(false) }
    var showScannerDialog by remember { mutableStateOf(false) }
    var requestQrJson by remember { mutableStateOf<String?>(null) }
    var activationErrorMessage by remember { mutableStateOf<String?>(null) }
    var showCodeActivationSection by rememberSaveable { mutableStateOf(false) }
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

    val requestQrBitmap = remember(requestQrJson) {
        requestQrJson?.let { QrCodeGenerator.generateImageBitmap(it, sizePx = 760) }
    }

    val titleColor = if (isDarkTheme) MaterialTheme.colorScheme.onBackground else TextPrimaryNavy
    val subtitleColor = if (isDarkTheme) MaterialTheme.colorScheme.onSurfaceVariant else TextSecondarySlate
    val cardBg = if (isDarkTheme) MaterialTheme.colorScheme.surface else Color.White
    val cardBorder = if (isDarkTheme) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f) else SubtleBorder

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (isDarkTheme) {
                        listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface)
                    } else {
                        listOf(Color(0xFFFFFCF8), Color(0xFFFFF2E6))
                    }
                )
            )
            .testTag("activation_screen")
    ) {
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
                    .padding(horizontal = if (isCompact) 18.dp else 32.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Row: Brand badge + Language switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant else SoftLavender,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = PrimaryViolet,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AIMED CODE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = PrimaryViolet
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf("FR", "EN", "AR").forEach { code ->
                                    val selected = currentLanguage.equals(code, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (selected) PrimaryViolet else Color.Transparent)
                                            .testTag("activation_lang_${code.lowercase()}_button")
                                            .clickable { onSelectLanguage(code) }
                                            .padding(horizontal = 11.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = code,
                                            color = if (selected) Color.White else titleColor,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Welcome Header with App Launcher Icon
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val squircle = RoundedCornerShape(26.dp)
                    Surface(
                        shape = squircle,
                        shadowElevation = 12.dp,
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .size(86.dp)
                            .shadow(12.dp, squircle, ambientColor = PrimaryViolet, spotColor = PrimaryViolet)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_background),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = strings.appName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scale(1.22f)
                            )
                        }
                    }

                    Text(
                        text = String.format(
                            strings.licenseWelcomeTitleFmt,
                            strings.appName.uppercase(Locale.getDefault())
                        ),
                        style = if (isCompact) {
                            MaterialTheme.typography.headlineSmall
                        } else {
                            MaterialTheme.typography.headlineMedium
                        },
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = strings.licenseWelcomePrompt,
                        style = MaterialTheme.typography.bodyLarge,
                        color = subtitleColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 480.dp)
                    )
                }

                // Main Activation Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                ) {
                    AnimatedContent(
                        targetState = showRequestQrStep,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "activationStepContent"
                    ) { isShowingQr ->
                        if (!isShowingQr) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(if (isCompact) 18.dp else 24.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(PrimaryViolet.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = PrimaryViolet
                                        )
                                    }
                                    Text(
                                        text = strings.licenseActivationHeading,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PrimaryViolet
                                    )
                                }

                                Text(
                                    text = strings.licenseNotActivatedBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = titleColor,
                                    lineHeight = 22.sp
                                )

                                // Error banner if license validation failed or expired
                                activationErrorMessage?.let { errMsg ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ErrorRedBgSoft,
                                        border = BorderStroke(1.dp, ErrorRedMid.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("activation_error_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Warning,
                                                contentDescription = null,
                                                tint = ErrorRedDark
                                            )
                                            Text(
                                                text = errMsg,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ErrorRedDark,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // Developer contact box
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isDarkTheme) {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    } else {
                                        SoftLavender.copy(alpha = 0.65f)
                                    },
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = PrimaryViolet,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = strings.licenseDeveloperLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = titleColor
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Phone,
                                                contentDescription = null,
                                                tint = PrimaryViolet,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = strings.licenseDeveloperPhoneLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = titleColor
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                val submitActivationCode: (String) -> Unit = { candidate ->
                                    when (val outcome = onSubmitActivationCode(candidate)) {
                                        is ActivationOutcome.Success -> {
                                            activationErrorMessage = null
                                        }
                                        is ActivationOutcome.Failure -> {
                                            activationErrorMessage = mapFailureReasonToMessage(outcome.reason, strings)
                                        }
                                    }
                                }

                                // Activation by Code collapsible dropdown section
                                val codeArrowRotation by animateFloatAsState(
                                    targetValue = if (showCodeActivationSection) 180f else 0f,
                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
                                    label = "codeDropdownArrow"
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isDarkTheme) {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    } else {
                                        SoftLavender.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = if (showCodeActivationSection) 1.5.dp else 1.dp,
                                        color = if (showCodeActivationSection) PrimaryViolet.copy(alpha = 0.65f) else cardBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .testTag("toggle_activation_code_section_button")
                                                .clickable { showCodeActivationSection = !showCodeActivationSection }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(PrimaryViolet.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Key,
                                                        contentDescription = null,
                                                        tint = PrimaryViolet,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = strings.licenseCodeSectionTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = titleColor
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(PrimaryViolet.copy(alpha = 0.12f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ExpandMore,
                                                    contentDescription = strings.licenseCodeSectionTitle,
                                                    tint = PrimaryViolet,
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .rotate(codeArrowRotation)
                                                )
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = showCodeActivationSection,
                                            enter = expandVertically(
                                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)
                                            ) + fadeIn(),
                                            exit = shrinkVertically(
                                                animationSpec = spring(dampingRatio = 0.9f, stiffness = 400f)
                                            ) + fadeOut()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                HorizontalDivider(color = cardBorder.copy(alpha = 0.7f))

                                                ActivationCalculator(
                                                    expression = activationCodeInput,
                                                    onExpressionChange = { activationCodeInput = it },
                                                    errorMessage = activationErrorMessage,
                                                    onClearError = { activationErrorMessage = null },
                                                    onSubmitResult = submitActivationCode
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HorizontalDivider(modifier = Modifier.weight(1f), color = cardBorder)
                                    Text(
                                        text = strings.licenseOrQrDivider,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = subtitleColor
                                    )
                                    HorizontalDivider(modifier = Modifier.weight(1f), color = cardBorder)
                                }

                                // Action Buttons
                                OutlinedButton(
                                    onClick = {
                                        val dialIntent = Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.parse("tel:${AimedCodeConstants.DEVELOPER_PHONE}")
                                        )
                                        runCatching { context.startActivity(dialIntent) }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.5.dp, PrimaryViolet),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("call_developer_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = null,
                                        tint = PrimaryViolet,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.licenseCallDeveloperButton,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryViolet
                                    )
                                }

                                Button(
                                    onClick = {
                                        activationErrorMessage = null
                                        requestQrJson = onBuildActivationRequestQrJson()
                                        showRequestQrStep = true
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .testTag("activate_with_qr_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 54.dp)
                                            .background(
                                                brush = Brush.horizontalGradient(listOf(PrimaryViolet, PrimaryBlue)),
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.QrCode2,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = strings.licenseActivateQrButton,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // Activation Request QR step + Scan signed license QR button
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(if (isCompact) 18.dp else 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { showRequestQrStep = false },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("activation_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = strings.licenseBackToOptionsButton,
                                            tint = PrimaryViolet
                                        )
                                    }
                                    Text(
                                        text = strings.licenseActivateQrButton,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = titleColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Text(
                                    text = strings.licenseShowRequestHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = subtitleColor,
                                    textAlign = TextAlign.Center
                                )

                                // Large crisp Activation Request QR code on bright white pad
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.5.dp, PrimaryViolet.copy(alpha = 0.35f)),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .size(if (isCompact) 248.dp else 280.dp)
                                        .testTag("activation_request_qr_image")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val bmp = requestQrBitmap
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = strings.licenseActivateQrButton,
                                                filterQuality = FilterQuality.None,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            CircularProgressIndicator(color = PrimaryViolet)
                                        }
                                    }
                                }

                                activationErrorMessage?.let { errMsg ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ErrorRedBgSoft,
                                        border = BorderStroke(1.dp, ErrorRedMid.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("activation_qr_error_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Warning,
                                                contentDescription = null,
                                                tint = ErrorRedDark
                                            )
                                            Text(
                                                text = errMsg,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ErrorRedDark,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        activationErrorMessage = null
                                        showScannerDialog = true
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .testTag("scan_license_qr_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCodeScanner,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = strings.licenseScanLicenseQrButton,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val dialIntent = Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.parse("tel:${AimedCodeConstants.DEVELOPER_PHONE}")
                                        )
                                        runCatching { context.startActivity(dialIntent) }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = null,
                                        tint = PrimaryViolet,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${strings.licenseCallDeveloperButton} (${AimedCodeConstants.DEVELOPER_PHONE})",
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrimaryViolet
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScannerDialog) {
        AimedCodeLicenseQrScannerDialog(
            faceEngine = faceEngine,
            metricsTracker = metricsTracker,
            onQrPayloadScanned = { rawQr ->
                when (val outcome = onSubmitScannedLicenseQr(rawQr)) {
                    is ActivationOutcome.Success -> {
                        activationErrorMessage = null
                        showScannerDialog = false
                        null
                    }
                    is ActivationOutcome.Failure -> {
                        val msg = mapFailureReasonToMessage(outcome.reason, strings)
                        activationErrorMessage = msg
                        msg
                    }
                }
            },
            onDismiss = { showScannerDialog = false }
        )
    }
}

@Composable
fun AimedCodeLicenseQrScannerDialog(
    faceEngine: FaceRecognitionEngine,
    metricsTracker: PerformanceMetricsTracker,
    onQrPayloadScanned: (String) -> String?,
    onDismiss: () -> Unit
) {
    val strings = LocalHorizonStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnQrScanned by rememberUpdatedState(onQrPayloadScanned)

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var boundHandles by remember { mutableStateOf<BoundCameraHandles?>(null) }

    val qrExecutor = remember {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "aimed-code-license-qr").apply { isDaemon = true }
        }
    }
    DisposableEffect(Unit) {
        onDispose { qrExecutor.shutdown() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    ResponsiveModalDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCodeScanner,
                        contentDescription = null,
                        tint = PrimaryViolet
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.licenseScannerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = strings.qrScannerFlipCameraDesc,
                            tint = PrimaryViolet
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeDesc)
                    }
                }
            }

            Text(
                text = strings.licenseScannerSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFFDF9), SoftLavender)))
                    .border(1.dp, SubtleBorder, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    !hasPermission -> {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                tint = PrimaryViolet,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = strings.cameraPermissionRequiredCheckIn,
                                color = TextPrimaryNavy,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                            ) {
                                Text(strings.authorizeCameraButton)
                            }
                        }
                    }

                    cameraError != null -> {
                        Text(
                            text = cameraError.orEmpty(),
                            color = TextPrimaryNavy,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp)
                        )
                    }

                    else -> {
                        val previewView = remember {
                            PreviewView(context).apply {
                                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                        }

                        DisposableEffect(hasPermission, useFrontCamera) {
                            var disposed = false
                            val isBusy = AtomicBoolean(false)
                            val activatedOnce = AtomicBoolean(false)
                            var lastInvalidRaw = ""
                            var lastInvalidAtMs = 0L

                            val qrAnalyzer = ImageAnalysis.Analyzer { imageProxy ->
                                if (disposed || activatedOnce.get()) {
                                    imageProxy.close()
                                    return@Analyzer
                                }
                                if (!isBusy.compareAndSet(false, true)) {
                                    imageProxy.close()
                                    return@Analyzer
                                }

                                try {
                                    val firstRaw = faceEngine.decodeBarcode(imageProxy)
                                        ?.trim()
                                        ?.takeIf { it.isNotEmpty() }
                                    if (firstRaw != null && !disposed && !activatedOnce.get()) {
                                        val now = System.currentTimeMillis()
                                        if (!(firstRaw == lastInvalidRaw && now - lastInvalidAtMs < 1500L)) {
                                            val err = latestOnQrScanned(firstRaw)
                                            if (err == null) {
                                                activatedOnce.set(true)
                                                validationError = null
                                            } else {
                                                lastInvalidRaw = firstRaw
                                                lastInvalidAtMs = now
                                                validationError = err
                                            }
                                        }
                                    }
                                } finally {
                                    isBusy.set(false)
                                    imageProxy.close()
                                }
                            }

                            BiometricCameraController.bind(
                                context = context,
                                lifecycleOwner = lifecycleOwner,
                                previewView = previewView,
                                executor = qrExecutor,
                                analyzer = qrAnalyzer,
                                preferFrontCamera = useFrontCamera,
                                highResolution = true,
                                metricsTracker = metricsTracker,
                                includeImageCapture = false,
                                isCancelled = { disposed },
                                onBound = { handles ->
                                    if (!disposed) {
                                        boundHandles = handles
                                        cameraError = null
                                    } else {
                                        BiometricCameraController.unbindIfCurrent(handles)
                                    }
                                },
                                onNoCamera = {
                                    if (!disposed) cameraError = strings.noCameraDetected
                                },
                                onError = { err ->
                                    Log.e("LicenseQrScanner", "QR camera bind error", err)
                                    if (!disposed) cameraError = strings.cannotOpenCamera
                                }
                            )

                            onDispose {
                                disposed = true
                                BiometricCameraController.unbindIfCurrent(boundHandles)
                                boundHandles = null
                            }
                        }

                        AndroidView(
                            factory = { previewView },
                            modifier = Modifier.fillMaxSize()
                        )

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val side = size.minDimension * 0.65f
                            val left = (size.width - side) * 0.5f
                            val top = (size.height - side) * 0.5f
                            val right = left + side
                            val bottom = top + side
                            val corner = side * 0.16f
                            val strokeW = 5.dp.toPx()

                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.18f),
                                topLeft = Offset(left, top),
                                size = Size(side, side),
                                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                            drawLine(CyanFrame, Offset(left, top + corner), Offset(left, top), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(left, top), Offset(left + corner, top), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(right - corner, top), Offset(right, top), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(right, top), Offset(right, top + corner), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(left, bottom - corner), Offset(left, bottom), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(left, bottom), Offset(left + corner, bottom), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(right - corner, bottom), Offset(right, bottom), strokeW, StrokeCap.Round)
                            drawLine(CyanFrame, Offset(right, bottom - corner), Offset(right, bottom), strokeW, StrokeCap.Round)
                        }
                    }
                }
            }

            validationError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRedBgSoft,
                    border = BorderStroke(1.dp, ErrorRedMid.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = ErrorRedDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelMedium,
                            color = ErrorRedDark,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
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
