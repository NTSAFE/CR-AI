package com.crai.app

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.View
import android.widget.*
import kotlin.math.*

class MainActivity : Activity() {
    private lateinit var arena: ArenaView
    private lateinit var status: TextView
    private lateinit var startButton: Button
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(17,24,43)
        window.navigationBarColor = Color.rgb(17,24,43)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 10)
            setBackgroundColor(Color.rgb(17,24,43))
        }
        val title = TextView(this).apply {
            text = "CR AI  •  SIMULATOR"
            textSize = 23f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); gravity = 17
        }
        root.addView(title, LinearLayout.LayoutParams(-1, 42))
        val subtitle = TextView(this).apply {
            text = "نبرد آزمایشی آفلاین با تصمیم‌گیری خودکار"
            textSize = 13f; setTextColor(Color.rgb(180,190,220)); gravity = 17
        }
        root.addView(subtitle, LinearLayout.LayoutParams(-1, 30))
        arena = ArenaView(this)
        root.addView(arena, LinearLayout.LayoutParams(-1, 0, 1f))
        status = TextView(this).apply {
            text = "آماده شروع؛ دو طرف به‌صورت خودکار بازی می‌کنند."
            textSize = 13f; setTextColor(Color.WHITE); gravity = 17
            setPadding(4, 8, 4, 8)
        }
        root.addView(status, LinearLayout.LayoutParams(-1, 44))
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        startButton = Button(this).apply {
            text = "شروع"
            setOnClickListener {
                if (arena.running) { arena.pause(); text = "ادامه" }
                else { arena.start(); text = "توقف" }
            }
        }
        val reset = Button(this).apply {
            text = "شروع مجدد"
            setOnClickListener { arena.reset(); startButton.text = "شروع"; status.text = "بازی از نو آماده شد." }
        }
        controls.addView(startButton, LinearLayout.LayoutParams(0, 52, 1f))
        controls.addView(reset, LinearLayout.LayoutParams(0, 52, 1f))
        root.addView(controls)
        arena.onStatus = { status.text = it }
        setContentView(root)
    }
    override fun onPause() { super.onPause(); if (::arena.isInitialized) arena.pause() }
}

private data class Troop(
    val side: Int, val lane: Int, var y: Float, var hp: Float,
    val maxHp: Float, val speed: Float, val damage: Float, val range: Float,
    val name: String
)

private class ArenaView(context: android.content.Context) : View(context) {
    var onStatus: ((String)->Unit)? = null
    var running = false
    private val troops = mutableListOf<Troop>()
    private val paint = Paint(3)
    private var blueTower = 100f
    private var redTower = 100f
    private var blueElixir = 5f
    private var redElixir = 5f
    private var elapsed = 0f
    private var last = System.currentTimeMillis()
    private var lastDecision = 0f
    private var winner = ""
    private val names = listOf("Knight", "Archer", "Giant", "Runner")
    private val costs = listOf(3f, 3f, 5f, 2f)
    private val hp = listOf(32f, 19f, 75f, 14f)
    private val speeds = listOf(25f, 19f, 12f, 39f)
    private val damages = listOf(8f, 6f, 13f, 5f)

    fun start() { if (winner.isNotEmpty()) reset(); running = true; last = System.currentTimeMillis(); invalidate() }
    fun pause() { running = false; invalidate() }
    fun reset() {
        running = false; troops.clear(); blueTower=100f; redTower=100f
        blueElixir=5f; redElixir=5f; elapsed=0f; lastDecision=0f; winner=""
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        c.drawColor(Color.rgb(24, 72, 65))
        val mid = h/2f
        paint.color = Color.rgb(42, 105, 88); c.drawRect(0f,0f,w,h,paint)
        paint.color = Color.rgb(30, 82, 74)
        c.drawRect(w*.08f,0f,w*.92f,h,paint)
        paint.color = Color.rgb(167, 145, 105)
        c.drawRect(w*.08f,mid-10,w*.92f,mid+10,paint)
        paint.color = Color.rgb(70, 125, 195)
        c.drawRect(w*.32f,mid-13,w*.44f,mid+13,paint)
        c.drawRect(w*.56f,mid-13,w*.68f,mid+13,paint)

        drawTower(c,w*.5f,h*.08f,redTower,Color.rgb(220,75,82),"RED")
        drawTower(c,w*.5f,h*.92f,blueTower,Color.rgb(65,145,245),"BLUE")
        drawText(c,"AI OPPONENT",w*.5f,h*.035f,12f,Color.WHITE,true)
        drawText(c,"YOUR AI",w*.5f,h*.975f,12f,Color.WHITE,true)
        drawText(c,"ELIXIR  ${redElixir.toInt()}",w*.5f,h*.15f,13f,Color.WHITE,true)
        drawText(c,"ELIXIR  ${blueElixir.toInt()}",w*.5f,h*.85f,13f,Color.WHITE,true)

        troops.forEach { t ->
            val x = if (t.lane==0) w*.28f else w*.72f
            val color = if (t.side==0) Color.rgb(78,160,255) else Color.rgb(245,91,99)
            paint.color = color
            c.drawCircle(x,t.y,13f,paint)
            paint.color = Color.BLACK
            c.drawRect(x-14,t.y-21,x+14,t.y-17,paint)
            paint.color = Color.GREEN
            c.drawRect(x-14,t.y-21,x-14+28*(t.hp/t.maxHp).coerceIn(0f,1f),t.y-17,paint)
            drawText(c,t.name.take(1),x,t.y+5,12f,Color.WHITE,true)
        }
        drawText(c,"TIME  ${elapsed.toInt()}s",w*.5f,mid+45,12f,Color.WHITE,true)
        if (!running && winner.isEmpty()) drawText(c,"TAP START",w*.5f,mid-42,18f,Color.WHITE,true)
        if (winner.isNotEmpty()) drawText(c,winner,w*.5f,mid-45,24f,Color.YELLOW,true)

        if (running) {
            val now = System.currentTimeMillis()
            val dt = ((now-last)/1000f).coerceIn(0f,.05f)
            last = now
            update(dt)
            postInvalidateDelayed(33)
        }
    }

    private fun update(dt: Float) {
        elapsed += dt
        blueElixir = (blueElixir + dt*.42f).coerceAtMost(10f)
        redElixir = (redElixir + dt*.42f).coerceAtMost(10f)
        lastDecision += dt
        if (lastDecision >= 1.25f) {
            lastDecision = 0f
            chooseAndDeploy(0)
            chooseAndDeploy(1)
        }
        val mid = height/2f
        val top = height*.08f
        val bottom = height*.92f
        val iterator = troops.iterator()
        while (iterator.hasNext()) {
            val t = iterator.next()
            val enemy = troops.filter { it.side != t.side && it.lane == t.lane && abs(it.y-t.y)<t.range+12 }
                .minByOrNull { abs(it.y-t.y) }
            if (enemy != null) {
                enemy.hp -= t.damage*dt
            } else {
                val target = if (t.side==0) top+28 else bottom-28
                val direction = if (t.side==0) -1f else 1f
                t.y += direction*t.speed*dt
                if (abs(t.y-target)<10f) {
                    if (t.side==0) blueTower -= t.damage*dt else redTower -= t.damage*dt
                    t.y = target
                }
            }
            if (t.hp <= 0) iterator.remove()
        }
        if (blueTower<=0 || redTower<=0 || elapsed>180f) {
            winner = when {
                blueTower>redTower -> "BLUE AI WINS"
                redTower>blueTower -> "RED AI WINS"
                else -> "DRAW"
            }
            running = false
            onStatus?.invoke("پایان مسابقه: $winner")
        } else {
            onStatus?.invoke("در حال بازی خودکار • نیروها: ${troops.size} • زمان: ${elapsed.toInt()} ثانیه")
        }
    }

    private fun chooseAndDeploy(side: Int) {
        val energy = if (side==0) redElixir else blueElixir
        val affordable = costs.indices.filter { costs[it] <= energy }
        if (affordable.isEmpty()) return
        // Simple deterministic policy: prefer Giant when affordable, otherwise cycle by lane pressure.
        val pick = when {
            2 in affordable -> 2
            troops.count { it.side==side } < 2 && 0 in affordable -> 0
            1 in affordable && troops.count { it.lane==1 } < troops.count { it.lane==0 } -> 1
            else -> affordable.minBy { costs[it] }
        }
        if (side==0) redElixir -= costs[pick] else blueElixir -= costs[pick]
        val lane = if (troops.count { it.side==side && it.lane==0 } <= troops.count { it.side==side && it.lane==1 }) 0 else 1
        val y = if (side==0) height*.18f else height*.82f
        troops.add(Troop(side,lane,y,hp[pick],hp[pick],speeds[pick],damages[pick],if(pick==1) 48f else 30f,names[pick]))
    }

    private fun drawTower(c:Canvas,x:Float,y:Float,health:Float,color:Int,label:String) {
        paint.color=color; c.drawRoundRect(x-35,y-24,x+35,y+24,10f,10f,paint)
        paint.color=Color.BLACK; c.drawRect(x-38,y-34,x+38,y-29,paint)
        paint.color=Color.GREEN; c.drawRect(x-38,y-34,x-38+76*(health/100f).coerceIn(0f,1f),y-29,paint)
        drawText(c,"${health.toInt()}%",x,y+5,13f,Color.WHITE,true)
    }
    private fun drawText(c:Canvas,s:String,x:Float,y:Float,size:Float,color:Int,bold:Boolean) {
        paint.color=color; paint.textSize=size; paint.textAlign=Paint.Align.CENTER
        paint.typeface=if(bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        c.drawText(s,x,y,paint)
    }
}
