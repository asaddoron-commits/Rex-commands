package com.rex.commands

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var bubbleView: Button? = null
    private var panelView: LinearLayout? = null

    private val commands = listOf(
        Cmd("/vget", "телепорт авто к себе", "тачка авто машина тс"),
        Cmd("/vtp", "телепорт к своему авто", "тачка авто машина тс"),
        Cmd("/fixcar", "починить авто", "тачка авто ремонт"),
        Cmd("/flip", "перевернуть авто на колёса", "тачка авто перевернуть"),
        Cmd("/spcars", "заспавнить весь транспорт", "тачка авто спавн"),
        Cmd("/veh", "выдать временное авто", "тачка авто выдача"),
        Cmd("/money", "выдать вирты игроку", "деньги вирты кэш бабки"),
        Cmd("/giveallcash", "выдать вирты всем", "деньги вирты всем"),
        Cmd("/givedonate", "выдать донат-валюту", "деньги донат bc"),
        Cmd("/ban", "заблокировать аккаунт", "бан наказание"),
        Cmd("/jail", "посадить в деморган", "деморган тюрьма"),
        Cmd("/mute", "выдать мут чата", "мут чат")
    )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundCompat()
        showBubble()
    }

    private fun startForegroundCompat() {
        val channelId = "rex_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, "Rex Commands Overlay", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION") Notification.Builder(this)
        }.setContentTitle("Rex Commands активно")
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .build()
        startForeground(1, notif)
    }

    private fun showBubble() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 320
        }

        val btn = Button(this).apply {
            text = "CMD"
            setBackgroundColor(Color.parseColor("#1D4ED8"))
            setTextColor(Color.WHITE)
            setOnClickListener { togglePanel() }
        }
        bubbleView = btn
        windowManager.addView(btn, params)
    }

    private fun togglePanel() {
        if (panelView != null) {
            windowManager.removeView(panelView)
            panelView = null
            return
        }

        val params = WindowManager.LayoutParams(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            (resources.displayMetrics.heightPixels * 0.55).toInt(),
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F8FAFC"))
            setPadding(24, 24, 24, 24)
        }

        val search = EditText(this).apply {
            hint = "Ключ: тачка, деньги, бан..."
            setTextColor(Color.BLACK)
        }

        val listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun render(query: String) {
            listContainer.removeAllViews()
            val q = query.trim().lowercase()
            val matches = if (q.isEmpty()) commands else commands.filter {
                it.cmd.lowercase().contains(q) || it.desc.lowercase().contains(q) || it.tags.contains(q)
            }
            for (item in matches) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, 14, 0, 14)
                    setOnClickListener {
                        val inserted = CommandInsertService.instance?.insertCommand("${item.cmd} ") == true
                        if (!inserted) {
                            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("cmd", "${item.cmd} "))
                            Toast.makeText(this@FloatingOverlayService, "Скопировано: ${item.cmd}", Toast.LENGTH_SHORT).show()
                        }
                        togglePanel()
                    }
                }
                val cmdTv = TextView(this).apply {
                    text = item.cmd
                    setTextColor(Color.parseColor("#0F172A"))
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.45f)
                }
                val descTv = TextView(this).apply {
                    text = item.desc
                    setTextColor(Color.parseColor("#475569"))
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.55f)
                }
                row.addView(cmdTv)
                row.addView(descTv)
                listContainer.addView(row)
            }
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = render(s?.toString().orEmpty())
            override fun afterTextChanged(s: Editable?) = Unit
        })

        val scroll = ScrollView(this).apply { addView(listContainer) }
        val closeBtn = Button(this).apply {
            text = "Закрыть"
            setOnClickListener { togglePanel() }
        }

        root.addView(search)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(closeBtn)

        render("")
        panelView = root
        windowManager.addView(root, params)
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    override fun onDestroy() {
        panelView?.let { runCatching { windowManager.removeView(it) } }
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        super.onDestroy()
    }

    private data class Cmd(val cmd: String, val desc: String, val tags: String)
}
