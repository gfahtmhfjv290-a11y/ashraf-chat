
package com.ashraf.chat

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import android.content.Intent
import android.net.Uri
import android.text.InputType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class MainActivity : Activity() {

    private val bg = Color.rgb(18, 20, 35)
    private val card = Color.rgb(35, 39, 60)
    private val gold = Color.rgb(255, 195, 65)
    private val white = Color.WHITE
    private val muted = Color.LTGRAY

    private val databaseUrl =
        "https://ashraf-chat-6ccea-default-rtdb.europe-west1.firebasedatabase.app"

    private var auth: FirebaseAuth? = null
    private var messagesRef: DatabaseReference? = null
    private var messagesListener: ChildEventListener? = null
    private var messagesContainer: LinearLayout? = null
    private var messagesScroll: ScrollView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            auth = FirebaseAuth.getInstance()
            if (auth?.currentUser != null) showHome()
            else showLogin()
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

    private fun removeMessagesListener() {
        val ref = messagesRef
        val listener = messagesListener

        if (ref != null && listener != null) {
            ref.removeEventListener(listener)
        }

        messagesRef = null
        messagesListener = null
        messagesContainer = null
        messagesScroll = null
    }

    override fun onDestroy() {
        removeMessagesListener()
        super.onDestroy()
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
                if (auth?.currentUser != null) showHome()
                else showLogin()
            } catch (e: Exception) {
                showMessage("ما زالت خدمة Firebase غير متاحة.")
            }
        })
        setContentView(root)
    }

    private fun showLogin() {
        removeMessagesListener()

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

        content.addView(email, LinearLayout.LayoutParams(-1, 58))
        gap(content)
        content.addView(password, LinearLayout.LayoutParams(-1, 58))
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
        }, LinearLayout.LayoutParams(-1, 56))

        gap(content)

        content.addView(button("نسيت كلمة المرور؟") {
            val mail = email.text.toString().trim()

            if (mail.isBlank()) {
                email.error = "اكتب بريدك الإلكتروني أولاً"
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
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun showRegister() {
        removeMessagesListener()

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
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_CAP_WORDS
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
            content.addView(it, LinearLayout.LayoutParams(-1, 58))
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
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun authError(error: Exception?): String {
        val firebaseError = error as? FirebaseAuthException
        val code = firebaseError?.errorCode ?: "UNKNOWN"
        val message = error?.localizedMessage ?: "لا توجد تفاصيل إضافية"

        return when (code) {
            "ERROR_EMAIL_ALREADY_IN_USE" ->
                "هذا البريد مسجل مسبقاً. جرّب تسجيل الدخول."

            "ERROR_INVALID_EMAIL" ->
                "صيغة البريد الإلكتروني غير صحيحة."

            "ERROR_WEAK_PASSWORD" ->
                "كلمة المرور ضعيفة. استخدم 6 أحرف أو أكثر."

            "ERROR_OPERATION_NOT_ALLOWED" ->
                "تسجيل البريد وكلمة المرور غير مفعّل في Firebase."

            "ERROR_NETWORK_REQUEST_FAILED" ->
                "تعذّر الاتصال. افحص الإنترنت وحاول مجدداً."

            "ERROR_TOO_MANY_REQUESTS" ->
                "محاولات كثيرة. انتظر قليلاً ثم أعد المحاولة."

            "ERROR_APP_NOT_AUTHORIZED" ->
                "تطبيق Android غير مخوّل في إعدادات Firebase."

            "ERROR_INVALID_API_KEY" ->
                "مفتاح Firebase غير صحيح."

            else ->
                "رمز الخطأ: $code\n$message"
        }
    }

    private fun showHome() {
        removeMessagesListener()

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

        content.addView(
            room("friends", "🎤 غرفة الأصدقاء", "غرفة دردشة عامة")
        )

        content.addView(
            room("saharat", "🌙 سهرات أشرف", "دردشة وتعارف")
        )

        content.addView(
            room("music", "🎵 عالم الموسيقى", "دردشة وترفيه")
        )

        content.addView(
            room("friends_hub", "💬 ملتقى الأصدقاء", "تواصل مع الأصدقاء")
        )

        content.addView(
            room("stars", "🌟 غرفة النجوم", "مكان للأصدقاء")
        )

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
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val navigation = LinearLayout(this)
        navigation.orientation = LinearLayout.HORIZONTAL
        navigation.setBackgroundColor(card)

        navigation.addView(
            button("🏠 الرئيسية") { showHome() },
            LinearLayout.LayoutParams(0, 58, 1f)
        )

        navigation.addView(
            button("💬 الرسائل") {
                showPage("الرسائل", "ستظهر محادثاتك هنا.")
            },
            LinearLayout.LayoutParams(0, 58, 1f)
        )

        navigation.addView(
            button("👤 حسابي") { showAccount() },
            LinearLayout.LayoutParams(0, 58, 1f)
        )

        root.addView(navigation)
        setContentView(root)
    }

    private fun showAccount() {
        removeMessagesListener()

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

    private fun room(
        roomId: String,
        name: String,
        description: String
    ): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(8, 8, 8, 8)
        box.setBackgroundColor(card)

        box.addView(text(name, 19f, gold))
        box.addView(text(description, 14f, muted))

        box.addView(button("🚪 دخول الغرفة") {
            showRoom(roomId, name)
        })

        box.addView(View(this), LinearLayout.LayoutParams(-1, 10))
        return box
    }

    private fun showRoom(roomId: String, roomName: String) {
        removeMessagesListener()

        val user = auth?.currentUser

        if (user == null) {
            showMessage("سجّل دخولك أولاً.")
            showLogin()
            return
        }

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(12, 12, 12, 8)
        root.setBackgroundColor(bg)

        root.addView(text("ASHRAF CHAT", 25f, gold))
        root.addView(text(roomName, 22f, gold))

        root.addView(
            text("💬 الدردشة النصية المباشرة", 15f, muted)
        )

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(card)

        val messages = LinearLayout(this)
        messages.orientation = LinearLayout.VERTICAL
        messages.setPadding(8, 8, 8, 8)

        scroll.addView(messages)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val composer = LinearLayout(this)
        composer.orientation = LinearLayout.HORIZONTAL
        composer.gravity = Gravity.CENTER_VERTICAL
        composer.setPadding(0, 8, 0, 8)

        val messageInput = EditText(this)
        messageInput.hint = "اكتب رسالتك هنا..."
        messageInput.setHintTextColor(Color.LTGRAY)
        messageInput.setTextColor(white)
        messageInput.textSize = 15f
        messageInput.setPadding(12, 8, 12, 8)
        messageInput.setBackgroundColor(card)
        messageInput.inputType =
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        messageInput.maxLines = 3
        messageInput.imeOptions = EditorInfo.IME_ACTION_SEND

        composer.addView(
            messageInput,
            LinearLayout.LayoutParams(0, 55, 1f)
        )

        val sendButton = button("إرسال") {
            sendRoomMessage(roomId, messageInput)
        }

        composer.addView(
            sendButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                55
            )
        )

        messageInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendRoomMessage(roomId, messageInput)
                true
            } else {
                false
            }
        }

        root.addView(composer)

        root.addView(button("⬅️ العودة للرئيسية") {
            showHome()
        })

        setContentView(root)

        messagesContainer = messages
        messagesScroll = scroll

        try {
            val ref = FirebaseDatabase
                .getInstance(databaseUrl)
                .getReference("rooms")
                .child(roomId)
                .child("messages")

            messagesRef = ref

            val listener = object : ChildEventListener {

                override fun onChildAdded(
                    snapshot: DataSnapshot,
                    previousChildName: String?
                ) {
                    val senderName =
                        snapshot.child("senderName").getValue(String::class.java)
                            ?: "عضو"

                    val messageText =
                        snapshot.child("text").getValue(String::class.java)
                            ?: return

                    val senderUid =
                        snapshot.child("senderUid").getValue(String::class.java)

                    addMessageToScreen(
                        senderName,
                        messageText,
                        senderUid == user.uid
                    )
                }

                override fun onChildChanged(
                    snapshot: DataSnapshot,
                    previousChildName: String?
                ) {
                }

                override fun onChildRemoved(snapshot: DataSnapshot) {
                }

                override fun onChildMoved(
                    snapshot: DataSnapshot,
                    previousChildName: String?
                ) {
                }

                override fun onCancelled(error: DatabaseError) {
                    showMessage("تعذر تحميل الرسائل: ${error.message}")
                }
            }

            messagesListener = listener

            ref.orderByChild("timestamp")
                .limitToLast(100)
                .addChildEventListener(listener)

        } catch (e: Exception) {
            showMessage("تعذر الاتصال بقاعدة البيانات: ${e.message}")
        }
    }

    private fun addMessageToScreen(
        senderName: String,
        messageText: String,
        isMine: Boolean
    ) {
        val container = messagesContainer ?: return
        val scroll = messagesScroll ?: return

        val messageBox = LinearLayout(this)
        messageBox.orientation = LinearLayout.VERTICAL
        messageBox.setPadding(10, 8, 10, 8)
        messageBox.setBackgroundColor(
            if (isMine) Color.rgb(55, 65, 85) else card
        )

        val nameColor = if (isMine) gold else Color.CYAN

        messageBox.addView(
            text(
                if (isMine) "أنت" else senderName,
                13f,
                nameColor
            )
        )

        messageBox.addView(
            text(messageText, 16f, white)
        )

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.setMargins(0, 5, 0, 5)
        container.addView(messageBox, params)

        scroll.post {
            scroll.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun sendRoomMessage(
        roomId: String,
        input: EditText
    ) {
        val user = auth?.currentUser

        if (user == null) {
            showMessage("يجب تسجيل الدخول لإرسال الرسائل.")
            return
        }

        val messageText = input.text.toString().trim()

        if (messageText.isBlank()) {
            showMessage("اكتب رسالة أولاً.")
            return
        }

        if (messageText.length > 1000) {
            showMessage("الرسالة طويلة. الحد الأقصى 1000 حرف.")
            return
        }

        val name = user.displayName
            ?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "عضو"

        try {
            val ref = FirebaseDatabase
                .getInstance(databaseUrl)
                .getReference("rooms")
                .child(roomId)
                .child("messages")
                .push()

            val message = HashMap<String, Any>()
            message["senderUid"] = user.uid
            message["senderName"] = name.take(40)
            message["text"] = messageText
            message["timestamp"] = System.currentTimeMillis()

            ref.setValue(message)
                .addOnSuccessListener {
                    input.text.clear()
                }
                .addOnFailureListener { error ->
                    showMessage("لم تُرسل الرسالة: ${error.message}")
                }

        } catch (e: Exception) {
            showMessage("حدث خطأ أثناء إرسال الرسالة.")
        }
    }

    private fun showPage(title: String, message: String) {
        removeMessagesListener()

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
        removeMessagesListener()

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
        removeMessagesListener()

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
