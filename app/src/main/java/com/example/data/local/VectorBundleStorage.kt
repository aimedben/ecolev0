package com.example.data.local

import android.content.Context
import com.example.data.local.entity.StudentEntity
import com.example.vision.FaceRecognitionEngine
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale

@Serializable
data class ExportedClassRecord(
    val name: String,
    val level: String = "",
    val teacherName: String = "",
    val colorHex: Long = 0xFF3B82F6L
)

@Serializable
data class ExportedStudentWithVectorRecord(
    val studentUid: String,
    val studentId: Int = 0,
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val className: String = "",
    val gender: String = "F",
    val isActive: Boolean = true,
    val avatarColorHex: Long = 0xFF5E4CE6L,
    val badgeCode: String = "",
    val biometricConsent: Boolean = true,
    val createdAt: Long = 0L,
    val modelVersion: String = FaceRecognitionEngine.MODEL_VERSION,
    val embeddingDimension: Int = 0,
    val vector: List<Float>? = null,
    val faceEnrolledAt: Long? = null
)

@Serializable
data class UnifiedStudentsWithFacesBundle(
    val format: String = VectorBundleStorage.UNIFIED_BUNDLE_FORMAT,
    val schemaVersion: Int = 2,
    val modelVersion: String = FaceRecognitionEngine.MODEL_VERSION,
    val embeddingDimension: Int = FaceRecognitionEngine.EMBEDDING_DIMENSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val classes: List<ExportedClassRecord> = emptyList(),
    val students: List<ExportedStudentWithVectorRecord>
)

@Serializable
data class ExportedVectorRecord(
    val referenceId: String,
    val studentId: Int = 0,
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val className: String = "",
    val badgeCode: String = "",
    val biometricConsent: Boolean = true,
    val modelVersion: String = FaceRecognitionEngine.MODEL_VERSION,
    val embeddingDimension: Int = FaceRecognitionEngine.EMBEDDING_DIMENSION,
    val vector: List<Float>,
    val faceEnrolledAt: Long? = null
)

@Serializable
data class VectorBundleFile(
    val format: String = VectorBundleStorage.BUNDLE_FORMAT,
    val schemaVersion: Int = 1,
    val modelVersion: String = FaceRecognitionEngine.MODEL_VERSION,
    val embeddingDimension: Int = FaceRecognitionEngine.EMBEDDING_DIMENSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val vectors: List<ExportedVectorRecord>
)

@Serializable
data class StoredPrivateStudentVector(
    val referenceId: String,
    val fullName: String,
    val className: String,
    val modelVersion: String,
    val embeddingDimension: Int,
    val encryptedFaceEmbedding: String,
    val faceEnrolledAt: Long
)

/**
 * Manages portable JSON bundles (students + captured face vectors keyed by 16-digit Reference ID)
 * as well as an encrypted on-device per-student directory (`filesDir/face_vectors/<refId>.ehvec`)
 * so imported students are immediately captured and ready to check in across devices or reinstalls.
 */
object VectorBundleStorage {
    const val BUNDLE_FORMAT = "ECOLE_HORIZON_VECTORS_V1"
    const val UNIFIED_BUNDLE_FORMAT = "ECOLE_HORIZON_STUDENTS_FACES_V1"
    const val VECTOR_STORE_DIR = "face_vectors"

    private val CLASS_FALLBACK_PALETTE = longArrayOf(
        0xFF3B82F6L,
        0xFF22C55EL,
        0xFF06B6D4L,
        0xFFF59E0BL,
        0xFF8B5CF6L
    )

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeStudentsWithVectorsJson(
        classes: List<com.example.data.local.entity.SchoolClassEntity>,
        students: List<StudentEntity>,
        decryptVector: (String) -> FloatArray?
    ): String {
        val exportedClasses = classes.map { cls ->
            ExportedClassRecord(
                name = cls.name,
                level = cls.level,
                teacherName = cls.teacherName,
                colorHex = cls.colorHex
            )
        }
        val exportedStudents = students.map { stu ->
            val enc = stu.encryptedFaceEmbedding?.takeIf { it.isNotBlank() }
            val floats = enc?.let { decryptVector(it) }?.takeIf {
                it.size == FaceRecognitionEngine.EMBEDDING_DIMENSION && it.all { v -> v.isFinite() }
            }
            ExportedStudentWithVectorRecord(
                studentUid = stu.referenceId,
                studentId = stu.id,
                firstName = stu.resolvedFirstName,
                lastName = stu.resolvedLastName,
                fullName = stu.displayFullName,
                className = stu.className,
                gender = stu.gender,
                isActive = stu.isActive,
                avatarColorHex = stu.avatarColorHex,
                badgeCode = stu.badgeCode,
                biometricConsent = stu.biometricConsent,
                createdAt = stu.createdAt,
                modelVersion = stu.embeddingModelVersion ?: FaceRecognitionEngine.MODEL_VERSION,
                embeddingDimension = floats?.size ?: 0,
                vector = floats?.toList(),
                faceEnrolledAt = if (floats != null) (stu.faceEnrolledAt ?: System.currentTimeMillis()) else null
            )
        }
        return json.encodeToString(
            UnifiedStudentsWithFacesBundle(
                classes = exportedClasses,
                students = exportedStudents
            )
        )
    }

    fun encodeStudentsToVectorJson(
        students: List<StudentEntity>,
        decryptVector: (String) -> FloatArray?
    ): String {
        val records = students.mapNotNull { stu ->
            val enc = stu.encryptedFaceEmbedding?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val floats = decryptVector(enc) ?: return@mapNotNull null
            if (floats.isEmpty()) return@mapNotNull null
            ExportedVectorRecord(
                referenceId = stu.referenceId,
                studentId = stu.id,
                firstName = stu.resolvedFirstName,
                lastName = stu.resolvedLastName,
                fullName = stu.displayFullName,
                className = stu.className,
                badgeCode = stu.badgeCode,
                biometricConsent = stu.biometricConsent,
                modelVersion = stu.embeddingModelVersion ?: FaceRecognitionEngine.MODEL_VERSION,
                embeddingDimension = floats.size,
                vector = floats.toList(),
                faceEnrolledAt = stu.faceEnrolledAt
            )
        }
        return json.encodeToString(VectorBundleFile(vectors = records))
    }

    fun encodeSingleStudentVectorJson(
        student: StudentEntity,
        vector: FloatArray
    ): String {
        val record = ExportedVectorRecord(
            referenceId = student.referenceId,
            studentId = student.id,
            firstName = student.resolvedFirstName,
            lastName = student.resolvedLastName,
            fullName = student.displayFullName,
            className = student.className,
            badgeCode = student.badgeCode,
            biometricConsent = student.biometricConsent,
            modelVersion = student.embeddingModelVersion ?: FaceRecognitionEngine.MODEL_VERSION,
            embeddingDimension = vector.size,
            vector = vector.toList(),
            faceEnrolledAt = student.faceEnrolledAt
        )
        return json.encodeToString(record)
    }

    fun parseUnifiedJsonBundle(rawText: String): Pair<ParsedSchoolDb?, ParsedFacesDb?> {
        val trimmed = rawText.trim()
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return null to null

        if (trimmed.startsWith("{") && trimmed.contains("\"students\"")) {
            val bundle = runCatching {
                json.decodeFromString<UnifiedStudentsWithFacesBundle>(trimmed)
            }.getOrNull()
            if (bundle != null) {
                val classes = ArrayList<com.example.data.local.entity.SchoolClassEntity>(bundle.classes.size)
                val classByName = HashMap<String, com.example.data.local.entity.SchoolClassEntity>()
                bundle.classes.forEachIndexed { idx, cls ->
                    val cleanName = cls.name.trim()
                    if (cleanName.isNotEmpty() && cleanName !in classByName) {
                        val entity = com.example.data.local.entity.SchoolClassEntity(
                            id = idx + 1,
                            name = cleanName,
                            level = cls.level.trim().ifEmpty { cleanName.substringBefore(" ").ifBlank { "1AM" } },
                            teacherName = cls.teacherName.trim(),
                            colorHex = cls.colorHex
                        )
                        classByName[cleanName] = entity
                        classes.add(entity)
                    }
                }

                val parsedStudents = ArrayList<StudentEntity>(bundle.students.size)
                val parsedVectors = ArrayList<DecodedFaceVectorRecord>(bundle.students.size)
                var skipped = 0

                bundle.students.forEachIndexed { idx, rec ->
                    val refId = StudentEntity.normalizeReferenceId(rec.studentUid)
                        .ifBlank { rec.badgeCode.trim().ifBlank { "REF-${idx + 1}" } }
                    val split = StudentEntity.splitFullName(rec.fullName)
                    val first = rec.firstName.trim().ifEmpty { split.first }
                    val last = rec.lastName.trim().ifEmpty { split.second }
                    val full = StudentEntity.composeFullName(first, last, rec.fullName).ifBlank { refId }
                    val clsName = rec.className.trim().ifBlank { "1AM 1" }
                    if (clsName !in classByName) {
                        val autoCls = com.example.data.local.entity.SchoolClassEntity(
                            id = classes.size + 1,
                            name = clsName,
                            level = clsName.substringBefore(" ").ifBlank { "1AM" },
                            teacherName = "",
                            colorHex = CLASS_FALLBACK_PALETTE[classes.size % CLASS_FALLBACK_PALETTE.size]
                        )
                        classByName[clsName] = autoCls
                        classes.add(autoCls)
                    }

                    val rawVec = rec.vector
                    val validVec: FloatArray? = if (rawVec != null && rawVec.isNotEmpty()) {
                        val floats = rawVec.toFloatArray()
                        val modelOk = rec.modelVersion.isBlank() || rec.modelVersion == FaceRecognitionEngine.MODEL_VERSION
                        val dimOk = floats.size == FaceRecognitionEngine.EMBEDDING_DIMENSION && floats.all { it.isFinite() }
                        if (modelOk && dimOk) {
                            floats
                        } else {
                            skipped++
                            null
                        }
                    } else {
                        null
                    }

                    val enrolledAt = if (validVec != null) {
                        rec.faceEnrolledAt ?: System.currentTimeMillis()
                    } else {
                        rec.faceEnrolledAt
                    }

                    parsedStudents.add(
                        StudentEntity(
                            id = if (rec.studentId > 0) rec.studentId else idx + 1,
                            studentUid = refId,
                            firstName = first,
                            lastName = last,
                            fullName = full,
                            className = clsName,
                            gender = if (rec.gender.equals("M", ignoreCase = true)) "M" else "F",
                            isActive = rec.isActive,
                            avatarColorHex = rec.avatarColorHex,
                            badgeCode = rec.badgeCode.trim().ifBlank { refId },
                            biometricConsent = if (validVec != null) true else rec.biometricConsent,
                            createdAt = if (rec.createdAt > 0L) rec.createdAt else System.currentTimeMillis(),
                            faceEnrolledAt = enrolledAt
                        )
                    )

                    if (validVec != null) {
                        parsedVectors.add(
                            DecodedFaceVectorRecord(
                                studentUid = refId,
                                studentId = rec.studentId,
                                firstName = first,
                                lastName = last,
                                fullName = full,
                                className = clsName,
                                badgeCode = rec.badgeCode.trim().ifBlank { refId },
                                biometricConsent = true,
                                modelVersion = FaceRecognitionEngine.MODEL_VERSION,
                                embeddingDimension = validVec.size,
                                vector = validVec,
                                faceEnrolledAt = enrolledAt
                            )
                        )
                    }
                }

                val schoolDb = ParsedSchoolDb(
                    classes = classes,
                    students = parsedStudents,
                    attendance = emptyList()
                )
                val facesDb = if (parsedVectors.isNotEmpty() || skipped > 0) {
                    ParsedFacesDb(vectors = parsedVectors, skippedIncompatibleCount = skipped)
                } else {
                    null
                }
                return schoolDb to facesDb
            }
        }

        return null to parseVectorJson(trimmed)
    }

    fun parseVectorJson(rawText: String): ParsedFacesDb? {
        val trimmed = rawText.trim()
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return null

        if (trimmed.startsWith("{") && trimmed.contains("\"students\"")) {
            val (unifiedSchool, unifiedFaces) = parseUnifiedJsonBundle(trimmed)
            if (unifiedSchool != null || unifiedFaces != null) return unifiedFaces
        }

        val rawRecords: List<ExportedVectorRecord> = runCatching {
            when {
                trimmed.startsWith("[") -> json.decodeFromString<List<ExportedVectorRecord>>(trimmed)
                trimmed.contains("\"vectors\"") -> json.decodeFromString<VectorBundleFile>(trimmed).vectors
                else -> listOf(json.decodeFromString<ExportedVectorRecord>(trimmed))
            }
        }.getOrNull() ?: return null

        val decoded = ArrayList<DecodedFaceVectorRecord>(rawRecords.size)
        var skipped = 0

        for (rec in rawRecords) {
            val floats = rec.vector.toFloatArray()
            val dimOk = floats.size == FaceRecognitionEngine.EMBEDDING_DIMENSION &&
                floats.all { it.isFinite() }
            if (!dimOk) {
                skipped++
                continue
            }
            val refId = StudentEntity.normalizeReferenceId(rec.referenceId)
            val split = StudentEntity.splitFullName(rec.fullName)
            val first = rec.firstName.trim().ifEmpty { split.first }
            val last = rec.lastName.trim().ifEmpty { split.second }
            decoded.add(
                DecodedFaceVectorRecord(
                    studentUid = refId,
                    studentId = rec.studentId,
                    firstName = first,
                    lastName = last,
                    fullName = StudentEntity.composeFullName(first, last, rec.fullName),
                    className = rec.className,
                    badgeCode = rec.badgeCode.ifBlank { refId },
                    biometricConsent = rec.biometricConsent,
                    modelVersion = FaceRecognitionEngine.MODEL_VERSION,
                    embeddingDimension = floats.size,
                    vector = floats,
                    faceEnrolledAt = rec.faceEnrolledAt
                )
            )
        }

        if (decoded.isEmpty() && skipped == 0) return null
        return ParsedFacesDb(vectors = decoded, skippedIncompatibleCount = skipped)
    }

    fun saveEncryptedPerStudentVector(context: Context, student: StudentEntity) {
        val enc = student.encryptedFaceEmbedding?.takeIf { it.isNotBlank() } ?: return
        val dir = File(context.filesDir, VECTOR_STORE_DIR).apply { mkdirs() }
        val fileKey = StudentEntity.sanitizeReferenceFileKey(student.referenceId)
        val payload = StoredPrivateStudentVector(
            referenceId = student.referenceId,
            fullName = student.displayFullName,
            className = student.className,
            modelVersion = student.embeddingModelVersion ?: FaceRecognitionEngine.MODEL_VERSION,
            embeddingDimension = student.embeddingDimension,
            encryptedFaceEmbedding = enc,
            faceEnrolledAt = student.faceEnrolledAt ?: System.currentTimeMillis()
        )
        runCatching {
            File(dir, "$fileKey.ehvec").writeText(json.encodeToString(payload))
        }
    }

    fun deleteEncryptedPerStudentVector(context: Context, referenceId: String) {
        val dir = File(context.filesDir, VECTOR_STORE_DIR)
        if (!dir.exists()) return
        val fileKey = StudentEntity.sanitizeReferenceFileKey(referenceId)
        runCatching {
            File(dir, "$fileKey.ehvec").delete()
        }
    }

    fun purgeAllEncryptedPerStudentVectors(context: Context) {
        val dir = File(context.filesDir, VECTOR_STORE_DIR)
        runCatching {
            if (dir.exists()) dir.deleteRecursively()
        }
    }

    fun syncAllPerStudentVectors(context: Context, students: List<StudentEntity>) {
        val dir = File(context.filesDir, VECTOR_STORE_DIR).apply { mkdirs() }
        val expectedFiles = HashSet<String>()
        for (stu in students) {
            if (stu.hasEnrolledFace) {
                val fileKey = "${StudentEntity.sanitizeReferenceFileKey(stu.referenceId)}.ehvec"
                expectedFiles.add(fileKey)
                saveEncryptedPerStudentVector(context, stu)
            }
        }
        dir.listFiles()?.forEach { existing ->
            if (existing.name !in expectedFiles) {
                runCatching { existing.delete() }
            }
        }
    }

    fun normalizeMatchKey(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
}
