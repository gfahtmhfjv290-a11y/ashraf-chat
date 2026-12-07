
package com.ashraf.chat

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Intent
import android.net.Uri

class MainActivity : Activity() {

    private val bg = Color.rgb(18, 20, 35)
    private val card = Color.rgb(35, 39, 60)
    private val gold = Color.rgb(255, 195, 65)
    private val white = Color.WHITE
    private val muted = Color.LTGRAY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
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

        content.addView(
            button("➕ إنشاء غرفة جديدة | 50,000 جوهرة") {
                showPage(
                    "إنشاء غرفة جديدة",
                    "إنشاء الغرفة يحتاج ربط حسابك ونظام الجواهر بالخادم."
                )
            }
        )

        content.addView(room("🎤 غرفة الأصدقاء", "غرفة دردشة عامة"))
        content.addView(room("🌙 سهرات أشرف", "دردشة وتعارف"))
        content.addView(room("🎵 عالم الموسيقى", "دردشة وترفيه"))
        content.addView(room("💬 ملتقى الأصدقاء", "تواصل مع الأصدقاء"))
        content.addView(room("🌟 غرفة النجوم", "مكان للأصدقاء"))

        content.addView(text("✨ خدمات التطبيق", 23f, gold))

        content.addView(button("👤 الملف الشخصي") {
            showPage("الملف الشخصي", "هنا ستظهر صورتك واسمك ومستواك ورصيدك.")
        })

        content.addView(button("💌 الرسائل والأصدقاء") {
            showPage("الرسائل والأصدقاء", "هنا ستظهر محادثاتك وقائمة أصدقائك.")
        })

        content.addView(button("🎁 الهدايا والجواهر") {
            showPage("الهدايا والجواهر", "هنا ستظهر الهدايا ورصيد الجواهر.")
        })

        content.addView(button("🏆 المستويات والترتيب") {
            showPage("المستويات والترتيب", "هنا ستظهر المستويات وقائمة المتصدرين.")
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

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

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
            button("👤 حسابي") {
                showPage("حسابي", "هنا ستظهر معلومات حسابك.")
            },
            LinearLayout.LayoutParams(0, 58, 1f)
        )

        root.addView(navigation)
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
                "هذه واجهة الغرفة التجريبية. الدردشة والصوت يحتاجان خادماً."
            )
        })

        val space = View(this)
        box.addView(
            space,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 10
            )
        )

        return box
    }

    private fun showPage(title: String, message: String) {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER
        root.setPadding(20, 20, 20, 20)
        root.setBackgroundColor(bg)

        root.addView(text("ASHRAF CHAT", 25f, gold))
        root.addView(text(title, 24f, gold))
        root.addView(text(message, 17f, white))

        root.addView(button("⬅️ العودة للرئيسية") {
            showHome()
        })

        setContentView(root)
    }

    private fun showSettings() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(20, 20, 20, 20)
        root.setBackgroundColor(bg)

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
        intent.putExtra(Intent.EXTRA_SUBJECT, "دعم تطبيق ASHRAF CHAT")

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
