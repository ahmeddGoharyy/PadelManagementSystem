package com.padel.management.ui.auth

/** Input checks shared by the login, sign-up and forgot-password screens. */
object AuthValidator {

    const val MIN_PASSWORD_LENGTH = 6 // Firebase's minimum

    /** Earliest birthdate the Firestore rules accept (1900-01-01). */
    const val MIN_BIRTHDATE = -2208988800000L

    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE = Regex("^\\+?[0-9]{7,15}$")

    fun isValidEmail(email: String): Boolean = EMAIL.matches(email.trim())

    fun isValidPassword(password: String): Boolean = password.length >= MIN_PASSWORD_LENGTH

    fun isValidName(name: String): Boolean = name.isNotBlank()

    /** Digits only, optional leading +; spaces and dashes are ignored. */
    fun isValidPhone(phone: String): Boolean = PHONE.matches(phone.replace(" ", "").replace("-", ""))

    /** [birthdate] is epoch millis, null when the user has not picked one. */
    fun isValidBirthdate(birthdate: Long?, now: Long = System.currentTimeMillis()): Boolean =
        birthdate != null && birthdate in MIN_BIRTHDATE..now
}
