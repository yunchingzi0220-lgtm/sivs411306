package com.example.gyroquiz

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.hardware.*
import android.os.Bundle
import android.view.*

class MainActivity : Activity(), SensorEventListener {
    data class Q(val t: String, val o: List<String>, val i: Int)
    private val bank = listOf(
        Q("手機太亮會發生什麼事？", listOf("手機變重", "比較耗電", "手機變輕"), 1),
        Q("手指往外撥開螢幕會？", listOf("放大圖片", "縮小圖片", "關閉手機"), 0),
        Q("想要健康，建議每天走？", listOf("10步", "100步", "10,000步"), 2),
        Q("計步器靠什麼感應？", listOf("手電筒", "加速感應器", "喇叭"), 1),
        Q("哪一個不是手機功能？", listOf("打電話", "玩遊戲", "幫忙洗衣服"), 2),
        Q("正方形的邊長要？", listOf("隨便長", "四邊一樣長", "兩邊長兩邊短"), 1),
        Q("畫面卡住動不了叫？", listOf("睡覺", "當機", "跳舞"), 1),
        Q("手機設密碼是為了？", listOf("保護隱私", "練習打字", "比較漂亮"), 0),
        Q("獲得勳章代表？", listOf("手機壞了", "要付錢了", "完成目標獎勵"), 2),
        Q("電腦的大腦是？", listOf("CPU", "電池", "外殼"), 0)
    )
    private var cur = 0; private var score = 0; private var pnlty = 0L; private var lockS = 0L
    private var bX = 0f; private var bY = 0f; private var rX = 0f; private var rY = 0f; private var cal = true
    private val rs = mutableListOf<RectF>(); private val cb = RectF(); private var sm: SensorManager? = null
    private var opts = listOf<String>(); private var ans = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        next()
        setContentView(object : View(this) {
            override fun onDraw(c: Canvas) {
                val now = System.currentTimeMillis(); val isP = now < pnlty; val w = width.toFloat(); val h = height.toFloat()
                if (rs.isEmpty() && w > 0) {
                    bX = w/2; bY = h/2; cb.set(bX-250, h-250, bX+250, h-150)
                    repeat(3) { i -> rs.add(RectF(bX-400, 500f+i*190, bX+400, 660f+i*190)) }
                }
                c.drawColor(if (isP && (now/200)%2 == 0L) 0xFF550000.toInt() else 0xFF121212.toInt())
                val p = Paint().apply { isAntiAlias = true; textAlign = Paint.Align.CENTER }
                p.textSize = 45f; p.color = Color.YELLOW; c.drawText("Score: $score", w/2, 120f, p)

                // 答錯提示字元
                if (isP) {
                    p.color = Color.RED; p.textSize = 40f; p.typeface = Typeface.DEFAULT_BOLD
                    c.drawText("❌ -50 分！感應器鎖定中...", w/2, 180f, p)
                }

                p.textSize = 50f; p.color = -1; p.typeface = Typeface.DEFAULT; c.drawText(bank[cur].t, w/2, 380f, p)
                opts.forEachIndexed { i, s ->
                    val r = rs[i]; val hov = r.contains(bX, bY)
                    p.color = if (isP) 0xFF333333.toInt() else if (hov) Color.YELLOW else 0xFF444444.toInt()
                    c.drawRoundRect(r, 20f, 20f, p)
                    p.color = if (hov && !isP) -16777216 else -1; p.textSize = 40f
                    c.drawText(s, r.centerX(), r.centerY()+15, p)
                }
                val hC = cb.contains(bX, bY); p.color = if (hC) Color.GREEN else Color.DKGRAY
                c.drawRoundRect(cb, 50f, 50f, p)
                p.color = if (hC) -16777216 else -1; p.textSize = 30f; c.drawText("🎯 停留或點擊重設基準", cb.centerX(), cb.centerY()+12, p)
                p.color = if (isP) Color.RED else Color.CYAN; p.style = Paint.Style.FILL; c.drawCircle(bX, bY, 45f, p)
                if ((hC || rs.any { it.contains(bX, bY) }) && !isP) {
                    p.style = Paint.Style.STROKE; p.strokeWidth = 12f
                    c.drawArc(bX-70, bY-70, bX+70, bY+70, -90f, ((now-lockS)/1200f*360).coerceAtMost(360f), false, p)
                }
                invalidate()
            }
        })
    }

    private fun next() { ans = bank[cur].o[bank[cur].i]; opts = bank[cur].o.shuffled() }

    override fun onSensorChanged(e: SensorEvent) {
        val now = System.currentTimeMillis(); val isP = now < pnlty
        if (cal) { rX = e.values[0]; rY = e.values[1]; cal = false }
        val w = window.decorView.width.toFloat(); val h = window.decorView.height.toFloat()
        if (w > 0) {
            val s = if (isP) 1.5f else 25f
            bX = (bX - (e.values[0] - rX) * s).coerceIn(50f, w - 50f)
            bY = (bY + (e.values[1] - rY) * s).coerceIn(50f, h - 50f)
        }
        val fi = rs.indexOfFirst { it.contains(bX, bY) }; val ic = cb.contains(bX, bY)
        if ((fi != -1 || ic) && !isP) {
            if (lockS == 0L) lockS = now
            if (now - lockS > 1200) {
                if (ic) { cal = true; bX = w/2; bY = h/2 } else {
                    if (opts[fi] == ans) { score += 100; cur = (cur+1)%bank.size; next(); cal = true; bX = w/2; bY = h/2 }
                    else { score = (score-50).coerceAtLeast(0); pnlty = now+3000 }
                }
                lockS = 0L
            }
        } else lockS = 0L
    }

    override fun onTouchEvent(e: MotionEvent) = true.also { if (e.action == 0) { cal = true; bX = window.decorView.width/2f; bY = window.decorView.height/2f } }
    override fun onResume() { super.onResume(); sm?.registerListener(this, sm?.getDefaultSensor(1), 1) }
    override fun onPause() { super.onPause(); sm?.unregisterListener(this) }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}