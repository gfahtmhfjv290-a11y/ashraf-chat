package com.ashraf.chat

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Intent
import android.net.Uri
import android.text.InputType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class MainActivity : Activity() {

    private val bg = Color.rgb(18, 20, 35)
    private val card = Color.rgb(35, 39, 60)
    private val gold = Color.rgb(255, 195, 65)
    private val white = Color.WHITE
    private val muted = Color.LTGRAY

    private var auth: FirebaseAuth? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            auth = FirebaseAuth.getInstance()

            if (auth?.currentUser != null) {
                showHome()
            } else {
                showLogin()
            }
        } catch (e: Exception) {
            showFirebaseError()
        }
    }

    private fun text(value: String, size: Float, color: Int): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            setPadding(12, 12, 12, 12)
        }
    }

    private fun button(value: String, action: () -> Unit): TextView {
        return text(value, 16f, white).apply {
            setBackgroundColor(card)
            isClickable = true
            setPadding(12, 16, 12, 16)
            setOnClickListener { action() }
        }
    }

    private fun field(hintText: String, type: Int): EditText {
        return EditText(this).apply {
            hint = hintText
            setHintTextColor(Color.LTGRAY)
            setTextColor(white)
            textSize = 16f
            inputType = type
            setSingleLine(true)
            setPadding(16, 12, 16, 12)
            setBackgroundColor(card)
        }
    }

    private fun rootLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(20, 20, 20, 20)
            setBackgroundColor(bg)
        }
    }

    private fun gap(root: LinearLayout, height: Int = 12) {
        root.addView(
            View(this),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                height
            )
        )
    }

    private fun showFirebaseError() {
        val root = rootLayout()
        root.gravity = Gravity.CENTER

        root.addView(text("ASHRAF CHAT", 29f, gold))
        root.addView(text("تعذر تشغيل خدمة الحسابات", 21f, white))
        root.addView(
            text(
                "تحقق من إعداد Firebase واتصال الإنترنت ثم أعد المحاولة.",
                16f,
                muted
            )
        )

        root.addView(button("إعادة المحاولة") {
            try {
                auth = FirebaseAuth.getInstance()
                if (auth?.currentUser != null) {
                    showHome()
                } else {
                    showLogin()
                }
            } catch (e: Exception) {
                showMessage("ما زالت خدمة Firebase غير متاحة.")
            }
        })

        setContentView(root)
    }

    private fun showLogin() {
        if (auth == null) {
            showFirebaseError()
            return
        }

        val root = rootLayout()
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        content.addView(text("ASHRAF CHAT", 30f, gold))
        content.addView(text("أهلاً بك في عالم أشرف شات ❤️", 18f, white))
        content.addView(text("سجّل دخولك للمتابعة", 15f, muted))
        gap(content, 25)

        val email = field(
            "البريد الإلكتروني",
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )

        val password = field(
            "كلمة المرور",
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        )

        content.addView(email, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 58
        ))
        gap(content)

        content.addView(password, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 58
        ))
        gap(content, 18)

        content.addView(button("🔐 تسجيل الدخول") {
            val mail = email.text.toString().trim()
            val pass = password.text.toString()

            if (mail.isBlank() || pass.isBlank()) {
                showMessage("اكتب البريد الإلكتروني وكلمة المرور.")
                return@button
            }

            auth?.signInWithEmailAndPassword(mail, pass)
                ?.addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        showMessage("تم تسجيل الدخول بنجاح ❤️")
                        showHome()
                    } else {
                        showMessage(authError(task.exception))
                    }
                }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 56
        ))

        gap(content)

        content.addView(button("نسيت كلمة المرور؟") {
            val mail = email.text.toString().trim()

            if (mail.isBlank()) {
                email.error = "اكتب بريدك الإلكتروني أولاً"
                showMessage("اكتب بريدك ثم حاول مرة أخرى.")
            } else {
                auth?.sendPasswordResetEmail(mail)
                    ?.addOnCompleteListener(this) { task ->
                        if (task.isSuccessful) {
                            showMessage("تم إرسال رابط الاستعادة إلى بريدك.")
                        } else {
                            showMessage(authError(task.exception))
                        }
                    }
            }
        })

        gap(content, 20)

        content.addView(button("✨ إنشاء حساب جديد") {
            showRegister()
        })

        scroll.addView(content)

        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        setContentView(root)
    }

    private fun showRegister() {
        if (auth == null) {
            showFirebaseError()
            return
        }

        val root = rootLayout()
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        content.addView(text("ASHRAF CHAT", 29f, gold))
        content.addView(text("إنشاء حساب جديد ❤️", 23f, white))
        gap(content, 20)

        val name = field(
            "الاسم الظاهر",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        )

        val email = field(
            "البريد الإلكتروني",
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )

        val password = field(
            "كلمة المرور (6 أحرف على الأقل)",
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        )

        val confirm = field(
            "تأكيد كلمة المرور",
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        )

        listOf(name, email, password, confirm).forEach {
            content.addView(it, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 58
            ))
            gap(content)
        }

        content.addView(button("إنشاء الحساب") {
            val displayName = name.text.toString().trim()
            val mail = email.text.toString().trim()
            val pass = password.text.toString()
            val confirmPass = confirm.text.toString()

            if (displayName.isBlank()) {
                name.error = "اكتب اسمك"
                return@button
            }

            if (mail.isBlank()) {
                email.error = "اكتب بريدك الإلكتروني"
                return@button
            }

            if (pass.length < 6) {
                password.error = "استخدم 6 أحرف على الأقل"
                return@button
            }

            if (pass != confirmPass) {
                confirm.error = "كلمتا المرور غير متطابقتين"
                return@button
            }

            auth?.createUserWithEmailAndPassword(mail, pass)
                ?.addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        val profile = UserProfileChangeRequest.Builder()
                            .setDisplayName(displayName)
                            .build()

                        val user = auth?.currentUser

                        if (user != null) {
                            user.updateProfile(profile)
                                .addOnCompleteListener {
                                    showMessage("تم إنشاء حسابك بنجاح ❤️")
                                    showHome()
                                }
                        } else {
                            showMessage("تم إنشاء الحساب، أعد تسجيل الدخول.")
                            showLogin()
                        }
                    } else {
                        showMessage(authError(task.exception))
                    }
                }
        })

        gap(content)

        content.addView(button("⬅️ العودة لتسجيل الدخول") {
            showLogin()
        })

        scroll.addView(content)

        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        setContentView(root)
    }

    private fun authError(error: Exception?): String {
        val message = error?.message.orEmpty()

        return when {
            message.contains("already in use", true) ->
                "هذا البريد مسجل مسبقاً."

            message.contains("weak password", true) ->
                "كلمة المرور ضعيفة."

            message.contains("invalid email", true) ->
                "البريد الإلكتروني غير صحيح."

            message.contains("invalid credential", true) ||
            message.contains("password is invalid", true) ||
            message.contains("no user record", true) ->
                "البريد الإلكتروني أو كلمة المرور غير صحيحة."

            message.contains("network", true) ->
                "تحقق من اتصال الإنترنت."

            else ->
                "تعذر إكمال العملية. تحقق من البيانات وحاول مجدداً."
        }
    }

    private fun showHome() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(bg)

        val header = LinearLayout(this)
        header.orientation = LinearLayout.VERTICAL
        header.setPadding(12, 18, 12, 12)
        header.setBackgroundColor(card)

        header.addView(text("ASHRAF CHAT", 29f, gold))
        header.addView(text("أهلاً بك في عالم أشرف شات ❤️", 17f, white))
        header.addView(text("💎 رصيدك: 0 جوهرة", 17f, gold))

        root.addView(header)

        val scroll = ScrollView(this)
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(12, 10, 12, 15)

        content.addView(text("🏠 الغرف الصوتية", 23f, gold))

        content.addView(button("➕ إنشاء غرفة جديدة | 50,000 جوهرة") {
            showPage(
                "إنشاء غرفة جديدة",
                "إنشاء الغرفة يحتاج ربط نظام الجواهر بالخادم."
            )
        })

        content.addView(room("🎤 غرفة الأصدقاء", "غرفة دردشة عامة"))
        content.addView(room("🌙 سهرات أشرف", "دردشة وتعارف"))
        content.addView(room("🎵 عالم الموسيقى", "دردشة وترفيه"))
        content.addView(room("💬 ملتقى الأصدقاء", "تواصل مع الأصدقاء"))
        content.addView(room("🌟 غرفة النجوم", "مكان للأصدقاء"))

        content.addView(text("✨ خدمات التطبيق", 23f, gold))

        content.addView(button("👤 الملف الشخصي") {
            showPage("الملف الشخصي", "هنا ستظهر صورتك واسمك ومستواك.")
        })

        content.addView(button("💌 الرسائل والأصدقاء") {
            showPage("الرسائل والأصدقاء", "هنا ستظهر محادثاتك وأصدقاؤك.")
        })

        content.addView(button("🎁 الهدايا والجواهر") {
            showPage("الهدايا والجواهر", "هنا ستظهر الهدايا ورصيد الجواهر.")
        })

        content.addView(button("🏆 المستويات والترتيب") {
            showPage("المستويات والترتيب", "هنا ستظهر المستويات والمتصدرون.")
        })

        content.addView(button("🔔 الإشعارات") {
            showPage("الإشعارات", "هنا ستظهر إشعارات التطبيق.")
        })

        content.addView(button("⚙️ الإعدادات") {
            showSettings()
        })

        content.addView(button("🛡️ الدعم الفني") {
            contactSupport()
        })

        scroll.addView(content)

        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val navigation = LinearLayout(this)
        navigation.orientation = LinearLayout.HORIZONTAL
        navigation.setBackgroundColor(card)

        navigation.addView(button("🏠 الرئيسية") {
            showHome()
        }, LinearLayout.LayoutParams(0, 58, 1f))

        navigation.addView(button("💬 الرسائل") {
            showPage("الرسائل", "ستظهر محادثاتك هنا.")
        }, LinearLayout.LayoutParams(0, 58, 1f))

        navigation.addView(button("👤 حسابي") {
            showAccount()
        }, LinearLayout.LayoutParams(0, 58, 1f))

        root.addView(navigation)
        setContentView(root)
    }

    private fun showAccount() {
        val user = auth?.currentUser
        val root = rootLayout()

        root.addView(text("👤 حسابي", 27f, gold))
        root.addView(text(user?.displayName ?: "عضو في ASHRAF CHAT", 20f, white))
        root.addView(text(user?.email ?: "", 16f, muted))
        gap(root, 20)

        root.addView(button("🚪 تسجيل الخروج") {
            auth?.signOut()
            showMessage("تم تسجيل الخروج.")
            showLogin()
        })

        gap(root)

        root.addView(button("⬅️ العودة للرئيسية") {
            showHome()
        })

        setContentView(root)
    }

    private fun room(name: String, description: String): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(8, 8, 8, 8)
        box.setBackgroundColor(card)

        box.addView(text(name, 19f, gold))
        box.addView(text(description, 14f, muted))

        box.addView(button("🚪 دخول الغرفة") {
            showPage(
                name,
                "هذه واجهة تجريبية. الدردشة والصوت يحتاجان خادماً."
            )
        })

        box.addView(View(this), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 10
        ))

        return box
    }

    private fun showPage(title: String, message: String) {
        val root = rootLayout()
        root.gravity = Gravity.CENTER

        root.addView(text("ASHRAF CHAT", 25f, gold))
        root.addView(text(title, 24f, gold))
        root.addView(text(message, 17f, white))

        root.addView(button("⬅️ العودة للرئيسية") {
            showHome()
        })

        setContentView(root)
    }

    private fun showSettings() {
        val root = rootLayout()

        root.addView(text("⚙️ إعدادات التطبيق", 25f, gold))

        val vibration = CheckBox(this)
        vibration.text = "تشغيل الاهتزاز"
        vibration.setTextColor(white)
        vibration.isChecked = true
        root.addView(vibration)

        val sound = CheckBox(this)
        sound.text = "تشغيل الأصوات"
        sound.setTextColor(white)
        sound.isChecked = true
        root.addView(sound)

        root.addView(button("👤 حسابي وتسجيل الخروج") {
            showAccount()
        })

        root.addView(button("⬅️ العودة للرئيسية") {
            showHome()
        })

        setContentView(root)
    }

    private fun contactSupport() {
        val intent = Intent(
            Intent.ACTION_SENDTO,
            Uri.parse("mailto:sashrfqadr@gmail.com")
        )

        intent.putExtra(
            Intent.EXTRA_SUBJECT,
            "دعم تطبيق ASHRAF CHAT"
        )

        try {
            startActivity(intent)
        } catch (e: Exception) {
            showMessage("راسلنا على: sashrfqadr@gmail.com")
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}

