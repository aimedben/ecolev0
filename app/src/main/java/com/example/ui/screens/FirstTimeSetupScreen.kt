package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DualDbUploadInspection
import com.example.security.AdminPinHasher
import com.example.ui.components.HorizonBluePalette
import com.example.ui.components.HorizonBottomCornerWaves
import com.example.ui.components.HorizonGoldenSwoosh
import com.example.ui.components.HorizonPrimaryBluePillButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstTimeSetupScreen(
    initialSchoolName: String,
    initialDirectorName: String,
    initialLanguage: String,
    uploadInspection: DualDbUploadInspection,
    onInspectPickedFiles: (List<Uri>) -> Unit,
    onClearUploadedFiles: () -> Unit,
    onCompleteSetup: (schoolName: String, directorName: String, adminPin: String, language: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var schoolName by rememberSaveable { mutableStateOf(initialSchoolName) }
    var directorName by rememberSaveable { mutableStateOf(initialDirectorName) }
    var adminPin by rememberSaveable { mutableStateOf("") }
    var showPin by rememberSaveable { mutableStateOf(false) }
    var setupLang by rememberSaveable {
        mutableStateOf(
            when (initialLanguage.uppercase()) {
                "AR" -> "AR"
                "EN" -> "EN"
                else -> "FR"
            }
        )
    }
    var showCsvGuide by rememberSaveable { mutableStateOf(true) }
    var formError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val copy = remember(setupLang) { setupCopyFor(setupLang) }
    val layoutDir = if (setupLang == "AR") LayoutDirection.Rtl else LayoutDirection.Ltr

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onInspectPickedFiles(uris)
        }
    }

    val csvTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    val content = if (setupLang == "AR") {
                        "\uFEFFرقم التعريف;اللقب;الاسم;السنة;القسم;الجنس;نظام التمدرس;هاتف الولي;اسم الولي\n"
                    } else {
                        "\uFEFFreference_id;nom;prenom;niveau;classe;sexe;regime;telephone_parent;nom_parent\n"
                    }
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val submitSetup: () -> Unit = {
        val cleanSchool = schoolName.trim()
        val cleanDirector = directorName.trim()
        val cleanPin = AdminPinHasher.normalizePin(adminPin)
        when {
            cleanSchool.isEmpty() -> formError = copy.errSchoolRequired
            cleanDirector.isEmpty() -> formError = copy.errDirectorRequired
            cleanPin.isNotEmpty() && !AdminPinHasher.isValidNewPin(cleanPin) -> formError = copy.errPinTooShort
            else -> {
                formError = null
                isSaving = true
                onCompleteSetup(cleanSchool, cleanDirector, cleanPin, setupLang)
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFEEF4FF), Color(0xFFF8FAFF), Color.White)
                    )
                )
                .testTag("first_time_setup_screen")
        ) {
            // Very soft faded school backdrop across top area matching the airy mockup look
            Image(
                painter = painterResource(id = R.drawable.img_ecole_accueil_1796324527153),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .align(Alignment.TopCenter)
                    .alpha(0.18f)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.25f),
                            0.65f to Color(0xFFF4F8FF).copy(alpha = 0.85f),
                            1f to Color(0xFFF8FAFF)
                        )
                    )
            )

            // Top-left sweeping sky-blue ribbons matching mockup
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .align(Alignment.TopCenter)
            ) {
                val w = size.width
                val h = size.height
                val outer = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.62f, 0f)
                    cubicTo(w * 0.42f, h * 0.34f, w * 0.16f, h * 0.42f, 0f, h * 0.82f)
                    close()
                }
                drawPath(
                    path = outer,
                    brush = Brush.verticalGradient(
                        listOf(
                            HorizonBluePalette.SkySoft.copy(alpha = 0.68f),
                            HorizonBluePalette.RoyalBlueBright.copy(alpha = 0.42f)
                        )
                    )
                )
                val inner = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.38f, 0f)
                    cubicTo(w * 0.22f, h * 0.28f, w * 0.08f, h * 0.38f, 0f, h * 0.62f)
                    close()
                }
                drawPath(
                    path = inner,
                    color = HorizonBluePalette.RoyalBlueBright.copy(alpha = 0.72f)
                )
            }

            // Bottom royal-blue waves framing tagline
            HorizonBottomCornerWaves(
                height = 76.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Circular Royal-Blue Brand Badge with concentric rings
                SetupCircularBrandEmblem()

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = schoolName.ifBlank { copy.defaultSchoolTitle },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = HorizonBluePalette.DeepNavy,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    letterSpacing = (-0.5).sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Vibrant Blue Pill Badge ("Première configuration")
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(HorizonBluePalette.RoyalBlueBright, HorizonBluePalette.RoyalBlueMid)
                                ),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = copy.badgeTitle,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                Text(
                    text = copy.heroTagline,
                    color = HorizonBluePalette.DeepNavy.copy(alpha = 0.85f),
                    fontSize = 12.5.sp,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(5.dp))
                HorizonGoldenSwoosh(
                    modifier = Modifier
                        .width(106.dp)
                        .height(6.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Main Elevated White Card with overlapping circular Director + Crown Avatar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color.White,
                        shadowElevation = 10.dp,
                        border = BorderStroke(1.dp, Color(0xFFE3ECFA)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 46.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 18.dp, top = 56.dp, bottom = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Two-tone heading matching mockup ("Espace Directeur")
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = HorizonBluePalette.DeepNavy, fontWeight = FontWeight.ExtraBold)) {
                                        append(copy.cardTitleStart)
                                    }
                                    withStyle(SpanStyle(color = HorizonBluePalette.RoyalBlueMid, fontWeight = FontWeight.ExtraBold)) {
                                        append(copy.cardTitleAccent)
                                    }
                                },
                                fontSize = 24.sp,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = copy.cardSubtitle,
                                color = HorizonBluePalette.SlateSubtitle,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )

                            // Compact language selector pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("FR" to "FR", "EN" to "EN", "AR" to "العربية").forEach { (code, label) ->
                                    val selected = setupLang == code
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) HorizonBluePalette.RoyalBlueMid else HorizonBluePalette.InputPillBg,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(50))
                                            .testTag("setup_lang_${code.lowercase()}_button")
                                            .clickable { setupLang = code }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                color = if (selected) Color.White else HorizonBluePalette.DeepNavy,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Pill Inputs (School Name, Director Name, Optional Admin Code)
                            SetupPillTextField(
                                value = schoolName,
                                onValueChange = {
                                    schoolName = it
                                    if (formError != null) formError = null
                                },
                                placeholder = copy.schoolPlaceholder,
                                leadingIcon = Icons.Rounded.School,
                                testTag = "setup_school_name_input"
                            )

                            SetupPillTextField(
                                value = directorName,
                                onValueChange = {
                                    directorName = it
                                    if (formError != null) formError = null
                                },
                                placeholder = copy.directorPlaceholder,
                                leadingIcon = Icons.Rounded.Person,
                                testTag = "setup_director_name_input"
                            )

                            SetupPillTextField(
                                value = adminPin,
                                onValueChange = {
                                    adminPin = it
                                    if (formError != null) formError = null
                                },
                                placeholder = copy.pinPlaceholder,
                                leadingIcon = Icons.Rounded.Lock,
                                isPassword = true,
                                showPassword = showPin,
                                onTogglePassword = { showPin = !showPin },
                                keyboardType = KeyboardType.NumberPassword,
                                testTag = "setup_admin_pin_input"
                            )

                            // Student File Upload & Supported Formats + CSV Columns Guide
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFFF3F7FF),
                                border = BorderStroke(1.dp, Color(0xFFD6E5FD)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = copy.uploadTitle,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = HorizonBluePalette.DeepNavy,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = copy.optionalBadge,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = HorizonBluePalette.RoyalBlueMid,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(HorizonBluePalette.SkyMist)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }

                                    // Supported formats pills
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(".CSV", ".PDF", ".DB", ".JSON", ".EHBACKUP").forEach { fmt ->
                                            Text(
                                                text = fmt,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = HorizonBluePalette.RoyalBlueDeep,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.White)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    // Upload Student File Button
                                    OutlinedButton(
                                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.4.dp, HorizonBluePalette.RoyalBlueMid),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("setup_pick_file_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.FileUpload,
                                            contentDescription = null,
                                            tint = HorizonBluePalette.RoyalBlueMid,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = copy.pickFileButton,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = HorizonBluePalette.RoyalBlueMid,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Live Inspection Preview when user picked a file
                                    if (uploadInspection.hasAnyValidDb) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFFECFDF5),
                                            border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = HorizonBluePalette.GreenCheck,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = uploadInspection.schoolFileName
                                                            ?: uploadInspection.facesFileName
                                                            ?: copy.fileReadyLabel,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = HorizonBluePalette.DeepNavy,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val statsLine = buildString {
                                                        if (uploadInspection.hasSchoolDb) {
                                                            append("${uploadInspection.studentsCount} ${copy.studentsWord} • ${uploadInspection.classesCount} ${copy.classesWord}")
                                                        }
                                                        if (uploadInspection.hasFacesDb) {
                                                            if (isNotEmpty()) append(" • ")
                                                            append("${uploadInspection.parsedFaces?.vectors?.size ?: 0} ${copy.facesWord}")
                                                        }
                                                    }
                                                    Text(
                                                        text = statsLine,
                                                        fontSize = 11.sp,
                                                        color = HorizonBluePalette.GreenCheck,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                IconButton(
                                                    onClick = onClearUploadedFiles,
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = copy.removeFileDesc,
                                                        tint = HorizonBluePalette.SlateSubtitle,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    } else if (uploadInspection.unrecognizedFilesCount > 0 && uploadInspection.diagnostics.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFFFEF2F2),
                                            border = BorderStroke(1.dp, Color(0xFFFECACA)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Warning,
                                                    contentDescription = null,
                                                    tint = HorizonBluePalette.RedBadge,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = uploadInspection.diagnostics.first(),
                                                    fontSize = 11.sp,
                                                    color = HorizonBluePalette.RedBadge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }

                                    // Expandable CSV Column Names Specification
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .testTag("setup_csv_guide_toggle")
                                            .clickable { showCsvGuide = !showCsvGuide }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = copy.csvGuideToggle,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = HorizonBluePalette.RoyalBlueDeep,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = if (showCsvGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = HorizonBluePalette.RoyalBlueDeep,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = showCsvGuide,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.White)
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CsvGroupRow(
                                                title = copy.csvRequiredTitle,
                                                badgeColor = HorizonBluePalette.RedBadge,
                                                columns = listOf("nom", "prenom", "nom_complet", "reference_id", "اللقب", "الاسم")
                                            )
                                            CsvGroupRow(
                                                title = copy.csvRecommendedTitle,
                                                badgeColor = HorizonBluePalette.RoyalBlueMid,
                                                columns = listOf("classe", "niveau", "matricule", "القسم", "السنة", "رقم التعريف")
                                            )
                                            CsvGroupRow(
                                                title = copy.csvOptionalTitle,
                                                badgeColor = HorizonBluePalette.GreenCheck,
                                                columns = listOf("sexe", "badge_code", "regime", "telephone_parent", "nom_parent", "نظام التمدرس", "هاتف الولي")
                                            )
                                            Text(
                                                text = copy.csvDelimiterNote,
                                                fontSize = 10.5.sp,
                                                color = HorizonBluePalette.SlateSubtitle,
                                                fontWeight = FontWeight.Medium
                                            )

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(HorizonBluePalette.InputPillBg)
                                                    .testTag("setup_download_csv_template_button")
                                                    .clickable {
                                                        val fileName = if (setupLang == "AR") "modele_eleves_ar.csv" else "modele_eleves.csv"
                                                        csvTemplateLauncher.launch(fileName)
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.FileDownload,
                                                    contentDescription = null,
                                                    tint = HorizonBluePalette.RoyalBlueDeep,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = copy.downloadTemplateButton,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = HorizonBluePalette.RoyalBlueDeep
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Form Validation Error Banner
                            AnimatedVisibility(visible = formError != null) {
                                formError?.let { err ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFFEF2F2),
                                        border = BorderStroke(1.dp, Color(0xFFFECACA)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Warning,
                                                contentDescription = null,
                                                tint = HorizonBluePalette.RedBadge,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = err,
                                                color = HorizonBluePalette.RedBadge,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            // Primary CTA button ("Terminer et commencer →")
                            HorizonPrimaryBluePillButton(
                                text = copy.continueButton,
                                onClick = submitSetup,
                                enabled = !isSaving,
                                solidArrowCircle = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_complete_button")
                            )

                            // Bottom hairline "Accès sécurisé" badge matching mockup card footer
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = HorizonBluePalette.DividerLight)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = HorizonBluePalette.RoyalBlueMid,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = copy.secureFooter,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = HorizonBluePalette.SlateSubtitle
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.weight(1f), color = HorizonBluePalette.DividerLight)
                            }
                        }
                    }

                    // Overlapping circular Director + Golden Crown avatar flanked by sleek blue bars
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 24.dp, end = 12.dp, top = 46.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, HorizonBluePalette.RoyalBlueBright)
                                    )
                                )
                        )
                        SetupDirectorCrownAvatar(modifier = Modifier.offset(y = 0.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp, end = 24.dp, top = 46.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(HorizonBluePalette.RoyalBlueBright, Color.Transparent)
                                    )
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = copy.bottomQuote,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    color = HorizonBluePalette.DeepNavy,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(5.dp))
                HorizonGoldenSwoosh(
                    modifier = Modifier
                        .width(108.dp)
                        .height(5.dp)
                )

                Spacer(modifier = Modifier.height(52.dp))
            }
        }
    }
}

@Composable
private fun SetupCircularBrandEmblem() {
    Box(
        modifier = Modifier.size(104.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(
                color = HorizonBluePalette.RoyalBlueBright.copy(alpha = 0.14f),
                radius = size.minDimension * 0.49f,
                center = c
            )
            drawCircle(
                color = Color.White,
                radius = size.minDimension * 0.44f,
                center = c
            )
            drawCircle(
                color = HorizonBluePalette.RoyalBlueBright.copy(alpha = 0.25f),
                radius = size.minDimension * 0.44f,
                center = c,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
        Box(
            modifier = Modifier
                .size(76.dp)
                .shadow(10.dp, CircleShape, ambientColor = HorizonBluePalette.RoyalBlueDeep.copy(alpha = 0.45f))
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF008CFF), Color(0xFF003299))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize(0.68f)) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val diamond = Path().apply {
                    moveTo(cx, h * 0.20f)
                    lineTo(w * 0.92f, h * 0.40f)
                    lineTo(cx, h * 0.60f)
                    lineTo(w * 0.08f, h * 0.40f)
                    close()
                }
                drawPath(diamond, color = Color.White)
                val base = Path().apply {
                    moveTo(w * 0.26f, h * 0.52f)
                    lineTo(w * 0.26f, h * 0.69f)
                    cubicTo(w * 0.34f, h * 0.80f, w * 0.66f, h * 0.80f, w * 0.74f, h * 0.69f)
                    lineTo(w * 0.74f, h * 0.52f)
                    lineTo(cx, h * 0.63f)
                    close()
                }
                drawPath(base, color = Color(0xFFE6EEFF))
                drawLine(
                    color = HorizonBluePalette.GoldStart,
                    start = Offset(w * 0.85f, h * 0.43f),
                    end = Offset(w * 0.85f, h * 0.68f),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = HorizonBluePalette.GoldEnd,
                    radius = w * 0.065f,
                    center = Offset(w * 0.85f, h * 0.71f)
                )
            }
        }
    }
}

@Composable
private fun SetupDirectorCrownAvatar(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(92.dp)
            .shadow(10.dp, CircleShape, ambientColor = HorizonBluePalette.RoyalBlueMid.copy(alpha = 0.28f))
            .clip(CircleShape)
            .background(Color.White)
            .padding(4.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(listOf(Color(0xFFDCEBFF), Color(0xFFF3F8FF)))
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f

            // Navy suit shoulders
            val suit = Path().apply {
                moveTo(w * 0.14f, h)
                cubicTo(w * 0.18f, h * 0.72f, w * 0.34f, h * 0.66f, cx, h * 0.66f)
                cubicTo(w * 0.66f, h * 0.66f, w * 0.82f, h * 0.72f, w * 0.86f, h)
                close()
            }
            drawPath(suit, color = Color(0xFF0A2E72))

            // White shirt V & royal-blue tie
            val shirt = Path().apply {
                moveTo(w * 0.39f, h * 0.66f)
                lineTo(cx, h * 0.96f)
                lineTo(w * 0.61f, h * 0.66f)
                close()
            }
            drawPath(shirt, color = Color.White)
            val tie = Path().apply {
                moveTo(cx, h * 0.70f)
                lineTo(w * 0.53f, h * 0.82f)
                lineTo(cx, h * 0.96f)
                lineTo(w * 0.47f, h * 0.82f)
                close()
            }
            drawPath(tie, color = HorizonBluePalette.RoyalBlueMid)

            // Neck & face
            drawRect(
                color = Color(0xFFF3C3A3),
                topLeft = Offset(cx - w * 0.08f, h * 0.56f),
                size = Size(w * 0.16f, h * 0.14f)
            )
            drawOval(
                color = Color(0xFFF9D3B8),
                topLeft = Offset(cx - w * 0.16f, h * 0.28f),
                size = Size(w * 0.32f, h * 0.34f)
            )
            // Hair
            val hair = Path().apply {
                moveTo(cx - w * 0.16f, h * 0.41f)
                cubicTo(cx - w * 0.18f, h * 0.24f, cx + w * 0.18f, h * 0.24f, cx + w * 0.16f, h * 0.41f)
                cubicTo(cx + w * 0.10f, h * 0.32f, cx - w * 0.10f, h * 0.32f, cx - w * 0.16f, h * 0.41f)
                close()
            }
            drawPath(hair, color = Color(0xFF0A2458))

            // Golden crown perched cleanly on top
            val crown = Path().apply {
                moveTo(cx - w * 0.16f, h * 0.25f)
                lineTo(cx - w * 0.18f, h * 0.11f)
                lineTo(cx - w * 0.06f, h * 0.19f)
                lineTo(cx, h * 0.06f)
                lineTo(cx + w * 0.06f, h * 0.19f)
                lineTo(cx + w * 0.18f, h * 0.11f)
                lineTo(cx + w * 0.16f, h * 0.25f)
                close()
            }
            drawPath(
                path = crown,
                brush = Brush.verticalGradient(
                    listOf(HorizonBluePalette.GoldStart, HorizonBluePalette.GoldEnd)
                )
            )
        }
    }
}

@Composable
private fun SetupPillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    testTag: String,
    isPassword: Boolean = false,
    showPassword: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = HorizonBluePalette.InputPillBg,
        border = BorderStroke(1.dp, Color(0xFFDCE7F9)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = if (isPassword) 4.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = HorizonBluePalette.RoyalBlueDeep,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = HorizonBluePalette.MutedLabel,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = HorizonBluePalette.DeepNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    visualTransformation = if (isPassword && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
                    cursorBrush = SolidColor(HorizonBluePalette.RoyalBlueMid),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }
            if (isPassword && onTogglePassword != null) {
                IconButton(
                    onClick = onTogglePassword,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (showPassword) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = HorizonBluePalette.MutedLabel,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CsvGroupRow(
    title: String,
    badgeColor: Color,
    columns: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = HorizonBluePalette.DeepNavy
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            columns.forEach { col ->
                Text(
                    text = col,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HorizonBluePalette.RoyalBlueDeep,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(HorizonBluePalette.InputPillBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private data class SetupScreenCopy(
    val defaultSchoolTitle: String,
    val badgeTitle: String,
    val heroTagline: String,
    val cardTitleStart: String,
    val cardTitleAccent: String,
    val cardSubtitle: String,
    val schoolPlaceholder: String,
    val directorPlaceholder: String,
    val pinPlaceholder: String,
    val uploadTitle: String,
    val optionalBadge: String,
    val pickFileButton: String,
    val fileReadyLabel: String,
    val studentsWord: String,
    val classesWord: String,
    val facesWord: String,
    val removeFileDesc: String,
    val csvGuideToggle: String,
    val csvRequiredTitle: String,
    val csvRecommendedTitle: String,
    val csvOptionalTitle: String,
    val csvDelimiterNote: String,
    val downloadTemplateButton: String,
    val continueButton: String,
    val secureFooter: String,
    val bottomQuote: String,
    val errSchoolRequired: String,
    val errDirectorRequired: String,
    val errPinTooShort: String
)

private fun setupCopyFor(lang: String): SetupScreenCopy = when (lang) {
    "AR" -> SetupScreenCopy(
        defaultSchoolTitle = "المدرسة",
        badgeTitle = "التهيئة الأولى",
        heroTagline = "تنظيم ذكي لبداية موفقة",
        cardTitleStart = "فضاء ",
        cardTitleAccent = "المدير",
        cardSubtitle = "أدخل معلومات المؤسسة وحمّل قائمة التلاميذ",
        schoolPlaceholder = "اسم المؤسسة التعليمية",
        directorPlaceholder = "اسم المدير الكامل",
        pinPlaceholder = "رمز الدخول الإداري (اختياري، 4+ أرقام)",
        uploadTitle = "تحميل ملف التلاميذ",
        optionalBadge = "اختياري",
        pickFileButton = "اختيار ملف (.csv, .pdf, .db...)",
        fileReadyLabel = "الملف جاهز للاستيراد",
        studentsWord = "تلميذ",
        classesWord = "قسم",
        facesWord = "وجه",
        removeFileDesc = "حذف الملف",
        csvGuideToggle = "الأعمدة المدعومة في ملف CSV",
        csvRequiredTitle = "إجبارية (عمود واحد على الأقل)",
        csvRecommendedTitle = "موصى بها",
        csvOptionalTitle = "اختيارية",
        csvDelimiterNote = "الفواصل المدعومة: (;) أو (,) أو Tab • ترميز UTF-8",
        downloadTemplateButton = "تحميل نموذج CSV فارغ",
        continueButton = "حفظ وبدء الاستخدام",
        secureFooter = "إعداد محلي وآمن",
        bottomQuote = "مؤسسة منظمة نحو نجاح التلاميذ",
        errSchoolRequired = "يرجى إدخال اسم المؤسسة",
        errDirectorRequired = "يرجى إدخال اسم المدير",
        errPinTooShort = "يجب أن يتكون الرمز من 4 أحرف/أرقام على الأقل"
    )
    "EN" -> SetupScreenCopy(
        defaultSchoolTitle = "School",
        badgeTitle = "First-Time Setup",
        heroTagline = "Smart setup for a great start",
        cardTitleStart = "Director ",
        cardTitleAccent = "Setup",
        cardSubtitle = "Configure your school and import your student list",
        schoolPlaceholder = "School name",
        directorPlaceholder = "Director full name",
        pinPlaceholder = "Admin PIN (optional, 4+ chars)",
        uploadTitle = "Upload Student Roster",
        optionalBadge = "Optional",
        pickFileButton = "Choose file (.csv, .pdf, .db...)",
        fileReadyLabel = "File ready to import",
        studentsWord = "students",
        classesWord = "classes",
        facesWord = "faces",
        removeFileDesc = "Remove file",
        csvGuideToggle = "Supported CSV column names",
        csvRequiredTitle = "Required (at least one)",
        csvRecommendedTitle = "Recommended",
        csvOptionalTitle = "Optional",
        csvDelimiterNote = "Delimiters: ; (Excel) , or Tab • UTF-8 encoding",
        downloadTemplateButton = "Download blank CSV template",
        continueButton = "Save & Get Started",
        secureFooter = "Local & secure setup",
        bottomQuote = "A well-managed school for thriving students",
        errSchoolRequired = "Please enter the school name",
        errDirectorRequired = "Please enter the director name",
        errPinTooShort = "Admin PIN must be at least 4 characters"
    )
    else -> SetupScreenCopy(
        defaultSchoolTitle = "École Horizon",
        badgeTitle = "Configuration initiale",
        heroTagline = "Bien organiser pour mieux réussir !",
        cardTitleStart = "Espace ",
        cardTitleAccent = "Directeur",
        cardSubtitle = "Configurez votre école et importez vos élèves",
        schoolPlaceholder = "Nom de l'établissement",
        directorPlaceholder = "Nom du directeur",
        pinPlaceholder = "Code d'accès admin (optionnel, 4+ car.)",
        uploadTitle = "Importer la liste des élèves",
        optionalBadge = "Optionnel",
        pickFileButton = "Choisir un fichier (.csv, .pdf, .db...)",
        fileReadyLabel = "Fichier prêt à importer",
        studentsWord = "élèves",
        classesWord = "classes",
        facesWord = "visages",
        removeFileDesc = "Retirer le fichier",
        csvGuideToggle = "Colonnes CSV prises en charge",
        csvRequiredTitle = "Obligatoire (au moins une)",
        csvRecommendedTitle = "Recommandées",
        csvOptionalTitle = "Optionnelles",
        csvDelimiterNote = "Séparateurs : ; (Excel FR), , ou Tab • encodage UTF-8",
        downloadTemplateButton = "Télécharger le modèle CSV",
        continueButton = "Enregistrer et commencer",
        secureFooter = "Configuration locale & sécurisée",
        bottomQuote = "Une gestion fluide pour une école épanouie",
        errSchoolRequired = "Veuillez saisir le nom de l'établissement",
        errDirectorRequired = "Veuillez saisir le nom du directeur",
        errPinTooShort = "Le code d'accès doit contenir au moins 4 caractères"
    )
}
