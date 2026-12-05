package com.android10pro

import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import rikka.shizuku.Shizuku
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

class Opt(val icon: String, val title: String, val run: String, val undo: String?)

class MainActivity : Activity() {
  private val BLUE = Color.parseColor("#22B8FF"); private val BG = Color.parseColor("#0A0D12"); private val CARD = Color.parseColor("#121822")
  private lateinit var status: TextView; private lateinit var out: TextView; private lateinit var hist: TextView
  private val prefs by lazy { getSharedPreferences("a10", MODE_PRIVATE) }

  private val ANIM = "settings put global window_animation_scale 0.5; settings put global transition_animation_scale 0.5; settings put global animator_duration_scale 0.5"
  private val ANIM_OFF = "settings put global window_animation_scale 1; settings put global transition_animation_scale 1; settings put global animator_duration_scale 1"
  private val FF = listOf("com.dts.freefireth", "com.dts.freefiremax")
  private val opts = listOf(
    Opt("🚀", "Otimizar desempenho", "$ANIM; cmd package compile -m speed-profile -a", ANIM_OFF),
    Opt("🧹", "Limpeza de temporários", "pm trim-caches 999G", null),
    Opt("🎮", "Modo Gamer", "cmd notification set_dnd priority; $ANIM; am kill-all", "cmd notification set_dnd off; $ANIM_OFF"),
    Opt("⚡", "Resposta ao toque", "settings put secure long_press_timeout 300; settings put secure multi_press_timeout 250", "settings put secure long_press_timeout 400; settings put secure multi_press_timeout 300"),
    Opt("📱", "Apps em segundo plano", "am kill-all", null),
    Opt("🔋", "Economia inteligente", "settings put global low_power 1", "settings put global low_power 0"),
    Opt("🌡️", "Monitorar temperatura", "dumpsys battery | grep -E 'temperature|level'", null),
    Opt("🧠", "Gerenciar RAM", "am kill-all; head -3 /proc/meminfo", null),
    Opt("🎯", "Otimização Free Fire", FF.joinToString("; ") { "cmd game mode performance $it; cmd package compile -m speed-profile -f $it" } + "; am kill-all; cmd notification set_dnd priority",
      FF.joinToString("; ") { "cmd game mode standard $it" } + "; cmd notification set_dnd off"),
    Opt("📶", "Otimizar conexão", "settings put global private_dns_mode hostname; settings put global private_dns_specifier one.one.one.one", "settings put global private_dns_mode opportunistic"),
    Opt("🔍", "Diagnóstico completo", "getprop ro.product.model; getprop ro.build.version.release; dumpsys battery | grep -E 'level|temperature|health'; head -3 /proc/meminfo; df -h /data", null),
  )

  override fun onCreate(b: Bundle?) {
    super.onCreate(b)
    val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 48, 32, 48); setBackgroundColor(BG) }
    root.addView(text("ANDROID 10 PRO", 30f, BLUE, true).apply { gravity = Gravity.CENTER; setShadowLayer(18f, 0f, 0f, BLUE) })
    status = text("", 14f, Color.LTGRAY); root.addView(status)
    root.addView(button("ATIVAR OTIMIZAÇÃO", true) { exec("Ativar otimização", "id; pm trim-caches 999G; am kill-all; $ANIM; head -3 /proc/meminfo") })
    opts.forEach { o ->
      val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
      row.addView(button("${o.icon} ${o.title}") { exec(o.title, o.run) }, LinearLayout.LayoutParams(0, -2, 1f))
      o.undo?.let { u -> row.addView(button("↺") { exec("Desfazer: ${o.title}", u) }) }
      root.addView(row)
    }
    root.addView(button("🛠️ Restaurar configurações padrão") { exec("Restaurar padrão", opts.mapNotNull { it.undo }.joinToString("; ")) })
    out = text("Resultado aparece aqui.", 12f, Color.parseColor("#7CFFB2")).apply { typeface = Typeface.MONOSPACE }
    root.addView(out)
    root.addView(text("HISTÓRICO", 16f, BLUE, true))
    hist = text(prefs.getString("h", "Nenhuma otimização ainda.")!!, 12f, Color.GRAY); root.addView(hist)
    setContentView(ScrollView(this).apply { setBackgroundColor(BG); addView(root) })
    Shizuku.addRequestPermissionResultListener { _, _ -> refresh() }
    refresh()
  }

  private fun ready(): Boolean = try { Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (e: Throwable) { false }

  private fun refresh() {
    status.text = try {
      when {
        !Shizuku.pingBinder() -> "Shizuku: ⛔ não iniciado (abra o Shizuku e inicie o serviço)"
        Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> "Shizuku: ⚠️ sem autorização (toque em um botão para autorizar)"
        else -> "Shizuku: ✅ conectado e autorizado"
      }
    } catch (e: Throwable) { "Shizuku: ⛔ não instalado" }
  }

  private fun exec(title: String, cmd: String) {
    if (!ready()) {
      try { if (Shizuku.pingBinder()) Shizuku.requestPermission(1) else toast("Inicie o Shizuku primeiro.") } catch (e: Throwable) { toast("Shizuku não está instalado.") }
      refresh(); return
    }
    out.text = "⏳ Executando: $title..."
    thread {
      val result = try {
        val m = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java).apply { isAccessible = true }
        val p = m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
        val o = p.inputStream.bufferedReader().readText(); val e = p.errorStream.bufferedReader().readText(); p.waitFor()
        (o + (if (e.isNotBlank()) "\n⚠️ Android recusou: $e" else "")).ifBlank { "✅ Concluído" }
      } catch (e: Throwable) { "❌ Erro: ${e.cause?.message ?: e.message}" }
      runOnUiThread {
        out.text = "$title\n$result"
        val line = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")).format(Date()) + " · $title" + (if (result.contains("❌") || result.contains("⚠️")) " (com avisos)" else " ✓")
        val h = line + "\n" + (prefs.getString("h", "") ?: "").lines().take(40).joinToString("\n")
        prefs.edit().putString("h", h).apply(); hist.text = h
      }
    }
  }

  private fun text(s: String, size: Float, c: Int, bold: Boolean = false) = TextView(this).apply {
    text = s; textSize = size; setTextColor(c); setPadding(8, 16, 8, 16); if (bold) typeface = Typeface.DEFAULT_BOLD }

  private fun button(s: String, big: Boolean = false, f: () -> Unit) = Button(this).apply {
    text = s; isAllCaps = false; textSize = if (big) 20f else 14f; setTextColor(if (big) BG else Color.WHITE)
    background = GradientDrawable().apply { cornerRadius = 24f; setColor(if (big) BLUE else CARD); setStroke(2, BLUE) }
    setPadding(24, if (big) 48 else 24, 24, if (big) 48 else 24); setOnClickListener { f() }
    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 10, 0, 10) }
  }

  private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
