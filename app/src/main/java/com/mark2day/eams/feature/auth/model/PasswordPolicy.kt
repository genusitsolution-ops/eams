package com.mark2day.eams.feature.auth.model

/**
 * v1.2.0 — the server's employee password rules, checked on the device only to give instant
 * feedback. The server re-checks everything (E_PASSWORD_POLICY) and is the authority.
 * Leading and trailing spaces are ignored, as on the server.
 */
object PasswordPolicy {
    const val MIN_LENGTH = 8
    const val MAX_LENGTH = 64

    /** @return a user-facing problem, or null when the password meets the rules. */
    fun problem(password: String, confirm: String?, mobile: String?): String? {
        val p = password.trim()
        if (confirm != null && p != confirm.trim()) return "The two passwords do not match"
        if (p.length < MIN_LENGTH) return "Use at least $MIN_LENGTH characters"
        if (p.length > MAX_LENGTH) return "Use at most $MAX_LENGTH characters"
        if (p.none { it.isLetter() } || p.none { it.isDigit() }) return "Use at least one letter and one digit"
        val digits = p.filter(Char::isDigit)
        val m = mobile?.filter(Char::isDigit).orEmpty()
        if (m.isNotEmpty() && digits.isNotEmpty()) {
            val last10 = m.takeLast(10)
            if ((digits.length >= 6 && m.contains(digits)) || (last10.length == 10 && digits.contains(last10))) {
                return "Do not use your mobile number in the password"
            }
        }
        return null
    }
}
