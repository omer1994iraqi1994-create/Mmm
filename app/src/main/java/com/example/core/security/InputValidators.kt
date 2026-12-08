package com.example.core.security

import java.util.Calendar

data class SupportedCountry(
    val code: String,
    val dialCode: String,
    val nameAr: String,
    val nameEn: String,
    val currency: String,
    val supportsAsiacell: Boolean = false
)

object InputValidators {
    val supportedCountries = listOf(
        SupportedCountry("IQ", "+964", "العراق", "Iraq", "IQD", supportsAsiacell = true),
        SupportedCountry("SA", "+966", "السعودية", "Saudi Arabia", "SAR"),
        SupportedCountry("AE", "+971", "الإمارات", "UAE", "AED"),
        SupportedCountry("JO", "+962", "الأردن", "Jordan", "JOD"),
        SupportedCountry("EG", "+20", "مصر", "Egypt", "EGP"),
        SupportedCountry("KW", "+965", "الكويت", "Kuwait", "KWD"),
        SupportedCountry("QA", "+974", "قطر", "Qatar", "QAR"),
        SupportedCountry("BH", "+973", "البحرين", "Bahrain", "BHD"),
        SupportedCountry("OM", "+968", "عُمان", "Oman", "OMR")
    )

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val phoneGenericRegex = Regex("^\\+?[0-9]{9,15}$")
    private val asiacellLocalRegex = Regex("^077[0-9]{8}$")
    private val asiacellIntlRegex = Regex("^\\+?96477[0-9]{8}$")
    private val docNumberRegex = Regex("^[A-Za-z0-9\\-]{5,24}$")

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

    fun normalizePhone(input: String, countryDialCode: String): String {
        val cleaned = input.trim().replace(" ", "").replace("-", "")
        if (cleaned.startsWith("+")) return cleaned
        if (cleaned.startsWith("00")) return "+${cleaned.drop(2)}"
        return if (cleaned.startsWith("0")) {
            "$countryDialCode${cleaned.drop(1)}"
        } else {
            "$countryDialCode$cleaned"
        }
    }

    fun isValidPhone(input: String): Boolean {
        val cleaned = input.trim().replace(" ", "").replace("-", "")
        return phoneGenericRegex.matches(cleaned)
    }

    fun isValidAsiacellNumber(input: String): Boolean {
        val cleaned = input.trim().replace(" ", "").replace("-", "")
        return asiacellLocalRegex.matches(cleaned) || asiacellIntlRegex.matches(cleaned)
    }

    fun isStrongPassword(password: String): Boolean {
        if (password.length < 8) return false
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        return hasLetter && hasDigit
    }

    fun isAtLeast18(birthYear: Int): Boolean {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        return birthYear in 1920..(currentYear - 18)
    }

    fun isValidDocumentNumber(docNumber: String): Boolean =
        docNumberRegex.matches(docNumber.trim())

    fun isSupportedCountry(code: String): Boolean =
        supportedCountries.any { it.code.equals(code, ignoreCase = true) }
}
