package com.mowasalah.app.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.mowasalah.app.domain.RideException

fun Throwable.arabicMessage(): String {
    if (this is RideException) return message ?: "تعذر تنفيذ العملية"
    val name = this::class.simpleName.orEmpty()
    val text = message.orEmpty()
    return when {
        this is FirebaseNetworkException || text.contains("network", ignoreCase = true) ||
            text.contains("UNAVAILABLE", ignoreCase = true) ->
            "تعذر الاتصال. تحقق من الإنترنت ثم أعد المحاولة"
        name.contains("UserCollision") || text.contains("already in use", ignoreCase = true) ->
            "هذا البريد الإلكتروني مستخدم بالفعل"
        name.contains("InvalidCredentials") || text.contains("password is invalid", ignoreCase = true) ||
            text.contains("no user record", ignoreCase = true) ->
            "البريد الإلكتروني أو كلمة المرور غير صحيحة"
        name.contains("WeakPassword") || text.contains("PASSWORD_DOES_NOT_MEET", ignoreCase = true) ->
            "كلمة المرور ضعيفة. استخدم 6 أحرف على الأقل"
        this is FirebaseFirestoreException && code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "لا تملك صلاحية هذا الإجراء"
        text.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
            text.contains("API key not valid", ignoreCase = true) ->
            "إعداد Firebase غير مكتمل. راجع ملف google-services.json"
        else -> "حدث خطأ. حاول مرة أخرى"
    }
}
