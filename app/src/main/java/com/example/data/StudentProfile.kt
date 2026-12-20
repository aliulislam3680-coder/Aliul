package com.example.data

import org.json.JSONArray
import org.json.JSONObject

enum class StudentClass(val code: String, val label: String) {
    CLASS_9("9", "Class 9"),
    CLASS_10("10", "Class 10"),
    CLASS_11("11", "Class 11"),
    CLASS_12("12", "Class 12");

    companion object {
        fun fromCode(raw: String): StudentClass =
            entries.firstOrNull { it.code == raw.trim() } ?: CLASS_11
    }
}

enum class StudentStream(val code: String, val label: String, val subtitle: String) {
    PCM("PCM", "PCM", "Physics, Chem & Maths"),
    PCB("PCB", "PCB", "Physics, Chem & Biology"),
    PCMB("PCMB", "PCMB", "Physics, Chem, Maths & Bio"),
    COMMERCE("Commerce", "Commerce", "Accounts, Business & Econ"),
    ARTS("Arts", "Arts", "Humanities & Social Sciences");

    companion object {
        fun fromCode(raw: String): StudentStream =
            entries.firstOrNull { it.code.equals(raw.trim(), ignoreCase = true) } ?: PCB
    }
}

data class StudentProfile(
    val fullName: String,
    val mobileNumber: String,
    val classLevel: StudentClass,
    val stream: StudentStream,
    val subjects: List<String>,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val firstName: String
        get() = fullName.trim().substringBefore(' ').ifBlank { "Student" }

    val shortSummary: String
        get() = "${classLevel.label} • ${stream.label} • ${subjects.size} subjects"

    fun toJson(): String = JSONObject().apply {
        put("fullName", fullName.trim())
        put("mobileNumber", mobileNumber.trim())
        put("classLevel", classLevel.code)
        put("stream", stream.code)
        put("subjects", JSONArray().apply { subjects.forEach { put(it) } })
        put("createdAtMs", createdAtMs)
        put("updatedAtMs", updatedAtMs)
    }.toString()

    companion object {
        fun fromJson(raw: String): StudentProfile? = runCatching {
            val obj = JSONObject(raw)
            val fullName = obj.optString("fullName", "").trim()
            val mobile = obj.optString("mobileNumber", "").trim()
            if (fullName.isBlank() || mobile.isBlank()) return@runCatching null
            val classLevel = StudentClass.fromCode(obj.optString("classLevel", "11"))
            val stream = StudentStream.fromCode(obj.optString("stream", "PCB"))
            val subjArr = obj.optJSONArray("subjects") ?: JSONArray()
            val subjects = (0 until subjArr.length())
                .mapNotNull { idx -> subjArr.optString(idx, "").trim().takeIf { it.isNotEmpty() } }
                .distinct()
            if (subjects.isEmpty()) return@runCatching null
            StudentProfile(
                fullName = fullName,
                mobileNumber = mobile,
                classLevel = classLevel,
                stream = stream,
                subjects = subjects,
                createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
            )
        }.getOrNull()
    }
}

object StudentCurriculumCatalog {

    /**
     * Returns all selectable subjects tailored to the selected class (9–12) and stream.
     */
    fun subjectsFor(classLevel: StudentClass, stream: StudentStream): List<String> {
        return when (classLevel) {
            StudentClass.CLASS_9, StudentClass.CLASS_10 -> when (stream) {
                StudentStream.PCM -> listOf(
                    "Mathematics", "Physics", "Chemistry", "English",
                    "Computer Applications", "Social Science", "Hindi", "Sanskrit"
                )
                StudentStream.PCB -> listOf(
                    "Biology", "Physics", "Chemistry", "English",
                    "Social Science", "Hindi", "Mathematics", "Computer Applications"
                )
                StudentStream.PCMB -> listOf(
                    "Physics", "Chemistry", "Mathematics", "Biology",
                    "English", "Social Science", "Hindi", "Computer Applications"
                )
                StudentStream.COMMERCE -> listOf(
                    "Economics", "Mathematics", "Business Foundations", "English",
                    "Social Science", "Computer Applications", "Hindi", "Sanskrit"
                )
                StudentStream.ARTS -> listOf(
                    "History", "Geography", "Civics", "Economics",
                    "English", "Hindi", "Sanskrit", "Art & Culture"
                )
            }
            StudentClass.CLASS_11, StudentClass.CLASS_12 -> when (stream) {
                StudentStream.PCM -> listOf(
                    "Physics", "Chemistry", "Mathematics", "English",
                    "Computer Science", "Physical Education", "Hindi"
                )
                StudentStream.PCB -> listOf(
                    "Physics", "Chemistry", "Biology", "English",
                    "Psychology", "Physical Education", "Hindi"
                )
                StudentStream.PCMB -> listOf(
                    "Physics", "Chemistry", "Mathematics", "Biology",
                    "English", "Computer Science", "Physical Education", "Hindi"
                )
                StudentStream.COMMERCE -> listOf(
                    "Accountancy", "Business Studies", "Economics", "English",
                    "Mathematics", "Applied Maths", "Informatics Practices", "Entrepreneurship"
                )
                StudentStream.ARTS -> listOf(
                    "History", "Political Science", "Geography", "Economics",
                    "Sociology", "Psychology", "English", "Hindi"
                )
            }
        }
    }

    /**
     * Returns sensible default pre-selected subjects for a chosen class & stream.
     */
    fun defaultSubjectsFor(classLevel: StudentClass, stream: StudentStream): List<String> {
        val available = subjectsFor(classLevel, stream)
        return when (stream) {
            StudentStream.PCMB -> available.take(5)
            StudentStream.PCM, StudentStream.PCB,
            StudentStream.COMMERCE, StudentStream.ARTS -> available.take(4)
        }
    }
}

sealed interface ProfileValidationResult {
    data class Valid(val profile: StudentProfile) : ProfileValidationResult
    data class Invalid(
        val nameError: String? = null,
        val mobileError: String? = null,
        val subjectsError: String? = null
    ) : ProfileValidationResult
}

fun normalizeIndianMobile(raw: String): String {
    var digits = raw.filter { it.isDigit() }
    if (digits.length == 12 && digits.startsWith("91")) {
        digits = digits.substring(2)
    } else if (digits.length == 11 && digits.startsWith("0")) {
        digits = digits.substring(1)
    }
    return digits
}

private val INDIAN_MOBILE_REGEX = Regex("^[6-9][0-9]{9}$")

fun validateStudentProfile(
    fullName: String,
    mobileInput: String,
    classLevel: StudentClass,
    stream: StudentStream,
    selectedSubjects: Set<String>,
    existingCreatedAtMs: Long? = null
): ProfileValidationResult {
    val cleanName = fullName.trim().replace(Regex("\\s+"), " ")
    val normalizedMobile = normalizeIndianMobile(mobileInput)
    val allowed = StudentCurriculumCatalog.subjectsFor(classLevel, stream).toSet()
    val validSubjects = selectedSubjects.filter { it in allowed }

    val nameError = when {
        cleanName.isBlank() -> "Please enter your full name."
        cleanName.length < 2 -> "Full name must be at least 2 characters."
        cleanName.length > 80 -> "Full name must be 80 characters or fewer."
        else -> null
    }

    val mobileError = when {
        normalizedMobile.isBlank() -> "Please enter your 10-digit mobile number."
        !INDIAN_MOBILE_REGEX.matches(normalizedMobile) ->
            "Enter a valid 10-digit Indian mobile number (starting with 6–9)."
        else -> null
    }

    val subjectsError = when {
        validSubjects.isEmpty() -> "Select at least one subject."
        else -> null
    }

    if (nameError != null || mobileError != null || subjectsError != null) {
        return ProfileValidationResult.Invalid(
            nameError = nameError,
            mobileError = mobileError,
            subjectsError = subjectsError
        )
    }

    val now = System.currentTimeMillis()
    return ProfileValidationResult.Valid(
        StudentProfile(
            fullName = cleanName,
            mobileNumber = normalizedMobile,
            classLevel = classLevel,
            stream = stream,
            subjects = validSubjects,
            createdAtMs = existingCreatedAtMs ?: now,
            updatedAtMs = now
        )
    )
}
