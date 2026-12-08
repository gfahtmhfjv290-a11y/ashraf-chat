package com.ashraf.chat

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import android.text.InputType
import android.content.Intent
import android.util.Base64
import java.io.ByteArrayOutputStream
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.*

class MainActivity : Activity() {

    private val bg = Color.rgb(18, 20, 35)
    private val card = Color.rgb(35, 39, 60)
    private val gold = Color.rgb(255, 195, 65)
    private val white = Color.WHITE
    private val muted = Color.LTGRAY

    private val ownerUid = "HDkmG2FSmMNuuUM7b3F1nFW7gjg2"
    private val databaseUrl =
        "https://ashraf-chat-6ccea-default-rtdb.europe-west1.firebasedatabase.app"

    private var auth: FirebaseAuth? = null
    private var messagesRef: DatabaseReference? = null
    private var messagesListener: ChildEventListener? = null
    private var messagesContainer: LinearLayout? = null
    private var messagesScroll: ScrollView? = null

    private var profileImageView: ImageView? = null
    private var selectedAvatarBase64: String? = null
    private var profileNameField: EditText? = null
    private val pickAvatarRequest = 2026

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            auth = FirebaseAuth.getInstance()
            if (auth?.currentUser != null) showHome() else showLogin()
        } catch (_: Exception) {
            showFirebaseError()
        }
    }

    private fun db(): FirebaseDatabase =
        FirebaseDatabase.getInstance(databaseUrl)

    private fun text(value: String, size: Float, color: Int): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            setPadding(12, 12, 12, 12)
        }

    private fun button(value: String, action: () -> Unit): TextView =
        text(value, 16f, white).apply {
            setBackgroundColor(card)
            isClickable = true
            setPadding(12, 16, 12, 16)
            setOnClickListener { action() }
        }

    private fun field(hintText: String, type: Int): EditText =
        EditText(this).apply {
            hint = hintText
            setHintTextColor(Color.LTGRAY)
            setTextColor(white)
            textSize = 16f
            inputType = type
            setSingleLine(true)
            setPadding(16, 12, 16, 12)
            setBackgroundColor(card)
        }

    private fun rootLayout(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(20, 20, 20, 20)
            setBackgroundColor(bg)
        }

    private fun gap(root: LinearLayout, height: Int = 12) {
        root.addView(View(this), LinearLayout.LayoutParams(-1, height))
    }

    private fun removeMessagesListener() {
        val ref = messagesRef
        val listener = messagesListener
        if (ref != null && listener != null) ref.removeEventListener(listener)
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
        root.addView(text("تحقق من إعداد Firebase واتصال الإنترنت ثم أعد المحاولة.", 16f, muted))
        root.addView(button("إعادة المحاولة") {
            try {
                auth = FirebaseAuth.getInstance()
                if (auth?.currentUser != null) showHome() else showLogin()
            } catch (_: Exception) {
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

        val email = field("البريد الإلكتروني",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val password = field("كلمة المرور",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)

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
                    } else showMessage(authError(task.exception))
                }
        }, LinearLayout.LayoutParams(-1, 56))

        gap(content)
        content.addView(button("نسيت كلمة المرور؟") {
            val mail = email.text.toString().trim()
            if (mail.isBlank()) {
                email.error = "اكتب بريدك الإلكتروني أولاً"
            } else {
                auth?.sendPasswordResetEmail(mail)?.addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) showMessage("تم إرسال رابط الاستعادة إلى بريدك.")
                    else showMessage(authError(task.exception))
                }
            }
        })

        gap(content, 20)
        content.addView(button("✨ إنشاء حساب جديد") { showRegister() })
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

        val name = field("الاسم الظاهر", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        val email = field("البريد الإلكتروني", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val password = field("كلمة المرور (6 أحرف على الأقل)", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        val confirm = field("تأكيد كلمة المرور", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)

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
            if (displayName.length > 40) {
                name.error = "الاسم يجب ألا يتجاوز 40 حرفاً"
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
                        val user = auth?.currentUser
                        if (user != null) {
                            val profile = UserProfileChangeRequest.Builder()
                                .setDisplayName(displayName)
                                .build()
                            user.updateProfile(profile).addOnCompleteListener {
                                db().getReference("profiles/${user.uid}/displayName")
                                    .setValue(displayName)
                                showMessage("تم إنشاء حسابك بنجاح ❤️")
                                showHome()
                            }
                        } else {
                            showMessage("تم إنشاء الحساب، أعد تسجيل الدخول.")
                            showLogin()
                        }
                    } else showMessage(authError(task.exception))
                }
        })

        gap(content)
        content.addView(button("⬅️ العودة لتسجيل الدخول") { showLogin() })
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun authError(error: Exception?): String {
        val firebaseError = error as? FirebaseAuthException
        val code = firebaseError?.errorCode ?: "UNKNOWN"
        val message = error?.localizedMessage ?: "لا توجد تفاصيل إضافية"
        return when (code) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> "هذا البريد مسجل مسبقاً. جرّب تسجيل الدخول."
            "ERROR_INVALID_EMAIL" -> "صيغة البريد الإلكتروني غير صحيحة."
            "ERROR_WEAK_PASSWORD" -> "كلمة المرور ضعيفة. استخدم 6 أحرف أو أكثر."
            "ERROR_OPERATION_NOT_ALLOWED" -> "تسجيل البريد وكلمة المرور غير مفعّل في Firebase."
            "ERROR_NETWORK_REQUEST_FAILED" -> "تعذّر الاتصال. افحص الإنترنت وحاول مجدداً."
            "ERROR_TOO_MANY_REQUESTS" -> "محاولات كثيرة. انتظر قليلاً ثم أعد المحاولة."
            "ERROR_APP_NOT_AUTHORIZED" -> "تطبيق Android غير مخوّل في إعدادات Firebase."
            "ERROR_INVALID_API_KEY" -> "مفتاح Firebase غير صحيح."
            else -> "رمز الخطأ: $code\n$message"
        }
    }

    private fun showHome() {
        removeMessagesListener()
        val user = auth?.currentUser
        if (user == null) {
            showLogin()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 18, 12, 12)
            setBackgroundColor(card)
        }

        header.addView(text("ASHRAF CHAT", 29f, gold))
        header.addView(text("أهلاً ${user.displayName ?: "بك"} في عالم أشرف شات ❤️", 17f, white))

        val gemsText = text("💎 رصيدك: جارٍ التحميل...", 17f, gold)
        header.addView(gemsText)

        db().getReference("profiles/${user.uid}/gems")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val gems = snapshot.getValue(Long::class.java) ?: 0L
                    gemsText.text = "💎 رصيدك: $gems جوهرة"
                }

                override fun onCancelled(error: DatabaseError) {
                    gemsText.text = "💎 تعذر تحميل الرصيد"
                }
            })

        if (user.uid == ownerUid) {
            header.addView(text("👑 حساب المالك", 15f, gold))
        }

        root.addView(header)

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 10, 12, 15)
        }

        content.addView(text("🏠 غرف أشرف شات", 23f, gold))

        content.addView(button("➕ إنشاء غرفة جديدة | 50,000 جوهرة") {
            showCreateRoom()
        })

        content.addView(button("💬 غرفة الدردشة") {
            showRoom("friends", "غرفة الدردشة")
        })

        content.addView(button("🎙️ المايكات والغرف الصوتية") {
            showMicrophones()
        })

        content.addView(room("friends", "🎤 غرفة الأصدقاء", "غرفة دردشة عامة"))
        content.addView(room("saharat", "🌙 سهرات أشرف", "دردشة وتعارف"))
        content.addView(room("music", "🎵 عالم الموسيقى", "دردشة وترفيه"))
        content.addView(room("friends_hub", "💬 ملتقى الأصدقاء", "تواصل مع الأصدقاء"))
        content.addView(room("stars", "🌟 غرفة النجوم", "مكان للأصدقاء"))

        content.addView(text("✨ خدمات التطبيق", 23f, gold))
        content.addView(button("👤 الملف الشخصي") { showAccount() })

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

        content.addView(button("⚙️ الإعدادات") { showSettings() })

        content.addView(button("ℹ️ حول تطبيق أشرف شات") {
            showAbout()
        })

        content.addView(button("🛡️ الدعم الفني - محادثة خاصة") {
            showSupportChat(user.uid, "الدعم الفني")
        })

        if (user.uid == ownerUid) {
            content.addView(button("📥 طلبات الدعم (للمالك)") {
                showSupportInbox()
            })
        }

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(card)
        }

        navigation.addView(button("🏠 الرئيسية") {
            showHome()
        }, LinearLayout.LayoutParams(0, 58, 1f))

        navigation.addView(button("💬 الدردشة") {
            showRoom("friends", "غرفة الدردشة")
        }, LinearLayout.LayoutParams(0, 58, 1f))

        navigation.addView(button("👤 حسابي") {
            showAccount()
        }, LinearLayout.LayoutParams(0, 58, 1f))

        root.addView(navigation)
        setContentView(root)
    }

    private fun showCreateRoom() {
        removeMessagesListener()
        val user = auth?.currentUser
        if (user == null) {
            showLogin()
            return
        }

        val root = rootLayout()
        root.addView(text("➕ إنشاء غرفة جديدة", 25f, gold))
        root.addView(text("تكلفة إنشاء الغرفة: 50,000 جوهرة", 18f, gold))

        val nameField = field("اكتب اسم الغرفة", InputType.TYPE_CLASS_TEXT)
        root.addView(nameField, LinearLayout.LayoutParams(-1, 58))

        val descriptionField = field("وصف الغرفة", InputType.TYPE_CLASS_TEXT)
        root.addView(descriptionField, LinearLayout.LayoutParams(-1, 58))

        root.addView(button("💎 التحقق من رصيدي") {
            db().getReference("profiles/${user.uid}/gems").get()
                .addOnSuccessListener { snapshot ->
                    val gems = snapshot.getValue(Long::class.java) ?: 0L
                    if (gems < 50000L) {
                        showMessage("رصيدك غير كافٍ. تحتاج 50,000 جوهرة.")
                    } else {
                        showMessage("رصيدك يكفي، لكن إنشاء الغرفة والخصم الآمن لم يتم تفعيله بعد.")
                    }
                }
                .addOnFailureListener {
                    showMessage("تعذر قراءة رصيدك.")
                }
        })

        root.addView(text(
            "إنشاء الغرف والخصم الفعلي يحتاجان إعداد حماية Firebase أولاً.",
            14f,
            muted
        ))

        root.addView(button("⬅️ رجوع") { showHome() })
        setContentView(root)
    }

    private fun showMicrophones() {
        removeMessagesListener()
        val root = rootLayout()

        root.addView(text("🎙️ المايكات والغرف الصوتية", 25f, gold))
        root.addView(text("اختر المايك الذي تريد استخدامه", 17f, white))

        for (number in 1..4) {
            root.addView(button("🎤 المايك رقم $number") {
                showMessage("سيتم تفعيل المايك عند ربط خدمة الصوت المباشر.")
            })
        }

        root.addView(text(
            "هذه واجهة المايكات حالياً. تشغيل الصوت الحقيقي يحتاج ربط خدمة محادثة صوتية.",
            14f,
            muted
        ))

        root.addView(button("💬 الانتقال إلى غرفة الدردشة") {
            showRoom("friends", "غرفة الدردشة")
        })

        root.addView(button("⬅️ العودة للرئيسية") { showHome() })
        setContentView(root)
    }

    private fun showAbout() {
        removeMessagesListener()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(12, 12, 12, 8)
        }

        root.addView(text("ASHRAF CHAT", 27f, gold))
        root.addView(text("ℹ️ حول تطبيق أشرف شات", 23f, gold))

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 16)
        }

        val sections = listOf(
            "🌟 مرحباً بك في ASHRAF CHAT" to
                "تطبيق أشرف شات مجتمع عربي للتواصل والدردشة والترفيه، يجمع الأصدقاء في مكان واحد.",

            "💬 المحادثات والتواصل" to
                "يوفر التطبيق محادثات نصية داخل الغرف ومحادثة خاصة مع الدعم الفني. ونعمل على تطوير الرسائل الخاصة والصور والملصقات والرسائل الصوتية.",

            "🏠 غرف الدردشة" to
                "يمكنك الدخول إلى غرفة الأصدقاء، سهرات أشرف، عالم الموسيقى، ملتقى الأصدقاء، وغرفة النجوم. الغرف الحالية تدعم الدردشة النصية المباشرة.",

            "➕ إنشاء غرفة جديدة" to
                "يمكن للمستخدم طلب إنشاء غرفة جديدة مقابل 50,000 جوهرة. سيتم تفعيل إنشاء الغرف والخصم بعد إعداد نظام الجواهر والحماية في قاعدة البيانات.",

            "🎙️ المايكات والغرف الصوتية" to
                "نعمل على إضافة المايكات والغرف الصوتية المباشرة حتى يتمكن الأصدقاء من التحدث بالصوت. واجهة المايكات موجودة حالياً، أما الصوت المباشر فيحتاج إلى ربط خدمة صوتية.",

            "🎁 الهدايا والجواهر" to
                "🌹 الوردة: 10 جواهر\n❤️ القلب: 50 جوهرة\n💎 الألماسة: 100 جوهرة\n👑 التاج: 500 جوهرة\n🏆 الكأس: 1,000 جوهرة\n🚗 السيارة: 5,000 جوهرة.",

            "💎 المكافآت اليومية" to
                "المكافأة المخطط لها للمستخدم العادي 300 جوهرة يومياً، وللمالك 100,000 جوهرة يومياً، مع استلام يدوي مرة واحدة يومياً. يحتاج النظام إلى تفعيل وربط آمن بقاعدة البيانات.",

            "🏅 المستويات والإنجازات" to
                "نعمل على إضافة مستويات وألقاب وشارات وإنجازات وترتيب للمستخدمين حسب النشاط.",

            "👤 الملف الشخصي" to
                "يمكنك تعديل اسمك الظاهر واختيار صورة شخصية وحفظ بيانات ملفك الشخصي.",

            "🛡️ الإدارة والحماية" to
                "المالك هو صاحب الصلاحيات الإدارية العليا، وتكون صلاحيات مشرفي الغرف محدودة بالغرف المخصصة لهم. نعمل على تطوير أدوات البلاغات والحماية والإدارة.",

            "🛠️ الدعم الفني" to
                "يمكنك التواصل مع إدارة التطبيق من خلال محادثة الدعم الفني الخاصة وإرسال استفساراتك ومشكلاتك.",

            "❤️ رؤيتنا" to
                "نسعى إلى بناء مجتمع عربي ممتع وآمن يجمع الأصدقاء ويوفر تجربة تواصل مميزة مع تطوير مستمر."
        )

        for ((heading, description) in sections) {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(10, 8, 10, 8)
                setBackgroundColor(card)
            }

            box.addView(text(heading, 18f, gold))
            box.addView(text(description, 15f, white).apply {
                gravity = Gravity.START
                textDirection = View.TEXT_DIRECTION_RTL
            })

            val params = LinearLayout.LayoutParams(-1, -2)
            params.setMargins(0, 5, 0, 5)
            content.addView(box, params)
        }

        content.addView(text(
            "ASHRAF CHAT\nأصدقاء • تواصل • متعة • هدايا\n© جميع الحقوق محفوظة لـ ASHRAF CHAT",
            15f,
            gold
        ))

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(button("⬅️ العودة للرئيسية") { showHome() })
        setContentView(root)
    }

    private fun showAccount() {
        removeMessagesListener()
        val user = auth?.currentUser
        if (user == null) {
            showLogin()
            return
        }

        selectedAvatarBase64 = null
        val root = rootLayout()
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        content.addView(text("👤 الملف الشخصي", 27f, gold))

        val avatar = ImageView(this).apply {
            setBackgroundColor(card)
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(android.R.drawable.ic_menu_camera)
            setPadding(12, 12, 12, 12)
        }

        profileImageView = avatar
        val avatarParams = LinearLayout.LayoutParams(170, 170)
        avatarParams.gravity = Gravity.CENTER
        content.addView(avatar, avatarParams)

        gap(content, 8)
        content.addView(button("📷 اختيار صورة من الهاتف") {
            openAvatarPicker()
        })

        gap(content, 12)
        content.addView(text("الاسم الظاهر", 15f, muted))

        val nameField = field(
            "اكتب اسمك الظاهر",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        )
        nameField.setText(user.displayName ?: "")
        profileNameField = nameField
        content.addView(nameField, LinearLayout.LayoutParams(-1, 58))

        gap(content, 8)
        content.addView(text(user.email ?: "", 15f, muted))
        gap(content, 16)

        content.addView(button("💾 حفظ التعديلات") {
            saveProfile(user.uid)
        })

        gap(content)
        content.addView(button("🚪 تسجيل الخروج") {
            auth?.signOut()
            selectedAvatarBase64 = null
            showMessage("تم تسجيل الخروج.")
            showLogin()
        })

        gap(content)
        content.addView(button("⬅️ العودة للرئيسية") {
            profileImageView = null
            profileNameField = null
            showHome()
        })

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        db().getReference("profiles/${user.uid}")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (auth?.currentUser?.uid != user.uid) return

                    val savedName = snapshot.child("displayName")
                        .getValue(String::class.java)
                    if (!savedName.isNullOrBlank() && nameField.text.isNullOrBlank()) {
                        nameField.setText(savedName)
                    }

                    val savedAvatar = snapshot.child("avatarBase64")
                        .getValue(String::class.java)
                    if (!savedAvatar.isNullOrBlank()) {
                        selectedAvatarBase64 = savedAvatar
                        showAvatar(savedAvatar)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    showMessage("تعذر تحميل بيانات الملف الشخصي: ${error.message}")
                }
            })
    }

    private fun openAvatarPicker() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        try {
            startActivityForResult(
                Intent.createChooser(intent, "اختر صورتك الشخصية"),
                pickAvatarRequest
            )
        } catch (_: Exception) {
            showMessage("تعذر فتح معرض الصور في هذا الهاتف.")
        }
    }

    @Deprecated("Deprecated")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode != pickAvatarRequest || resultCode != RESULT_OK) return
        val uri = data?.data ?: return

        try {
            val original = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            }

            if (original == null) {
                showMessage("لم أتمكن من قراءة الصورة. جرّب صورة أخرى.")
                return
            }

            val maxSide = 256
            val scale = minOf(
                maxSide.toFloat() / original.width,
                maxSide.toFloat() / original.height,
                1f
            )

            val resized = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else original

            var quality = 75
            var bytes: ByteArray

            do {
                val output = ByteArrayOutputStream()
                resized.compress(Bitmap.CompressFormat.JPEG, quality, output)
                bytes = output.toByteArray()
                quality -= 10
            } while (bytes.size > 100 * 1024 && quality >= 25)

            if (bytes.size > 100 * 1024) {
                showMessage("الصورة كبيرة جداً. اختر صورة أصغر.")
                return
            }

            selectedAvatarBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            showAvatar(selectedAvatarBase64!!)
            showMessage("تم اختيار الصورة. اضغط حفظ التعديلات لتثبيتها.")
        } catch (error: Exception) {
            showMessage("تعذر تجهيز الصورة: ${error.localizedMessage}")
        }
    }

    private fun showAvatar(encoded: String) {
        try {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bitmap != null) {
                profileImageView?.setPadding(0, 0, 0, 0)
                profileImageView?.setImageBitmap(bitmap)
            }
        } catch (_: Exception) {
            showMessage("تعذر عرض الصورة المحفوظة.")
        }
    }

    private fun saveProfile(uid: String) {
        val user = auth?.currentUser
        if (user == null || user.uid != uid) {
            showMessage("انتهت جلسة الدخول. سجّل الدخول من جديد.")
            showLogin()
            return
        }

        val newName = profileNameField?.text?.toString()?.trim().orEmpty()
        if (newName.isBlank()) {
            profileNameField?.error = "اكتب الاسم الظاهر"
            return
        }
        if (newName.length > 40) {
            profileNameField?.error = "الاسم يجب ألا يتجاوز 40 حرفاً"
            return
        }

        val updates = hashMapOf<String, Any>("displayName" to newName)
        selectedAvatarBase64?.let { updates["avatarBase64"] = it }

        db().getReference("profiles/$uid").updateChildren(updates)
            .addOnSuccessListener {
                val profile = UserProfileChangeRequest.Builder()
                    .setDisplayName(newName)
                    .build()

                user.updateProfile(profile).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        selectedAvatarBase64 = null
                        showMessage("تم حفظ الملف الشخصي بنجاح ❤️")
                    } else {
                        showMessage("تم حفظ بيانات الملف، لكن تعذر تحديث اسم الحساب.")
                    }
                }
            }
            .addOnFailureListener { error ->
                showMessage("تعذر حفظ التعديلات: ${error.message}")
            }
    }

    private fun room(roomId: String, name: String, description: String): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 8)
            setBackgroundColor(card)
        }
        box.addView(text(name, 19f, gold))
        box.addView(text(description, 14f, muted))
        box.addView(button("🚪 دخول الغرفة") { showRoom(roomId, name) })
        box.addView(View(this), LinearLayout.LayoutParams(-1, 10))
        return box
    }

    private fun showRoom(roomId: String, roomName: String) {
        val user = auth?.currentUser
        if (user == null) {
            showMessage("سجّل دخولك أولاً.")
            showLogin()
            return
        }

        showMessageScreen(
            title = roomName,
            subtitle = "💬 الدردشة النصية المباشرة",
            path = "rooms/$roomId/messages",
            backAction = { showHome() },
            sendAction = { input ->
                sendMessageAtPath("rooms/$roomId/messages", input)
            }
        )
    }

    private fun showSupportChat(conversationUid: String, targetName: String) {
        val user = auth?.currentUser
        if (user == null) {
            showMessage("سجّل دخولك أولاً.")
            showLogin()
            return
        }

        val isOwner = user.uid == ownerUid
        if (isOwner && conversationUid.isBlank()) {
            showMessage("لم يتم تحديد المستخدم.")
            return
        }
        if (!isOwner && conversationUid != user.uid) {
            showMessage("لا يمكنك فتح محادثة مستخدم آخر.")
            return
        }

        showMessageScreen(
            title = "🛡️ الدعم الفني الخاص",
            subtitle = if (isOwner) "محادثة مع: $targetName"
                else "هذه محادثتك الخاصة مع إدارة أشرف شات",
            path = "support/$conversationUid/messages",
            backAction = {
                if (isOwner) showSupportInbox() else showHome()
            },
            sendAction = { input ->
                sendMessageAtPath("support/$conversationUid/messages", input)
            }
        )
    }

    private fun showMessageScreen(
        title: String,
        subtitle: String,
        path: String,
        backAction: () -> Unit,
        sendAction: (EditText) -> Unit
    ) {
        removeMessagesListener()
        val user = auth?.currentUser ?: return

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 8)
            setBackgroundColor(bg)
        }

        root.addView(text("ASHRAF CHAT", 25f, gold))
        root.addView(text(title, 22f, gold))
        root.addView(text(subtitle, 14f, muted))

        val scroll = ScrollView(this).apply { setBackgroundColor(card) }
        val messages = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 8)
        }

        scroll.addView(messages)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 8, 0, 8)
        }

        val input = EditText(this).apply {
            hint = "اكتب رسالتك هنا..."
            setHintTextColor(Color.LTGRAY)
            setTextColor(white)
            textSize = 15f
            setPadding(12, 8, 12, 8)
            setBackgroundColor(card)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            maxLines = 3
            imeOptions = EditorInfo.IME_ACTION_SEND
        }

        composer.addView(input, LinearLayout.LayoutParams(0, 55, 1f))
        composer.addView(button("إرسال") { sendAction(input) })

        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendAction(input)
                true
            } else false
        }

        root.addView(composer)
        root.addView(button("⬅️ رجوع") { backAction() })
        setContentView(root)

        messagesContainer = messages
        messagesScroll = scroll

        val ref = db().getReference(path)
        messagesRef = ref

        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val senderName = snapshot.child("senderName")
                    .getValue(String::class.java) ?: "عضو"
                val messageText = snapshot.child("text")
                    .getValue(String::class.java) ?: return
                val senderUid = snapshot.child("senderUid")
                    .getValue(String::class.java)

                addMessageToScreen(senderName, messageText, senderUid == user.uid)
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}

            override fun onCancelled(error: DatabaseError) {
                showMessage("تعذر تحميل الرسائل: ${error.message}")
            }
        }

        messagesListener = listener
        ref.orderByChild("timestamp").limitToLast(100)
            .addChildEventListener(listener)
    }

    private fun addMessageToScreen(
        senderName: String,
        messageText: String,
        isMine: Boolean
    ) {
        val container = messagesContainer ?: return
        val scroll = messagesScroll ?: return

        val messageBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 8, 10, 8)
            setBackgroundColor(if (isMine) Color.rgb(55, 65, 85) else card)
        }

        messageBox.addView(
            text(if (isMine) "أنت" else senderName, 13f,
                if (isMine) gold else Color.CYAN)
        )
        messageBox.addView(text(messageText, 16f, white))

        val params = LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT)
        params.setMargins(0, 5, 0, 5)
        container.addView(messageBox, params)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun sendMessageAtPath(path: String, input: EditText) {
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

        val name = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@") ?: "عضو"

        val message = hashMapOf<String, Any>(
            "senderUid" to user.uid,
            "senderName" to name.take(40),
            "text" to messageText,
            "timestamp" to System.currentTimeMillis()
        )

        db().getReference(path).push().setValue(message)
            .addOnSuccessListener { input.text.clear() }
            .addOnFailureListener { error ->
                showMessage("لم تُرسل الرسالة: ${error.message}")
            }
    }

    private fun showSupportInbox() {
        removeMessagesListener()
        val user = auth?.currentUser
        if (user?.uid != ownerUid) {
            showMessage("هذه الصفحة مخصصة لمالك التطبيق فقط.")
            showHome()
            return
        }

        val root = rootLayout()
        root.addView(text("📥 طلبات الدعم الخاصة", 25f, gold))
        root.addView(text("اختر مستخدماً لفتح محادثته والرد عليه", 15f, muted))

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(button("🔄 تحديث القائمة") { showSupportInbox() })
        root.addView(button("⬅️ العودة للرئيسية") { showHome() })
        setContentView(root)

        db().getReference("support")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    list.removeAllViews()
                    var found = false

                    for (conversation in snapshot.children) {
                        val targetUid = conversation.key ?: continue
                        val messages = conversation.child("messages")
                        if (!messages.exists()) continue
                        found = true

                        var latest: DataSnapshot? = null
                        for (message in messages.children) latest = message

                        val latestName = latest?.child("senderName")
                            ?.getValue(String::class.java) ?: "مستخدم"
                        val preview = latest?.child("text")
                            ?.getValue(String::class.java) ?: "لا توجد رسالة"

                        list.addView(button("👤 $latestName\n$preview") {
                            showSupportChat(targetUid, latestName)
                        })
                        gap(list, 8)
                    }

                    if (!found) {
                        list.addView(text("لا توجد طلبات دعم حتى الآن.", 17f, white))
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    showMessage("تعذر تحميل طلبات الدعم: ${error.message}")
                }
            })
    }

    private fun showPage(title: String, message: String) {
        removeMessagesListener()
        val root = rootLayout()
        root.gravity = Gravity.CENTER
        root.addView(text("ASHRAF CHAT", 25f, gold))
        root.addView(text(title, 24f, gold))
        root.addView(text(message, 17f, white))
        root.addView(button("⬅️ العودة للرئيسية") { showHome() })
        setContentView(root)
    }

    private fun showSettings() {
        removeMessagesListener()
        val root = rootLayout()
        root.addView(text("⚙️ إعدادات التطبيق", 25f, gold))

        val vibration = CheckBox(this).apply {
            text = "تشغيل الاهتزاز"
            setTextColor(white)
            isChecked = true
        }
        root.addView(vibration)

        val sound = CheckBox(this).apply {
            text = "تشغيل الأصوات"
            setTextColor(white)
            isChecked = true
        }
        root.addView(sound)

        root.addView(button("👤 حسابي وتسجيل الخروج") { showAccount() })
        root.addView(button("⬅️ العودة للرئيسية") { showHome() })
        setContentView(root)
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}

