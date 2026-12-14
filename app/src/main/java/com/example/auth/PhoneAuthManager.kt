package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

data class CountryDialCode(
    val isoCode: String,
    val name: String,
    val dialCode: String,
    val flagEmoji: String,
    val minLocalDigits: Int,
    val maxLocalDigits: Int,
    val placeholder: String
)

object PhoneAuthCountries {
    val all: List<CountryDialCode> = listOf(
        CountryDialCode("IN", "India", "+91", "\uD83C\uDDEE\uD83C\uDDF3", 10, 10, "98765 43210"),
        CountryDialCode("US", "United States", "+1", "\uD83C\uDDFA\uD83C\uDDF8", 10, 10, "415 555 0198"),
        CountryDialCode("CA", "Canada", "+1", "\uD83C\uDDE8\uD83C\uDDE6", 10, 10, "416 555 0142"),
        CountryDialCode("GB", "United Kingdom", "+44", "\uD83C\uDDEC\uD83C\uDDE7", 10, 10, "7700 900123"),
        CountryDialCode("AE", "United Arab Emirates", "+971", "\uD83C\uDDE6\uD83C\uDDEA", 9, 9, "50 123 4567"),
        CountryDialCode("AU", "Australia", "+61", "\uD83C\uDDE6\uD83C\uDDFA", 9, 9, "412 345 678"),
        CountryDialCode("SG", "Singapore", "+65", "\uD83C\uDDF8\uD83C\uDDEC", 8, 8, "8123 4567"),
        CountryDialCode("NP", "Nepal", "+977", "\uD83C\uDDF3\uD83C\uDDF5", 10, 10, "98412 34567"),
        CountryDialCode("BD", "Bangladesh", "+880", "\uD83C\uDDE7\uD83C\uDDE9", 10, 10, "1712 345678"),
        CountryDialCode("LK", "Sri Lanka", "+94", "\uD83C\uDDF1\uD83C\uDDF0", 9, 9, "71 234 5678"),
        CountryDialCode("DE", "Germany", "+49", "\uD83C\uDDE9\uD83C\uDDEA", 10, 11, "1512 3456789"),
        CountryDialCode("FR", "France", "+33", "\uD83C\uDDEB\uD83C\uDDF7", 9, 9, "6 12 34 56 78"),
        CountryDialCode("JP", "Japan", "+81", "\uD83C\uDDEF\uD83C\uDDF5", 10, 10, "90 1234 5678")
    )

    val default: CountryDialCode = all.first()
}

enum class PhoneAuthStep {
    ENTER_PHONE,
    VERIFY_OTP
}

data class PhoneAuthUiState(
    val step: PhoneAuthStep = PhoneAuthStep.ENTER_PHONE,
    val selectedCountry: CountryDialCode = PhoneAuthCountries.default,
    val localNumber: String = "",
    val submittedE164: String = "",
    val submittedDisplayNumber: String = "",
    val otpCode: String = "",
    val verificationId: String? = null,
    val resendSecondsRemaining: Int = 0,
    val isSendingOtp: Boolean = false,
    val isVerifyingOtp: Boolean = false,
    val isResendingOtp: Boolean = false,
    val isSessionExpired: Boolean = false,
    val infoMessage: String? = null,
    val errorMessage: String? = null
) {
    val canSendOtp: Boolean
        get() = !isSendingOtp && !isVerifyingOtp && localNumber.filter(Char::isDigit).length >= selectedCountry.minLocalDigits

    val canVerifyOtp: Boolean
        get() = !isSessionExpired && !isVerifyingOtp && !isSendingOtp && !isResendingOtp && otpCode.length == 6 && !verificationId.isNullOrBlank()

    val canResendOtp: Boolean
        get() = !isResendingOtp && !isVerifyingOtp && (resendSecondsRemaining <= 0 || isSessionExpired) && submittedE164.isNotBlank()
}

data class FormattedPhoneNumber(
    val e164: String,
    val display: String
)

sealed class PhoneValidationResult {
    data class Valid(val formatted: FormattedPhoneNumber) : PhoneValidationResult()
    data class Invalid(val message: String) : PhoneValidationResult()
}

fun validateAndFormatPhone(
    country: CountryDialCode,
    rawInput: String
): PhoneValidationResult {
    val digitsOnly = rawInput.filter(Char::isDigit).trimStart('0')
    if (digitsOnly.isEmpty()) {
        return PhoneValidationResult.Invalid("Enter your mobile number to receive an SMS OTP.")
    }
    if (digitsOnly.length < country.minLocalDigits || digitsOnly.length > country.maxLocalDigits) {
        val expectedRange = if (country.minLocalDigits == country.maxLocalDigits) {
            "${country.minLocalDigits} digits"
        } else {
            "${country.minLocalDigits}–${country.maxLocalDigits} digits"
        }
        return PhoneValidationResult.Invalid(
            "Enter a valid ${country.name} number ($expectedRange after ${country.dialCode})."
        )
    }
    val dialDigits = country.dialCode.filter(Char::isDigit)
    val totalE164Digits = dialDigits.length + digitsOnly.length
    if (totalE164Digits !in 8..15) {
        return PhoneValidationResult.Invalid("Phone number length is invalid for E.164 format.")
    }

    val e164 = "${country.dialCode}$digitsOnly"
    val grouped = when {
        digitsOnly.length == 10 && country.dialCode == "+91" ->
            "${digitsOnly.substring(0, 5)} ${digitsOnly.substring(5)}"
        digitsOnly.length == 10 ->
            "${digitsOnly.substring(0, 3)} ${digitsOnly.substring(3, 6)} ${digitsOnly.substring(6)}"
        digitsOnly.length >= 8 ->
            "${digitsOnly.substring(0, 4)} ${digitsOnly.substring(4)}"
        else -> digitsOnly
    }
    return PhoneValidationResult.Valid(
        FormattedPhoneNumber(
            e164 = e164,
            display = "${country.dialCode} $grouped"
        )
    )
}

tailrec fun Context.findPhoneAuthActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findPhoneAuthActivity()
    else -> null
}

/**
 * Firebase Authentication Phone Number + SMS OTP manager.
 *
 * Firebase Auth automatically handles anti-abuse verification using Play Integrity when available,
 * and seamlessly falls back to invisible / interactive reCAPTCHA verification to prevent SMS spam.
 */
class PhoneAuthController(
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val OTP_TIMEOUT_SECONDS = 60L
        private const val TAG = "PhoneAuth"
    }

    private var forceResendingToken: PhoneAuthProvider.ForceResendingToken? = null

    private var requestVersion = 0L

    fun clearSessionToken() {
        requestVersion++
        forceResendingToken = null
    }

    /**
     * Initiates real SMS OTP delivery via Firebase Authentication.
     */
    fun sendVerificationCode(
        activity: Activity,
        e164PhoneNumber: String,
        isResend: Boolean,
        onAutoVerifiedCredential: (PhoneAuthCredential) -> Unit,
        onCodeSent: (verificationId: String) -> Unit,
        onAutoRetrievalTimeout: (verificationId: String) -> Unit,
        onVerificationFailed: (friendlyMessage: String, isSessionExpired: Boolean) -> Unit
    ) {
        val version = ++requestVersion
        if (!isResend) forceResendingToken = null
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                if (version != requestVersion) return
                Log.d(TAG, "Phone verification auto-completed via Play Services / SMS Retriever")
                onAutoVerifiedCredential(credential)
            }

            override fun onVerificationFailed(exception: FirebaseException) {
                if (version != requestVersion) return
                Log.w(TAG, "Phone verification failed: ${exception.message}", exception)
                val (msg, expired) = mapFirebasePhoneError(exception)
                onVerificationFailed(msg, expired)
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                if (version != requestVersion) return
                Log.d(TAG, "SMS OTP dispatched successfully (verificationId received)")
                forceResendingToken = token
                onCodeSent(verificationId)
            }

            override fun onCodeAutoRetrievalTimeOut(verificationId: String) {
                if (version != requestVersion) return
                Log.d(TAG, "SMS auto-retrieval window timed out; manual entry remains available")
                onAutoRetrievalTimeout(verificationId)
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(e164PhoneNumber)
            .setTimeout(OTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        val token = forceResendingToken
        if (isResend && token != null) {
            optionsBuilder.setForceResendingToken(token)
        }

        try {
            PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to invoke PhoneAuthProvider.verifyPhoneNumber", e)
            val (msg, expired) = mapFirebasePhoneError(e)
            onVerificationFailed(msg, expired)
        }
    }

    /**
     * Verifies a 6-digit SMS OTP code against Firebase Authentication.
     */
    suspend fun signInWithOtpCode(
        verificationId: String,
        otpCode: String
    ): Result<FirebaseUser?> {
        return try {
            val credential = PhoneAuthProvider.getCredential(verificationId, otpCode)
            signInWithCredential(credential)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val (msg, _) = mapFirebasePhoneError(e)
            Result.failure(PhoneAuthFriendlyException(msg, isExpired = isExpiredError(e)))
        }
    }

    suspend fun signInWithCredential(credential: PhoneAuthCredential): Result<FirebaseUser?> {
        return try {
            val authResult = auth.signInWithCredential(credential).await()
            clearSessionToken()
            Result.success(authResult.user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Phone signInWithCredential failed: ${e.message}", e)
            val (msg, expired) = mapFirebasePhoneError(e)
            Result.failure(PhoneAuthFriendlyException(msg, isExpired = expired))
        }
    }

    private fun isExpiredError(error: Throwable): Boolean {
        return error is FirebaseAuthException && error.errorCode == "ERROR_SESSION_EXPIRED"
    }

    private fun mapFirebasePhoneError(error: Throwable): Pair<String, Boolean> {
        return when (error) {
            is FirebaseAuthInvalidCredentialsException -> when (error.errorCode) {
                "ERROR_INVALID_PHONE_NUMBER" ->
                    "Invalid phone number format. Check your country code and mobile number." to false
                "ERROR_INVALID_VERIFICATION_CODE" ->
                    "Incorrect 6-digit OTP code. Please check the SMS and try again." to false
                "ERROR_SESSION_EXPIRED" ->
                    "This SMS code has expired. Tap Resend OTP to receive a fresh 6-digit code." to true
                "ERROR_MISSING_VERIFICATION_CODE" ->
                    "Please enter the 6-digit OTP code from your SMS." to false
                else ->
                    "Invalid verification details. Check the phone number or OTP code and try again." to false
            }

            is FirebaseTooManyRequestsException ->
                "Too many SMS OTP requests from this device. Please wait a few minutes before retrying." to false

            is FirebaseAuthMissingActivityForRecaptchaException ->
                "reCAPTCHA verification requires an active screen. Please try sending the OTP again." to false

            is FirebaseNetworkException ->
                "No internet connection. Connect to mobile data or Wi-Fi to receive and verify SMS OTP." to false

            is FirebaseAuthException -> when (error.errorCode) {
                "ERROR_SESSION_EXPIRED" ->
                    "This SMS code has expired. Tap Resend OTP to request a new code." to true
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Phone sign-in is not yet enabled in Firebase Console (Authentication > Sign-in method > Phone)." to false
                "ERROR_QUOTA_EXCEEDED" ->
                    "SMS verification quota exceeded for this project. Please try again later." to false
                "ERROR_CAPTCHA_CHECK_FAILED" ->
                    "Invisible reCAPTCHA verification failed. Please retry in a moment." to false
                "ERROR_APP_NOT_AUTHORIZED" ->
                    "App signature is not authorized for Firebase Phone Auth. Verify SHA-1/SHA-256 in Firebase Console." to false
                "ERROR_USER_DISABLED" ->
                    "This account has been disabled. Contact support for assistance." to false
                else ->
                    (error.localizedMessage ?: "Phone verification failed. Please try again.") to false
            }

            else -> (error.localizedMessage ?: "Unable to complete phone verification. Please try again.") to false
        }
    }
}

class PhoneAuthFriendlyException(
    override val message: String,
    val isExpired: Boolean = false
) : Exception(message)
