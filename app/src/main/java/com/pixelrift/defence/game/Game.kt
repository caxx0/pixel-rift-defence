package com.pixelrift.defence.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Coeur du jeu : état, simulation et rendu d'un tower defense de type
 * "champ ouvert" (les tourelles bloquent les unités au sol, il faut bâtir
 * un labyrinthe ; les dragons volent au-dessus).
 */
class Game(@Suppress("UNUSED_PARAMETER") view: Any, cols: Int) {

    // grille adaptee au ratio de l'ecran : le terrain remplit toute la largeur
    val COLS = cols
    val VW = COLS * CELL
    val EXIT_CX = COLS - 1

    companion object {
        const val VH = 480
        const val CELL = 44
        const val ROWS = 9
        const val MAP_H = ROWS * CELL

        const val SPAWN_CX = 0
        const val SPAWN_CY = 4
        const val EXIT_CY = 4

        const val INF = Int.MAX_VALUE / 4

        val DX = intArrayOf(1, -1, 0, 0)
        val DY = intArrayOf(0, 0, 1, -1)
    }

    enum class Screen { TITLE, PLAYING, PAUSED, GAMEOVER, VICTORY }
    enum class Mode { WAVES50, ENDLESS }
    enum class Diff { NORMAL, HARD }

    enum class TType(
        val nom: String,
        val cost: Int,
        val upg: IntArray,
        val dmg: FloatArray,
        val rate: FloatArray,
        val range: FloatArray,
        val base: String,
        val head: String,
        val desc: String
    ) {
        BASTION("Bastion", 10, intArrayOf(15, 30),
            floatArrayOf(7f, 12f, 20f), floatArrayOf(1.2f, 1.3f, 1.4f), floatArrayOf(56f, 61f, 66f),
            "tb1", "th1", "Tir rapide"),
        VENIN("Venin", 20, intArrayOf(30, 60),
            floatArrayOf(4f, 6f, 9f), floatArrayOf(1.0f, 1.05f, 1.1f), floatArrayOf(56f, 60f, 64f),
            "tb2", "th2", "Poison"),
        MORTIER("Mortier", 50, intArrayOf(60, 110),
            floatArrayOf(16f, 26f, 42f), floatArrayOf(0.55f, 0.6f, 0.65f), floatArrayOf(80f, 85f, 90f),
            "tb3", "th3", "Zone + ralentit"),
        ORAGE("Orage", 100, intArrayOf(120, 220),
            floatArrayOf(18f, 28f, 42f), floatArrayOf(0.75f, 0.8f, 0.85f), floatArrayOf(114f, 118f, 124f),
            "tb4", "th4", "Eclair chainé")
    }

    enum class EType(
        val sprite: String,
        val hp: Int,
        val spd: Float,
        val bounty: Int,
        val leak: Int,
        val armor: Int,
        val flying: Boolean
    ) {
        MELEE("melee", 26, 42f, 3, 1, 0, false),
        CASTER("caster", 20, 48f, 4, 1, 0, false),
        SUPER("super", 210, 30f, 15, 1, 3, false),
        DRAGON("dragon", 120, 58f, 14, 1, 0, true),
        MINOTAURE("minotaure", 700, 24f, 80, 1, 5, false),
        MOMIE("momie", 700, 26f, 80, 1, 4, false),
        PYROMANCIENNE("pyromancienne", 700, 25f, 80, 1, 3, false),
        VALKYRIE("valkyrie", 700, 30f, 90, 1, 3, true),
        MAITRELAME("maitrelame", 700, 34f, 80, 1, 4, false),
        MAGERUNES("magerunes", 700, 24f, 80, 1, 5, false)
    }

    class Enemy(val type: EType, x: Float, y: Float, val hpMax: Int) {
        var x = x
        var y = y
        var hp = hpMax.toFloat()
        var poisonDps = 0f
        var poisonT = 0f
        var slowT = 0f
        var flash = 0f
        var anim = Random.nextFloat() * 6f
        var wob = Random.nextFloat() * 6f
        var metric = 0f
        var dead = false
        var targetCell = -1
        var face = 1f
    }

    class Turret(val type: TType, val cx: Int, val cy: Int) {
        var level = 1
        var cd = 0f
        var angle = 0f
        var recoil = 0f
        var invested = type.cost
        val x = cx * CELL + CELL / 2f
        val y = cy * CELL + CELL / 2f
        val dmg: Float get() = type.dmg[level - 1]
        val rate: Float get() = type.rate[level - 1]
        val range: Float get() = type.range[level - 1]
        fun upgradeCost() = type.upg[level - 1]
        fun sellValue() = (invested * 0.7f).toInt()
    }

    class Projectile(
        var x: Float, var y: Float,
        val kind: Int,
        var dmg: Float,
        val splash: Float,
        val poison: Float,
        val slow: Float,
        var target: Enemy?,
        val speed: Float
    ) {
        var alive = true
        var tx = 0f
        var ty = 0f

        init {
            val t = target
            if (t != null) {
                tx = t.x; ty = t.y
            }
        }
    }

    class Fx(
        val kind: Int,
        var x: Float, var y: Float,
        var life: Float,
        var color: Int = Color.WHITE,
        var text: String = "",
        var r: Float = 0f,
        var points: FloatArray? = null
    ) {
        val max = life
    }

    class SpawnEvent(val t: Float, val type: EType)

    // ------------------------------------------------------------ état

    var screen = Screen.TITLE
    var mode = Mode.WAVES50
    var diff = Diff.NORMAL

    var gold = 60
    var lives = 10
    var wave = 0
    var kills = 0
    var score = 0
    var speedMult = 1

    var buildType: TType? = null
    var selected: Turret? = null
    var shake = 0f
    var time = 0f
    var newRecord = false

    private var msg = ""
    private var msgT = 0f
    private var msgColor = Color.WHITE

    val enemies = ArrayList<Enemy>()
    val turrets = ArrayList<Turret>()
    val projectiles = ArrayList<Projectile>()
    val fx = ArrayList<Fx>()

    private val occupied = arrayOfNulls<Turret>(COLS * ROWS)
    private val blockedDecor = BooleanArray(COLS * ROWS)
    private val flow = IntArray(COLS * ROWS)
    private val bfsTmp = IntArray(COLS * ROWS)

    private var plan: List<SpawnEvent> = emptyList()
    private var planIdx = 0
    private var planClock = 0f
    var waveActive = false
    var intermission = 6f

    @Volatile
    var buttons: Map<String, RectF> = emptyMap()

    // vrai si le dernier touchDown a touche un bouton (pour le retour haptique)
    var lastPressWasButton = false
        private set

    // canvas virtuel adaptatif (recalcule par GameView a chaque frame)
    @Volatile
    var viewW = 800f
    @Volatile
    var viewH = 480f
    @Volatile
    var offX = 0f    // decalage horizontal de la carte (marges laterales)
    @Volatile
    var offYc = 0f   // decalage vertical des ecrans titre/pause/fin

    private var map: Bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)

    val spawnX = SPAWN_CX * CELL + CELL / 2f
    val spawnY = SPAWN_CY * CELL + CELL / 2f
    val nexusX = EXIT_CX * CELL + CELL / 2f
    val nexusY = EXIT_CY * CELL + CELL / 2f

    private val hpMul: Float
        get() = if (diff == Diff.HARD) 1.5f else 1f
    private val bountyMul: Float
        get() = if (diff == Diff.HARD) 0.8f else 1f

    // ------------------------------------------------------------ peintures

    private val pBitmap = Paint()
    private val pFill = Paint()
    private val pStroke = Paint()
    private val pText = Paint().apply {
        color = Color.WHITE; textSize = 14f; isAntiAlias = false
        typeface = android.graphics.Typeface.create("monospace", android.graphics.Typeface.BOLD)
    }
    private val pSmall = Paint().apply {
        color = Color.WHITE; textSize = 12f; isAntiAlias = false
        typeface = android.graphics.Typeface.create("monospace", android.graphics.Typeface.BOLD)
    }
    private val pBig = Paint().apply {
        color = Color.WHITE; textSize = 26f; isAntiAlias = false
        typeface = android.graphics.Typeface.create("monospace", android.graphics.Typeface.BOLD)
    }
    private val pHuge = Paint().apply {
        color = Color.WHITE; textSize = 32f; isAntiAlias = false
        typeface = android.graphics.Typeface.create("monospace", android.graphics.Typeface.BOLD)
    }
    // peintures du menu Material Design 3
    private val pMenuTitle = Paint().apply {
        color = Color.WHITE; textSize = 34f; isAntiAlias = true
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
    }
    private val pMenuBtn = Paint().apply {
        color = Color.WHITE; textSize = 15f; isAntiAlias = true
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
    }
    private val pMenuCta = Paint().apply {
        color = Color.WHITE; textSize = 17f; isAntiAlias = true
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
    }
    private val pMenuSub = Paint().apply {
        color = Color.WHITE; textSize = 14f; isAntiAlias = true
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
    }
    private val pMenuSmall = Paint().apply {
        color = Color.WHITE; textSize = 12f; isAntiAlias = true
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
    }

    // ------------------------------------------------------------ init

    init {
        map = buildMap()
        computeFlow()
    }

    // ------------------------------------------------------------ cycle de vie

    fun startGame() {
        enemies.clear(); turrets.clear(); projectiles.clear(); fx.clear()
        java.util.Arrays.fill(occupied, null)
        gold = 60
        lives = if (diff == Diff.HARD) 6 else 10
        wave = 0; kills = 0; score = 0
        speedMult = 1
        buildType = null; selected = null
        newRecord = false
        waveActive = false
        intermission = 6f
        plan = emptyList(); planIdx = 0
        shake = 0f
        computeFlow()
        screen = Screen.PLAYING
    }

    fun onPauseApp() {
        if (screen == Screen.PLAYING) screen = Screen.PAUSED
    }

    fun update(dtRaw: Float) {
        if (screen != Screen.PLAYING) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        repeat(speedMult) { step(dt) }
    }

    private fun step(dt: Float) {
        time += dt
        msgT = max(0f, msgT - dt)
        shake = max(0f, shake - dt * 2f)

        if (waveActive) {
            planClock += dt
            while (planIdx < plan.size && plan[planIdx].t <= planClock) {
                spawnEnemy(plan[planIdx].type)
                planIdx++
            }
            if (planIdx >= plan.size && enemies.isEmpty()) endWave()
        } else {
            intermission -= dt
            if (intermission <= 0f) startWave()
        }

        updateEnemies(dt)
        updateTurrets(dt)
        updateProjectiles(dt)
        updateFx(dt)

        enemies.removeAll { it.dead }
        projectiles.removeAll { !it.alive }
        fx.removeAll { it.life <= 0f }
    }

    // ------------------------------------------------------------ vagues

    private fun hpScaleFor(w: Int) = 1f + 0.15f * (w - 1) + 0.008f * (w - 1) * (w - 1)
    private fun champScaleFor(w: Int) = 1f + 0.14f * (w - 1)

    private fun championFor(w: Int): EType {
        val champs = listOf(EType.MINOTAURE, EType.MOMIE, EType.PYROMANCIENNE, EType.MAITRELAME, EType.MAGERUNES, EType.VALKYRIE)
        return champs[((w / 10) - 1).mod(champs.size)]
    }

    private fun buildPlan(w: Int): List<SpawnEvent> {
        val list = ArrayList<SpawnEvent>()
        var t = 0.4f
        val melee = minOf(10 + w, 32)
        repeat(melee) { list += SpawnEvent(t, EType.MELEE); t += 0.65f }
        if (w >= 2) {
            t += 1.2f
            val c = minOf(w / 2 + 1, 18)
            repeat(c) { list += SpawnEvent(t, EType.CASTER); t += 0.7f }
        }
        if (w >= 4 && w % 3 == 1) {
            t += 1.2f
            val d = minOf(3 + w / 4, 12)
            repeat(d) { list += SpawnEvent(t, EType.DRAGON); t += 1.0f }
        }
        if (w >= 6 && w % 2 == 0) {
            t += 1.2f
            val s = minOf(3 + w / 5, 10)
            repeat(s) { list += SpawnEvent(t, EType.SUPER); t += 1.2f }
        }
        if (w % 10 == 0) {
            t += 1.5f
            val escort = 8
            repeat(escort) { list += SpawnEvent(t, EType.MELEE); t += 0.5f }
            val c = if (w >= 48) 4 else if (w >= 40) 3 else if (w >= 25) 2 else 1
            val boss = championFor(w)
            repeat(c) { list += SpawnEvent(t, boss); t += 2.2f }
        }
        return list
    }

    private fun startWave() {
        wave++
        plan = buildPlan(wave)
        planIdx = 0
        planClock = 0f
        waveActive = true
        Sfx.play("horn", 0.8f)
    }

    private fun endWave() {
        waveActive = false
        if (mode == Mode.WAVES50 && wave >= 50) {
            newRecord = SaveData.submit(score, wave)
            screen = Screen.VICTORY
            Sfx.play("win")
            return
        }
        val bonus = 10 + wave
        gold += bonus
        score += wave * 100
        fx += Fx(2, nexusX, nexusY - 20f, 1.2f, text = "Vague terminee! +$bonus or", color = Color.YELLOW)
        intermission = 12f
    }

    fun callWaveEarly() {
        if (waveActive || screen != Screen.PLAYING) return
        val bonus = (intermission * 1.5f).toInt()
        if (bonus > 0) {
            gold += bonus
            fx += Fx(2, spawnX, spawnY - 16f, 1f, text = "+$bonus or", color = Color.YELLOW)
        }
        intermission = 0.01f
    }

    private fun spawnEnemy(type: EType) {
        val scale = if (type.bounty >= 80) champScaleFor(wave) else hpScaleFor(wave)
        val hp = (type.hp * scale * hpMul).toInt().coerceAtLeast(1)
        val jx = (Random.nextFloat() - 0.5f) * 12f
        val jy = (Random.nextFloat() - 0.5f) * 12f
        enemies += Enemy(type, spawnX + jx, spawnY + jy, hp)
    }

    // ------------------------------------------------------------ pathfinding

    private fun passable(idx: Int, tempBlocked: Int): Boolean =
        idx != tempBlocked && !blockedDecor[idx] && occupied[idx] == null

    private fun bfs(dest: IntArray, tempBlocked: Int) {
        java.util.Arrays.fill(dest, INF)
        val exitIdx = EXIT_CY * COLS + EXIT_CX
        if (!passable(exitIdx, tempBlocked)) return
        dest[exitIdx] = 0
        val q = ArrayDeque<Int>()
        q.add(exitIdx)
        while (q.isNotEmpty()) {
            val c = q.removeFirst()
            val cx = c % COLS
            val cy = c / COLS
            val d = dest[c] + 1
            for (dir in 0..3) {
                val nx = cx + DX[dir]
                val ny = cy + DY[dir]
                if (nx < 0 || ny < 0 || nx >= COLS || ny >= ROWS) continue
                val n = ny * COLS + nx
                if (dest[n] != INF) continue
                if (!passable(n, tempBlocked)) continue
                dest[n] = d
                q.add(n)
            }
        }
    }

    private fun computeFlow() = bfs(flow, -1)

    private fun pathExistsWith(tempBlocked: Int): Boolean {
        bfs(bfsTmp, tempBlocked)
        return bfsTmp[SPAWN_CY * COLS + SPAWN_CX] < INF
    }

    // ------------------------------------------------------------ construction

    fun canBuild(cx: Int, cy: Int): Boolean {
        if (cx < 0 || cy < 0 || cx >= COLS || cy >= ROWS) return false
        if ((cx == SPAWN_CX && cy == SPAWN_CY) || (cx == EXIT_CX && cy == EXIT_CY)) return false
        val idx = cy * COLS + cx
        if (blockedDecor[idx] || occupied[idx] != null) return false
        return pathExistsWith(idx)
    }

    fun tryBuild(cx: Int, cy: Int, verbose: Boolean): Boolean {
        val bt = buildType ?: return false
        if (cx < 0 || cy < 0 || cx >= COLS || cy >= ROWS) return false
        val idx = cy * COLS + cx
        if (occupied[idx] != null) return false
        if (!canBuild(cx, cy)) {
            if (verbose) {
                showMsg("Impossible ici (bloquerait le chemin)", Color.RED)
                Sfx.play("error")
            }
            return false
        }
        if (gold < bt.cost) {
            if (verbose) {
                showMsg("Pas assez d'or", Color.RED)
                Sfx.play("error")
            }
            return false
        }
        gold -= bt.cost
        val t = Turret(bt, cx, cy)
        occupied[idx] = t
        turrets += t
        computeFlow()
        Sfx.play("build", 0.9f)
        selected = t
        return true
    }

    private fun upgradeSelected() {
        val t = selected ?: return
        if (t.level >= 3) {
            showMsg("Niveau maximum atteint", Color.WHITE)
            return
        }
        val c = t.upgradeCost()
        if (gold < c) {
            showMsg("Pas assez d'or", Color.RED)
            Sfx.play("error")
            return
        }
        gold -= c
        t.invested += c
        t.level++
        Sfx.play("build", 0.9f)
    }

    private fun sellSelected() {
        val t = selected ?: return
        gold += t.sellValue()
        occupied[t.cy * COLS + t.cx] = null
        turrets.remove(t)
        selected = null
        computeFlow()
        Sfx.play("sell")
    }

    // ------------------------------------------------------------ combat

    private fun poisonOfLvl(l: Int) = when (l) { 1 -> 6f; 2 -> 10f; else -> 16f }
    private fun splashOfLvl(l: Int) = when (l) { 1 -> 64f; 2 -> 69f; else -> 77f }
    private fun chainOfLvl(l: Int) = when (l) { 1 -> 3; 2 -> 4; else -> 5 }
    private fun poisonOf(t: Turret) = poisonOfLvl(t.level)
    private fun splashOf(t: Turret) = splashOfLvl(t.level)
    private fun chainOf(t: Turret) = chainOfLvl(t.level)

    private fun dpsLabel(type: TType, level: Int): String {
        val dps = type.dmg[level - 1] * type.rate[level - 1]
        val d = String.format(java.util.Locale.US, "%.1f", dps)
        return when (type) {
            TType.BASTION -> "DPS $d"
            TType.VENIN -> "DPS $d + poison ${poisonOfLvl(level).toInt()}/s"
            TType.MORTIER -> "DPS $d (zone, ralentit)"
            TType.ORAGE -> "DPS $d (chainé x${chainOfLvl(level)})"
        }
    }

    private fun dpsLabelShort(type: TType, level: Int): String {
        val d = String.format(java.util.Locale.US, "%.1f", type.dmg[level - 1] * type.rate[level - 1])
        return when (type) {
            TType.VENIN -> "DPS $d (psn ${poisonOfLvl(level).toInt()})"
            TType.MORTIER -> "DPS $d (zone)"
            TType.ORAGE -> "DPS $d (x${chainOfLvl(level)})"
            else -> "DPS $d"
        }
    }

    private fun damage(e: Enemy, amount: Float, dot: Boolean) {
        if (e.dead) return
        val dmg = if (dot) amount else (amount - e.type.armor).coerceAtLeast(1f)
        e.hp -= dmg
        if (!dot) {
            e.flash = 0.12f
            Sfx.play("hit", 0.35f)
        }
        if (e.hp <= 0) {
            e.dead = true
            kills++
            val b = (e.type.bounty * bountyMul).toInt().coerceAtLeast(1)
            gold += b
            score += b * 3
            fx += Fx(2, e.x, e.y - 12f, 0.8f, text = "+$b", color = Color.YELLOW)
            Sfx.play("coin", 0.6f)
        }
    }

    private fun leak(e: Enemy) {
        e.dead = true
        lives -= e.type.leak
        shake = 0.6f
        Sfx.play("leak", 0.9f)
        fx += Fx(1, nexusX, nexusY, 0.4f, color = Color.RED, r = 34f)
        if (lives <= 0) {
            lives = 0
            newRecord = SaveData.submit(score, wave)
            screen = Screen.GAMEOVER
            Sfx.play("lose")
        }
    }

    private fun fire(t: Turret, target: Enemy) {
        val mx = t.x + cos(t.angle) * 18f
        val my = t.y + 3f + sin(t.angle) * 18f
        t.recoil = 1f
        when (t.type) {
            TType.BASTION -> {
                projectiles += Projectile(mx, my, 0, t.dmg, 0f, 0f, 0f, target, 400f)
                Sfx.play("shoot", 0.5f)
            }
            TType.VENIN -> {
                projectiles += Projectile(mx, my, 1, t.dmg, 0f, poisonOf(t), 0f, target, 320f)
                Sfx.play("shoot", 0.35f)
            }
            TType.MORTIER -> {
                projectiles += Projectile(mx, my, 2, t.dmg, splashOf(t), 0f, 1.2f, target, 250f)
                Sfx.play("mortar", 0.6f)
            }
            TType.ORAGE -> {
                var cur: Enemy? = target
                var dmg = t.dmg
                val hit = ArrayList<Enemy>()
                val pts = ArrayList<Float>()
                pts.add(mx); pts.add(my)
                var lastX = mx; var lastY = my
                while (cur != null && hit.size < chainOf(t)) {
                    val e = cur
                    damage(e, dmg, false)
                    hit.add(e)
                    pts.add(e.x); pts.add(e.y)
                    lastX = e.x; lastY = e.y
                    dmg *= 0.72f
                    var next: Enemy? = null
                    var best = 100f
                    for (o in enemies) {
                        if (o.dead || hit.contains(o)) continue
                        val d = hypot(o.x - lastX, o.y - lastY)
                        if (d < best) { best = d; next = o }
                    }
                    cur = next
                }
                fx += Fx(3, 0f, 0f, 0.13f, color = Color.CYAN, points = pts.toFloatArray())
                Sfx.play("zap", 0.55f)
            }
        }
    }

    // ------------------------------------------------------------ mises a jour

    private fun updateEnemies(dt: Float) {
        for (e in enemies) {
            if (e.dead) continue
            e.flash = max(0f, e.flash - dt)
            e.anim += dt
            if (e.poisonT > 0f) {
                e.poisonT -= dt
                damage(e, e.poisonDps * dt, true)
                if (e.dead) continue
            }
            val slow = if (e.slowT > 0f) { e.slowT -= dt; 0.7f } else 1f
            val sp = e.type.spd * slow
            val dNexus = hypot(nexusX - e.x, nexusY - e.y)
            e.metric = dNexus
            if (dNexus < 18f) { leak(e); continue }
            if (e.type.flying) {
                val dx = (nexusX - e.x) / dNexus
                val dy = (nexusY - e.y) / dNexus
                val wobA = sin(e.anim * 3f + e.wob) * 20f
                if (abs(dx) > 0.1f) e.face = if (dx < 0f) -1f else 1f
                e.x += (dx * sp - dy * wobA) * dt
                e.y += (dy * sp + dx * wobA) * dt
            } else {
                moveGround(e, sp, dt)
            }
        }
    }

    private fun moveGround(e: Enemy, sp: Float, dt: Float) {
        val cx = (e.x / CELL).toInt().coerceIn(0, COLS - 1)
        val cy = (e.y / CELL).toInt().coerceIn(0, ROWS - 1)
        var tcx: Int
        var tcy: Int
        if (e.targetCell < 0) {
            val next = pickNextCell(cx, cy)
            if (next < 0) return
            e.targetCell = next
        }
        tcx = e.targetCell % COLS
        tcy = e.targetCell / COLS
        if (abs(tcx * CELL + CELL / 2f - e.x) < 2f && abs(tcy * CELL + CELL / 2f - e.y) < 2f) {
            val next = pickNextCell(cx, cy)
            if (next < 0) return
            e.targetCell = next
            tcx = next % COLS
            tcy = next / COLS
        }
        val tx = tcx * CELL + CELL / 2f
        val ty = tcy * CELL + CELL / 2f
        val dx = tx - e.x
        val dy = ty - e.y
        val d = hypot(dx, dy)
        if (d < 0.001f) return
        if (abs(dx) > 0.5f) e.face = if (dx < 0f) -1f else 1f
        e.x += dx / d * sp * dt
        e.y += dy / d * sp * dt
    }

    private fun pickNextCell(cx: Int, cy: Int): Int {
        val curDist = flow[cy * COLS + cx]
        var best = INF
        var bestIdx = -1
        for (dy in -1..1) {
            for (dx in -1..1) {
                if (dx == 0 && dy == 0) continue
                val nx = cx + dx
                val ny = cy + dy
                if (nx < 0 || ny < 0 || nx >= COLS || ny >= ROWS) continue
                val n = ny * COLS + nx
                if (!passable(n, -1)) continue
                val f = flow[n]
                if (f >= INF) continue
                if (dx != 0 && dy != 0) {
                    val ortho1 = cy * COLS + nx
                    val ortho2 = ny * COLS + cx
                    if (!passable(ortho1, -1) || !passable(ortho2, -1)) continue
                    if (curDist < INF && f >= curDist) continue
                }
                if (f < best) {
                    best = f
                    bestIdx = n
                }
            }
        }
        return bestIdx
    }

    private fun updateTurrets(dt: Float) {
        for (t in turrets) {
            t.cd -= dt
            t.recoil = max(0f, t.recoil - dt * 6f)
            val range2 = t.range * t.range
            var target: Enemy? = null
            var best = Float.MAX_VALUE
            for (e in enemies) {
                if (e.dead) continue
                val dx = e.x - t.x
                val dy = e.y - t.y
                val d2 = dx * dx + dy * dy
                if (d2 <= range2 && e.metric < best) {
                    best = e.metric
                    target = e
                }
            }
            if (target != null) {
                val want = atan2(target.y - t.y, target.x - t.x)
                t.angle = lerpAngle(t.angle, want, minOf(1f, dt * 12f))
                if (t.cd <= 0f) {
                    fire(t, target)
                    t.cd = 1f / t.rate
                }
            } else if (t.cd < 0f) {
                t.cd = 0f
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        for (p in projectiles) {
            if (!p.alive) continue
            val tgt = p.target
            if (tgt != null && !tgt.dead) {
                p.tx = tgt.x
                p.ty = tgt.y
            }
            val dx = p.tx - p.x
            val dy = p.ty - p.y
            val d = hypot(dx, dy)
            if (d < 9f) {
                p.alive = false
                if (p.splash > 0f) {
                    fx += Fx(1, p.tx, p.ty, 0.25f, color = Color.WHITE, r = p.splash)
                    Sfx.play("mortar", 0.7f)
                    val s2 = p.splash * p.splash
                    for (e in enemies) {
                        if (e.dead) continue
                        val ex = e.x - p.tx
                        val ey = e.y - p.ty
                        if (ex * ex + ey * ey <= s2) {
                            damage(e, p.dmg, false)
                            if (!e.dead) e.slowT = p.slow
                        }
                    }
                } else {
                    if (tgt != null && !tgt.dead) {
                        damage(tgt, p.dmg, false)
                        if (p.poison > 0f && !tgt.dead) {
                            tgt.poisonDps = max(tgt.poisonDps, p.poison)
                            tgt.poisonT = 3f
                        }
                    }
                }
            } else {
                val step = p.speed * dt
                p.x += dx / d * step
                p.y += dy / d * step
            }
        }
    }

    private fun updateFx(dt: Float) {
        for (f in fx) {
            f.life -= dt
            if (f.kind == 2) f.y -= 24f * dt
        }
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        val twoPi = (Math.PI * 2).toFloat()
        var d = b - a
        while (d > Math.PI) d -= twoPi
        while (d < -Math.PI) d += twoPi
        return a + d * t
    }

    private fun showMsg(text: String, color: Int) {
        msg = text
        msgColor = color
        msgT = 2f
    }

    // ------------------------------------------------------------ entrees

    fun touchDown(x: Float, y: Float) {
        // tolerance de toucher : bouton le plus proche du doigt (pad 6px).
        // en partie, tous les boutons sont dans la barre du bas : un tap
        // sur la carte (y < MAP_H) ne doit jamais declencher un bouton.
        val pad = 6f
        val inBar = screen != Screen.PLAYING || y >= MAP_H
        var hitId: String? = null
        if (inBar) {
            var bestD = Float.MAX_VALUE
            for ((id, r) in buttons) {
                if (x >= r.left - pad && x <= r.right + pad && y >= r.top - pad && y <= r.bottom + pad) {
                    val ddx = x - r.centerX()
                    val ddy = y - r.centerY()
                    val d = ddx * ddx + ddy * ddy
                    if (d < bestD) { bestD = d; hitId = id }
                }
            }
        }
        lastPressWasButton = hitId != null
        if (hitId != null) {
            if (!hitId.startsWith("shop")) Sfx.play("click", 0.7f)
            onButton(hitId)
            return
        }
        if (screen != Screen.PLAYING) return
        if (y < MAP_H) {
            val wx = x - offX
            if (wx < 0f || wx >= COLS * CELL) return
            val cx = (wx / CELL).toInt()
            val cy = (y / CELL).toInt()
            val idx = cy * COLS + cx
            if (idx in occupied.indices) {
                val t = occupied[idx]
                if (t != null) {
                    selected = t
                    buildType = null
                } else if (buildType != null) {
                    tryBuild(cx, cy, true)
                } else {
                    selected = null
                }
            }
        }
    }

    fun touchMove(x: Float, y: Float) {
        if (screen != Screen.PLAYING) return
        if (buildType == null) return
        if (y >= MAP_H) return
        for ((_, r) in buttons) if (r.contains(x, y)) return
        val wx = x - offX
        if (wx < 0f || wx >= COLS * CELL) return
        val cx = (wx / CELL).toInt()
        val cy = (y / CELL).toInt()
        tryBuild(cx, cy, false)
    }

    private fun onButton(id: String) {
        when (id) {
            "mode50" -> mode = Mode.WAVES50
            "modeEnd" -> mode = Mode.ENDLESS
            "diffN" -> diff = Diff.NORMAL
            "diffH" -> diff = Diff.HARD
            "start" -> startGame()
            "speed" -> speedMult = when (speedMult) { 1 -> 2; 2 -> 3; else -> 1 }
            "pause" -> if (screen == Screen.PLAYING) screen = Screen.PAUSED
            "next" -> callWaveEarly()
            "upgrade" -> upgradeSelected()
            "sell" -> sellSelected()
            "cancel" -> buildType = null
            "resume" -> screen = Screen.PLAYING
            "restart" -> startGame()
            "menu" -> screen = Screen.TITLE
            "shop0" -> toggleShop(TType.BASTION)
            "shop1" -> toggleShop(TType.VENIN)
            "shop2" -> toggleShop(TType.MORTIER)
            "shop3" -> toggleShop(TType.ORAGE)
        }
    }

    private fun toggleShop(t: TType) {
        if (buildType == t) buildType = null
        else {
            buildType = t
            selected = null
            Sfx.play("click", 0.7f)
        }
    }

    // ------------------------------------------------------------ rendu

    fun render(c: Canvas) {
        // construction dans une carte locale, publiee COMPLETE en fin de frame
        // (le thread UI lit `buttons` en parallel : ne jamais l'exposer a moitie vide)
        val b = HashMap<String, RectF>()
        val vw = viewW
        val vh = viewH
        offX = (vw - VW) / 2f
        offYc = (vh - VH) / 2f

        // marges laterales : damier sombre decoratif (aucune bande noire)
        pFill.style = Paint.Style.FILL
        c.drawColor(0xFF131A0E.toInt())
        if (offX > 0f) {
            pFill.color = 0xFF1A2313.toInt()
            var gx = 0f
            var col = 0
            while (gx < offX - 0.5f) {
                for (row in 0 until ROWS) {
                    if ((col + row) % 2 == 0) {
                        c.drawRect(gx, row * CELL.toFloat(), gx + CELL, (row + 1) * CELL.toFloat(), pFill)
                        c.drawRect(vw - gx - CELL, row * CELL.toFloat(), vw - gx, (row + 1) * CELL.toFloat(), pFill)
                    }
                }
                gx += CELL
                col++
            }
        }

        when (screen) {
            Screen.TITLE -> {
                val tmp = HashMap<String, RectF>()
                c.save(); c.translate(offX, offYc); renderTitle(c, tmp); c.restore()
                for ((id, r) in tmp) b[id] = RectF(r.left + offX, r.top + offYc, r.right + offX, r.bottom + offYc)
            }
            else -> {
                c.save()
                c.translate(offX, 0f)
                if (shake > 0f) {
                    val s = shake * 6f
                    c.translate((Random.nextFloat() - 0.5f) * s, (Random.nextFloat() - 0.5f) * s)
                }
                c.drawBitmap(map, 0f, 0f, pBitmap)
                drawSpawnNexus(c)
                drawTurrets(c)
                drawEnemies(c)
                drawProjectiles(c)
                drawSelection(c)
                drawFx(c)
                c.restore()
                drawHud(c, b)
                val tmp = HashMap<String, RectF>()
                if (screen == Screen.PAUSED) { c.save(); c.translate(offX, offYc); renderPause(c, tmp); c.restore() }
                if (screen == Screen.GAMEOVER) { c.save(); c.translate(offX, offYc); renderEnd(c, tmp, false); c.restore() }
                if (screen == Screen.VICTORY) { c.save(); c.translate(offX, offYc); renderEnd(c, tmp, true); c.restore() }
                for ((id, r) in tmp) b[id] = RectF(r.left + offX, r.top + offYc, r.right + offX, r.bottom + offYc)
            }
        }
        buttons = b
    }

    private fun buildMap(): Bitmap {
        val bmp = Bitmap.createBitmap(VW, MAP_H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rnd = Random(1337)
        pFill.style = Paint.Style.FILL
        for (cy in 0 until ROWS) {
            for (cx in 0 until COLS) {
                pFill.color = if ((cx + cy) % 2 == 0) 0xFF36552D.toInt() else 0xFF314E29.toInt()
                val x = cx * CELL.toFloat()
                val y = cy * CELL.toFloat()
                c.drawRect(x, y, x + CELL, y + CELL, pFill)
            }
        }
        repeat(500) {
            val x = rnd.nextInt(VW - 2)
            val y = rnd.nextInt(MAP_H - 2)
            pFill.color = if (rnd.nextBoolean()) 0xFF2C4626.toInt() else 0xFF3D5C33.toInt()
            c.drawRect(x.toFloat(), y.toFloat(), x + 2f, y + 2f, pFill)
        }
        repeat(170) {
            val x = rnd.nextInt(VW - 6)
            val y = rnd.nextInt(MAP_H - 4)
            pFill.color = 0xFF4A7038.toInt()
            c.drawRect(x.toFloat(), y.toFloat(), x + 3f, y + 1f, pFill)
        }
        repeat(40) {
            val x = rnd.nextInt(VW - 2)
            val y = rnd.nextInt(MAP_H - 2)
            pFill.color = if (rnd.nextBoolean()) 0xFFF4C542.toInt() else 0xFFE86FA8.toInt()
            c.drawRect(x.toFloat(), y.toFloat(), x + 1f, y + 1f, pFill)
        }
        pFill.color = 0xFF1E3018.toInt()
        c.drawRect(0f, 0f, VW.toFloat(), 4f, pFill)
        c.drawRect(0f, MAP_H - 4f, VW.toFloat(), MAP_H.toFloat(), pFill)
        c.drawRect(0f, 0f, 4f, MAP_H.toFloat(), pFill)
        c.drawRect(VW - 4f, 0f, VW.toFloat(), MAP_H.toFloat(), pFill)
        c.drawRect(COLS * CELL.toFloat(), 0f, VW.toFloat(), MAP_H.toFloat(), pFill)

        val rnd2 = Random(777)
        val spawnIdx = SPAWN_CY * COLS + SPAWN_CX
        val exitIdx = EXIT_CY * COLS + EXIT_CX
        var placed = 0
        var guard = 0
        while (placed < 10 && guard < 300) {
            guard++
            val cx = rnd2.nextInt(COLS)
            val cy = rnd2.nextInt(ROWS)
            val idx = cy * COLS + cx
            if (blockedDecor[idx] || idx == spawnIdx || idx == exitIdx) continue
            val bx = cx * CELL.toFloat()
            val by = cy * CELL.toFloat()
            c.drawBitmap(PixelArt.get("buisson"), null, RectF(bx + 4f, by + 4f, bx + 28f, by + 28f), pBitmap)
            placed++
        }
        return bmp
    }

    private fun drawSpawnNexus(c: Canvas) {
        val px = SPAWN_CX * CELL.toFloat()
        val py = SPAWN_CY * CELL.toFloat()
        c.drawBitmap(PixelArt.get("portail"), null, RectF(px, py, px + CELL, py + CELL), pBitmap)
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 2f
        pStroke.color = 0x8800AAFF.toInt()
        c.drawCircle(spawnX, spawnY, 17f + sin(time * 4f) * 4f, pStroke)
        val nx = EXIT_CX * CELL.toFloat()
        val ny = EXIT_CY * CELL.toFloat()
        c.drawBitmap(PixelArt.get("nexus"), null, RectF(nx, ny, nx + CELL, ny + CELL), pBitmap)
        pStroke.color = if (lives <= 5) 0x88FF4444.toInt() else 0x884FC3F7.toInt()
        c.drawCircle(nexusX, nexusY, 17f + sin(time * 4f + 2f) * 4f, pStroke)
    }

    private fun drawTurrets(c: Canvas) {
        for (t in turrets) {
            val bx = t.cx * CELL.toFloat()
            val by = t.cy * CELL.toFloat()
            c.drawBitmap(PixelArt.get(t.type.base), null, RectF(bx, by, bx + CELL, by + CELL), pBitmap)
            c.save()
            val rec = t.recoil * 3f
            c.translate(t.x - cos(t.angle) * rec, t.y + 4f - sin(t.angle) * rec)
            val deg = Math.toDegrees(t.angle.toDouble()).toFloat() + 90f
            c.rotate(deg)
            c.drawBitmap(PixelArt.get(t.type.head), null,
                RectF(-CELL / 2f, -CELL * 0.75f, CELL / 2f, CELL * 0.25f), pBitmap)
            c.restore()
            if (t.level > 1) {
                pFill.style = Paint.Style.FILL
                pFill.color = 0xFFF4C542.toInt()
                for (i in 0 until t.level - 1) {
                    c.drawRect(bx + 10f + i * 6f, by + 27f, bx + 14f + i * 6f, by + 31f, pFill)
                }
            }
        }
    }

    private fun drawEnemies(c: Canvas) {
        for (e in enemies) {
            if (e.dead) continue
            val isDragon = e.type == EType.DRAGON
            val frame = (e.anim / 0.18f).toInt() % 2 == 0
            val name = when {
                isDragon && frame -> "dragon1"
                isDragon -> "dragon2"
                else -> e.type.sprite
            }
            val bmp = PixelArt.get(name)
            val sc = if (name == "melee" || name == "caster" || name == "super" || name == "dragon1" || name == "dragon2" || name == "minotaure" || name == "momie" || name == "pyromancienne" || name == "valkyrie" || name == "maitrelame" || name == "magerunes") 1f else 2f
            val w = bmp.width * sc
            val h = bmp.height * sc
            if (e.type.flying) {
                pFill.style = Paint.Style.FILL
                pFill.color = 0x3C000000.toInt()
                c.drawCircle(e.x, e.y + 11f, 8f, pFill)
            }
            if (e.flash > 0f) {
                pFill.style = Paint.Style.FILL
                pFill.color = 0x80FFFFFF.toInt()
                c.drawCircle(e.x, e.y, 11f, pFill)
            }
            val bobA = if (e.type.flying) 3f else if (e.type.bounty >= 80) 1f else 1.5f
            val spdA = if (e.type.flying) 6f else 10f
            val bob = sin(e.anim * spdA + e.wob) * bobA
            val tilt = if (e.type.flying) 0f else sin(e.anim * spdA + e.wob) * 0.09f
            c.save()
            c.translate(e.x, e.y + bob)
            c.scale(if (e.face < 0f) -1f else 1f, 1f)
            if (tilt != 0f) c.rotate(Math.toDegrees(tilt.toDouble()).toFloat(), 0f, h / 2f)
            c.drawBitmap(bmp, null, RectF(-w / 2f, -h / 2f, w / 2f, h / 2f), pBitmap)
            c.restore()
            if (e.hp < e.hpMax) {
                val bw = if (e.type.bounty >= 80) 30 else 22
                val top = e.y + bob - h / 2f - 6f
                val frac = (e.hp / e.hpMax).coerceIn(0f, 1f)
                pFill.style = Paint.Style.FILL
                pFill.color = 0xFF401010.toInt()
                c.drawRect(e.x - bw / 2f, top, e.x + bw / 2f, top + 3f, pFill)
                pFill.color = 0xFF44CC44.toInt()
                c.drawRect(e.x - bw / 2f, top, e.x - bw / 2f + bw * frac, top + 3f, pFill)
            }
        }
    }

    private fun drawProjectiles(c: Canvas) {
        for (p in projectiles) {
            val name = when (p.kind) {
                0 -> "bolt"
                1 -> "venin"
                else -> "obus"
            }
            val bmp = PixelArt.get(name)
            val sc = if (name == "melee" || name == "caster" || name == "super" || name == "dragon1" || name == "dragon2" || name == "minotaure" || name == "momie" || name == "pyromancienne" || name == "valkyrie" || name == "maitrelame" || name == "magerunes") 1f else 2f
            val w = bmp.width * sc
            val h = bmp.height * sc
            c.drawBitmap(bmp, null, RectF(p.x - w / 2f, p.y - h / 2f, p.x + w / 2f, p.y + h / 2f), pBitmap)
        }
    }

    private fun drawSelection(c: Canvas) {
        val t = selected ?: return
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 2f
        pFill.style = Paint.Style.FILL
        pFill.color = 0x244FC3F7.toInt()
        c.drawCircle(t.x, t.y, t.range, pFill)
        pStroke.color = 0x964FC3F7.toInt()
        c.drawCircle(t.x, t.y, t.range, pStroke)
    }

    private fun drawFx(c: Canvas) {
        for (f in fx) {
            val frac = (f.life / f.max).coerceIn(0f, 1f)
            when (f.kind) {
                0 -> {
                    pFill.style = Paint.Style.FILL
                    pFill.color = f.color
                    c.drawCircle(f.x, f.y, 2f + (1f - frac) * 7f, pFill)
                }
                1 -> {
                    pStroke.style = Paint.Style.STROKE
                    pStroke.strokeWidth = 3f
                    pStroke.color = f.color
                    c.drawCircle(f.x, f.y, f.r * (1.2f - frac), pStroke)
                    pFill.style = Paint.Style.FILL
                    pFill.color = (f.color and 0x00FFFFFF) or ((frac * 140).toInt() shl 24)
                    c.drawCircle(f.x, f.y, f.r * (1.2f - frac) * 0.7f, pFill)
                }
                2 -> {
                    pText.color = (f.color and 0x00FFFFFF) or ((frac * 255).toInt() shl 24)
                    c.drawText(f.text, f.x - pText.measureText(f.text) / 2f, f.y, pText)
                    pText.color = Color.WHITE
                }
                3 -> {
                    val pts = f.points
                    if (pts != null && pts.size >= 4) {
                        pStroke.style = Paint.Style.STROKE
                        pStroke.strokeWidth = 3f
                        pStroke.color = (f.color and 0x00FFFFFF) or ((frac * 200).toInt() shl 24)
                        var i = 0
                        while (i + 3 < pts.size) {
                            c.drawLine(pts[i], pts[i + 1], pts[i + 2], pts[i + 3], pStroke)
                            i += 2
                        }
                        pStroke.strokeWidth = 1f
                        pStroke.color = Color.WHITE
                        i = 0
                        while (i + 3 < pts.size) {
                            c.drawLine(pts[i], pts[i + 1], pts[i + 2], pts[i + 3], pStroke)
                            i += 2
                        }
                    }
                }
            }
        }
    }

    private fun panel(c: Canvas, l: Float, t: Float, r: Float, b: Float) {
        pFill.style = Paint.Style.FILL
        pFill.color = 0xEE101828.toInt()
        c.drawRect(l, t, r, b, pFill)
        pFill.color = 0xFF060A12.toInt()
        c.drawRect(l, b - 2f, r, b, pFill)
    }

    private fun drawButton(c: Canvas, b: MutableMap<String, RectF>, id: String, l: Float, t: Float, r: Float, bo: Float, label: String, selectedBtn: Boolean, enabled: Boolean = true, tint: Int? = null) {
        b[id] = RectF(l, t, r, bo)
        pFill.style = Paint.Style.FILL
        pFill.color = when {
            !enabled -> 0xFF161E2C.toInt()
            tint != null -> tint
            selectedBtn -> 0xFF2E6FDB.toInt()
            else -> 0xFF1E2C42.toInt()
        }
        c.drawRect(l, t, r, bo, pFill)
        // feuille du bas pour du relief
        pFill.color = when {
            !enabled -> 0xFF0C121C.toInt()
            tint != null -> 0xFF1E7A38.toInt()
            selectedBtn -> 0xFF1C4A99.toInt()
            else -> 0xFF121C2C.toInt()
        }
        c.drawRect(l, bo - 4f, r, bo, pFill)
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 2f
        pStroke.color = when {
            selectedBtn -> 0xFF8FC3FF.toInt()
            tint != null -> 0xFF9BE8A8.toInt()
            enabled -> 0xFF4F8CFF.toInt()
            else -> 0xFF2A3848.toInt()
        }
        c.drawRect(l + 1f, t + 1f, r - 1f, bo - 3f, pStroke)
        pText.color = when {
            !enabled -> 0xFF607080.toInt()
            tint != null -> Color.WHITE
            selectedBtn -> Color.WHITE
            else -> 0xFFDDE8F5.toInt()
        }
        c.drawText(label, (l + r) / 2f - pText.measureText(label) / 2f, (t + bo) / 2f + 3f, pText)
        pText.color = Color.WHITE
    }

    private fun drawHud(c: Canvas, b: MutableMap<String, RectF>) {
        val vw = viewW
        val vh = viewH
        val safe = 24f   // marge securisee : coins arrondis de l'ecran
        val btnTop = vh - 84f
        val btnBot = vh - 6f
        panel(c, 0f, MAP_H.toFloat(), vw, vh)

        // bandeau informations en haut de la carte (une seule ligne, sans fond,
        // inscrit loin des coins arrondis)
        pText.color = 0xFFFFD54A.toInt()
        c.drawBitmap(PixelArt.get("piece"), null, RectF(safe + 6f, 9f, safe + 16f, 19f), pBitmap)
        c.drawText("$gold", safe + 20f, 20f, pText)
        pText.color = 0xFFFF7A7A.toInt()
        c.drawBitmap(PixelArt.get("coeur"), null, RectF(safe + 58f, 7f, safe + 72f, 21f), pBitmap)
        c.drawText("$lives", safe + 76f, 20f, pText)
        pText.color = Color.WHITE
        val waveTxt = if (mode == Mode.WAVES50) "VAGUE $wave/50" else "VAGUE $wave"
        val scoreTxt = "SCORE $score"
        val waveW = pText.measureText(waveTxt)
        val scoreW = pText.measureText(scoreTxt)
        c.drawText(waveTxt, vw - safe - 6f - waveW, 20f, pText)
        c.drawText(scoreTxt, vw - safe - 6f - waveW - 10f - scoreW, 20f, pText)

        // boutique (boutons elargis, marge securisee a gauche)
        val shopEnd = safe + 4f + 4 * 80f
        val types = TType.values()
        for (i in types.indices) {
            val t = types[i]
            val l = safe + 4f + i * 80f
            val top = btnTop
            val r = l + 72f
            val bot = btnBot
            drawButton(c, b, "shop$i", l, top, r, bot, "", buildType == t, gold >= t.cost || buildType == t)
            // sprites dessines sans deformation, centres avec une marge :
            // rien ne depasse du cadre du bouton
            val spx = l + 36f
            val spy = top + 20f
            val base = PixelArt.get(t.base)
            val scB = minOf(30f / base.width, 30f / base.height)
            val wb = base.width * scB
            val hb = base.height * scB
            c.drawBitmap(base, null, RectF(spx - wb / 2f, spy - hb / 2f, spx + wb / 2f, spy + hb / 2f), pBitmap)
            val head = PixelArt.get(t.head)
            val scH = minOf(30f / head.width, 30f / head.height)
            val wh = head.width * scH
            val hh = head.height * scH
            c.drawBitmap(head, null, RectF(spx - wh / 2f, spy - hh / 2f - 2f, spx + wh / 2f, spy + hh / 2f - 2f), pBitmap)
            pSmall.color = if (gold >= t.cost) 0xFFF4C542.toInt() else 0xFFFF7070.toInt()
            val costTxt = "${t.cost}or"
            c.drawText(costTxt, (l + r) / 2f - pSmall.measureText(costTxt) / 2f, top + 50f, pSmall)
            pSmall.color = 0xFF9AB0C8.toInt()
            c.drawText(t.nom, (l + r) / 2f - pSmall.measureText(t.nom) / 2f, top + 70f, pSmall)
            pSmall.color = Color.WHITE
        }

        // vague suivante / vitesse / pause : cluster a droite, marge securisee
        val pauseR = vw - safe
        val pauseL = pauseR - 52f
        val speedR = pauseL - 8f
        val speedL = speedR - 56f
        val waveR = speedL - 8f
        val waveL = waveR - 120f
        if (waveActive) {
            drawButton(c, b, "noop", waveL, btnTop, waveR, btnBot, "VAGUE $wave", false, false)
        } else {
            drawButton(c, b, "next", waveL, btnTop, waveR, btnBot, "VAGUE ${wave + 1}", false, true, 0xFF2FA84F.toInt())
            val s = "${intermission.toInt()}s (+${(intermission * 1.5f).toInt()}or)"
            pSmall.color = 0xFFF4C542.toInt()
            c.drawText(s, (waveL + waveR) / 2f - pSmall.measureText(s) / 2f, btnTop + 66f, pSmall)
            pSmall.color = Color.WHITE
        }

        // vitesse / pause / son
        drawButton(c, b, "speed", speedL, btnTop, speedR, btnBot, "x$speedMult", speedMult > 1)
        b["pause"] = RectF(pauseL, btnTop, pauseR, btnBot)
        pFill.style = Paint.Style.FILL
        pFill.color = 0xFF8E3030.toInt()
        c.drawRect(pauseL, btnTop, pauseR, btnBot, pFill)
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 2f
        pStroke.color = 0xFFC25B5B.toInt()
        c.drawRect(pauseL + 1f, btnTop + 1f, pauseR - 1f, btnBot - 1f, pStroke)
        pText.color = Color.WHITE
        c.drawText("II", (pauseL + pauseR) / 2f - pText.measureText("II") / 2f, btnTop + 43f, pText)

        // panneau contextuel : textes centres entre la boutique et les boutons
        // d'action, eux-memes a gauche du cluster vague/vitesse/pause (sans chevauchement)
        val sel = selected
        val bt = buildType
        val cancelR = waveL - 8f
        val cancelL = cancelR - 110f
        val sellR = cancelR
        val sellL = sellR - 110f
        val upR = sellL - 8f
        val upL = upR - 110f
        val cxL = (shopEnd + cancelL) / 2f
        val cxS = (shopEnd + upL) / 2f
        val cxF = (shopEnd + waveL) / 2f
        if (bt != null) {
            pText.color = Color.WHITE
            val d1 = "${bt.nom}: ${bt.desc}"
            c.drawText(d1, cxL - pText.measureText(d1) / 2f, btnTop + 26f, pText)
            pSmall.color = 0xFFF4C542.toInt()
            val d2 = dpsLabel(bt, 1)
            c.drawText(d2, cxL - pSmall.measureText(d2) / 2f, btnTop + 46f, pSmall)
            pSmall.color = 0xFF9AB0C8.toInt()
            val d3 = "Glissez pour construire"
            c.drawText(d3, cxL - pSmall.measureText(d3) / 2f, btnTop + 66f, pSmall)
            pSmall.color = Color.WHITE
            drawButton(c, b, "cancel", cancelL, btnTop + 24f, cancelR, btnTop + 64f, "ANNULER", false)
        } else if (sel != null) {
            pText.color = Color.WHITE
            val s1 = "${sel.type.nom} Nv.${sel.level}"
            c.drawText(s1, cxS - pText.measureText(s1) / 2f, btnTop + 26f, pText)
            pSmall.color = 0xFFF4C542.toInt()
            val s2 = dpsLabelShort(sel.type, sel.level)
            c.drawText(s2, cxS - pSmall.measureText(s2) / 2f, btnTop + 46f, pSmall)
            pSmall.color = 0xFF9AB0C8.toInt()
            val s3 = "Vente : ${sel.sellValue()}or"
            c.drawText(s3, cxS - pSmall.measureText(s3) / 2f, btnTop + 66f, pSmall)
            pSmall.color = Color.WHITE
            if (sel.level < 3) {
                val cost = sel.upgradeCost()
                drawButton(c, b, "upgrade", upL, btnTop + 20f, upR, btnTop + 68f, "UP $cost", false, gold >= cost)
            } else {
                pSmall.color = 0xFF9AB0C8.toInt()
                val mx = "MAX"
                c.drawText(mx, cxS - pSmall.measureText(mx) / 2f, btnTop + 46f, pSmall)
                pSmall.color = Color.WHITE
            }
            drawButton(c, b, "sell", sellL, btnTop + 20f, sellR, btnTop + 68f, "VENDRE", false)
        } else {
            pSmall.color = 0xFF9AB0C8.toInt()
            val h1 = "Choisissez une tourelle"
            c.drawText(h1, cxF - pSmall.measureText(h1) / 2f, btnTop + 26f, pSmall)
            val h2 = "Glissez pour construire un labyrinthe !"
            c.drawText(h2, cxF - pSmall.measureText(h2) / 2f, btnTop + 46f, pSmall)
            pSmall.color = Color.WHITE
        }

        if (msgT > 0f) {
            pText.color = (msgColor and 0x00FFFFFF) or ((minOf(1f, msgT) * 255f).toInt() shl 24)
            c.drawText(msg, vw / 2f - pText.measureText(msg) / 2f, 92f, pText)
            pText.color = Color.WHITE
        }
    }

    private fun renderTitle(c: Canvas, b: MutableMap<String, RectF>) {
        c.drawBitmap(map, 0f, 0f, pBitmap)
        pFill.style = Paint.Style.FILL
        // ciel degradé + etoiles (pixel art)
        val sky = intArrayOf(0xFF0D1B2E.toInt(), 0xFF142244.toInt(), 0xFF1B1A4A.toInt(), 0xFF261248.toInt())
        val bandH = viewH / sky.size
        var by = -offYc
        for (col in sky) {
            pFill.color = col
            c.drawRect(-offX, by, viewW - offX, by + bandH + 1f, pFill)
            by += bandH
        }
        val r = java.util.Random(7)
        for (i in 0 until 50) {
            val sx = -offX + r.nextFloat() * (viewW - 2f * offX - 2f)
            val sy = -offYc + r.nextFloat() * (viewH * 0.6f)
            pFill.color = if (i % 3 == 0) 0xFFFFE9A8.toInt() else 0xFFBFD4FF.toInt()
            c.drawRect(sx, sy, sx + 2f, sy + 2f, pFill)
        }

        // --- scene de bataille en arriere-plan (sprites du jeu) ---
        val left = -offX
        val right = viewW - offX
        val sceneW = right - left
        val gy = 268f   // horizon

        // montagnes lointaines, deux tons
        var mx = left
        var mi = 0
        while (mx < right) {
            val wM = 56f + r.nextInt(56)
            val hM = 26f + r.nextInt(34)
            pFill.color = if (mi % 2 == 0) 0xFF1C1533.toInt() else 0xFF251B45.toInt()
            var xx = mx
            while (xx < mx + wM && xx < right) {
                val t2 = 1f - Math.abs((xx - mx) / wM - 0.5f) * 2f
                c.drawRect(xx, gy - hM * t2, xx + 4f, gy, pFill)
                xx += 4f
            }
            mx += wM * 0.65f
            mi++
        }

        // champ en herbe : bande inferieure de la texture de la carte
        val groundH = (viewH - gy).toInt().coerceAtMost(map.height)
        c.drawBitmap(map, android.graphics.Rect(0, map.height - groundH, map.width, map.height),
            RectF(left, gy, right, viewH), pBitmap)
        pFill.color = 0x38101418.toInt()
        c.drawRect(left, gy, right, viewH, pFill)

        fun spr(name: String, x: Float, y: Float, s: Float) {
            val bmp = PixelArt.get(name)
            val w = bmp.width * s
            val h = bmp.height * s
            c.drawBitmap(bmp, null, RectF(x - w / 2f, y - h, x + w / 2f, y), pBitmap)
        }
        fun turret(type: Int, x: Float, y: Float, s: Float) {
            val base = PixelArt.get("base$type")
            val w = 48f * s
            c.drawBitmap(base, null, RectF(x - w / 2f, y - w, x + w / 2f, y), pBitmap)
            c.drawBitmap(PixelArt.get("head$type"), null, RectF(x - w / 2f, y - w, x + w / 2f, y), pBitmap)
        }
        fun boom(x: Float, y: Float, s: Float) {
            pFill.style = Paint.Style.FILL
            pFill.color = 0xFFFF7043.toInt()
            c.drawRect(x - 8f * s, y - 2f * s, x + 8f * s, y + 2f * s, pFill)
            c.drawRect(x - 2f * s, y - 8f * s, x + 2f * s, y + 8f * s, pFill)
            pFill.color = 0xFFFFD54A.toInt()
            c.drawRect(x - 4f * s, y - 4f * s, x + 4f * s, y + 4f * s, pFill)
            pFill.color = 0xFFFFFFFF.toInt()
            c.drawRect(x - 2f * s, y - 2f * s, x + 2f * s, y + 2f * s, pFill)
        }
        val fx = { f: Float -> left + f * sceneW }

        // decor naturel
        spr("arbre", fx(0.13f), gy + 66f, 2.2f)
        spr("rocher", fx(0.30f), gy + 58f, 2.0f)
        spr("buisson", fx(0.68f), gy + 62f, 2.0f)
        spr("arbre", fx(0.91f), gy + 60f, 1.8f)
        spr("buisson", fx(0.45f), gy + 102f, 1.6f)

        // portail ennemi a gauche, nexus a defendre a droite
        spr("portail", fx(0.05f), gy + 84f, 2.4f)
        spr("nexus", fx(0.95f), gy + 84f, 2.4f)

        // les quatre tourelles en position de defense
        turret(1, fx(0.20f), gy + 96f, 1.4f)
        turret(2, fx(0.33f), gy + 78f, 1.2f)
        turret(3, fx(0.70f), gy + 80f, 1.2f)
        turret(4, fx(0.84f), gy + 98f, 1.4f)

        // vagues ennemies qui avancent vers le nexus
        spr("melee", fx(0.44f), gy + 92f, 2.2f)
        spr("momie", fx(0.50f), gy + 84f, 2.0f)
        spr("minotaure", fx(0.56f), gy + 94f, 2.2f)
        spr("valkyrie", fx(0.62f), gy + 82f, 2.0f)
        spr("caster", fx(0.52f), gy + 112f, 2.2f)
        spr("magerunes", fx(0.60f), gy + 118f, 2.0f)

        // dragons en vol
        spr("dragon1", fx(0.47f), gy - 14f, 2.2f)
        spr("dragon2", fx(0.66f), gy - 22f, 2.0f)

        // projectiles en vol
        spr("bolt", fx(0.27f), gy + 40f, 1.6f)
        spr("bolt", fx(0.36f), gy + 52f, 1.6f)
        spr("venin", fx(0.40f), gy + 66f, 1.6f)
        spr("obus", fx(0.76f), gy - 18f, 1.6f)

        // impacts et flash de tir
        boom(fx(0.53f), gy + 74f, 1.4f)
        boom(fx(0.58f), gy + 58f, 1.0f)
        boom(fx(0.20f), gy + 38f, 0.7f)

        // eclair de la bobine orage vers le dragon
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 2f
        pStroke.color = 0xFF5FF2FF.toInt()
        var lx = fx(0.84f)
        var ly = gy + 34f
        var k = 0
        while (ly > gy - 30f && k < 6) {
            val nx2 = lx + (fx(0.66f) - lx) * 0.3f + (r.nextFloat() - 0.5f) * 14f
            val ny2 = ly + (gy - 30f - ly) * 0.3f
            c.drawLine(lx, ly, nx2, ny2, pStroke)
            lx = nx2
            ly = ny2
            k++
        }
        pFill.style = Paint.Style.FILL

        // assombrit legerement pour la lisibilite du titre
        pFill.color = 0x52101420.toInt()
        c.drawRect(left, -offYc, right, viewH - offYc, pFill)

        val cx = VW / 2f
        c.drawBitmap(PixelArt.get("nexus"), null, RectF(cx - 36f, 26f, cx + 36f, 98f), pBitmap)

        // titre dore avec ombre
        pMenuTitle.color = 0xFF0A0A14.toInt()
        c.drawText("PIXEL RIFT", cx - pMenuTitle.measureText("PIXEL RIFT") / 2f + 3f, 139f, pMenuTitle)
        c.drawText("DEFENCE", cx - pMenuTitle.measureText("DEFENCE") / 2f + 3f, 177f, pMenuTitle)
        pMenuTitle.color = 0xFFF4C542.toInt()
        c.drawText("PIXEL RIFT", cx - pMenuTitle.measureText("PIXEL RIFT") / 2f, 136f, pMenuTitle)
        pMenuTitle.color = 0xFFFFDE7A.toInt()
        c.drawText("DEFENCE", cx - pMenuTitle.measureText("DEFENCE") / 2f, 174f, pMenuTitle)

        pMenuSub.color = 0xFFCAC4D0.toInt()
        val sub = "Defendez le nexus des vagues ennemies"
        c.drawText(sub, VW / 2f - pMenuSub.measureText(sub) / 2f, 206f, pMenuSub)
        pMenuSmall.color = 0xFF938F99.toInt()
        val hint = "Les tourelles bloquent le chemin. Les dragons volent !"
        c.drawText(hint, VW / 2f - pMenuSmall.measureText(hint) / 2f, 228f, pMenuSmall)

        segmented(c, b, cx - 180f, 244f, cx + 180f, 288f,
            listOf(Triple("mode50", "50 VAGUES", Mode.WAVES50), Triple("modeEnd", "INFINI", Mode.ENDLESS)), mode)
        segmented(c, b, cx - 180f, 300f, cx + 180f, 344f,
            listOf(Triple("diffN", "NORMAL", Diff.NORMAL), Triple("diffH", "DIFFICILE", Diff.HARD)), diff)

        // bouton principal rempli (vert vif, avec relief)
        b["start"] = RectF(cx - 100f, 362f, cx + 100f, 414f)
        pFill.style = Paint.Style.FILL
        pFill.color = 0xFF1E8F30.toInt()
        c.drawRoundRect(RectF(cx - 100f, 366f, cx + 100f, 418f), 26f, 26f, pFill)
        pFill.color = 0xFF3DDC55.toInt()
        c.drawRoundRect(RectF(cx - 100f, 362f, cx + 100f, 414f), 26f, 26f, pFill)
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 2f
        pStroke.color = 0xFFA6FFB0.toInt()
        c.drawRoundRect(RectF(cx - 98f, 364f, cx + 98f, 412f), 24f, 24f, pStroke)
        pMenuCta.color = 0xFF06380F.toInt()
        c.drawText("JOUER", cx - pMenuCta.measureText("JOUER") / 2f, 395f, pMenuCta)

        // puce record (assist chip M3)
        val credit = "Hommage pixel art non-officiel a LoL: Turret Defence (2009)"
        if (SaveData.bestScore > 0) {
            pMenuSmall.color = 0xFFD8E2FF.toInt()
            val rec = "Record : ${SaveData.bestScore} points  ·  vague ${SaveData.bestWave}"
            val wRec = pMenuSmall.measureText(rec) + 28f
            pStroke.style = Paint.Style.STROKE
            pStroke.strokeWidth = 1.5f
            pStroke.color = 0xFF938F99.toInt()
            c.drawRoundRect(RectF(VW / 2f - wRec / 2f, 426f, VW / 2f + wRec / 2f, 458f), 16f, 16f, pStroke)
            c.drawText(rec, VW / 2f - pMenuSmall.measureText(rec) / 2f, 447f, pMenuSmall)
            pMenuSmall.color = 0xFF6E8298.toInt()
            c.drawText(credit, VW / 2f - pMenuSmall.measureText(credit) / 2f, 474f, pMenuSmall)
        } else {
            pMenuSmall.color = 0xFF6E8298.toInt()
            c.drawText(credit, VW / 2f - pMenuSmall.measureText(credit) / 2f, 460f, pMenuSmall)
        }
        pMenuSmall.color = Color.WHITE
    }

    private fun <T> segmented(c: Canvas, b: MutableMap<String, RectF>, l: Float, t: Float, r: Float, bo: Float, opts: List<Triple<String, String, T>>, current: T) {
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 1.5f
        pStroke.color = 0xFF938F99.toInt()
        c.drawRoundRect(RectF(l, t, r, bo), 22f, 22f, pStroke)
        val w = (r - l) / opts.size
        for (i in opts.indices) {
            val sl = l + i * w
            val id = opts[i].first
            val label = opts[i].second
            val value = opts[i].third
            b[id] = RectF(sl, t, sl + w, bo)
            val selectedSeg = value == current
            if (selectedSeg) {
                pFill.style = Paint.Style.FILL
                pFill.color = 0xFF2E6FDB.toInt()
                c.drawRoundRect(RectF(sl + 3f, t + 3f, sl + w - 3f, bo - 3f), 19f, 19f, pFill)
            }
            if (i > 0) {
                val prevSel = opts[i - 1].third == current
                if (!prevSel && !selectedSeg) {
                    c.drawLine(sl, t + 10f, sl, bo - 10f, pStroke)
                }
            }
            pMenuBtn.color = if (selectedSeg) Color.WHITE else 0xFFB9C6D8.toInt()
            val lab = if (selectedSeg) "✓ $label" else label
            c.drawText(lab, sl + w / 2f - pMenuBtn.measureText(lab) / 2f, (t + bo) / 2f + 5f, pMenuBtn)
        }
    }

    private fun renderPause(c: Canvas, b: MutableMap<String, RectF>) {
        pFill.style = Paint.Style.FILL
        pFill.color = 0xB3101828.toInt()
        c.drawRect(-offX, -offYc, viewW - offX, viewH - offYc, pFill)
        pHuge.color = 0xFF0A0A14.toInt()
        c.drawText("PAUSE", VW / 2f - pHuge.measureText("PAUSE") / 2f + 3f, 173f, pHuge)
        pHuge.color = Color.WHITE
        c.drawText("PAUSE", VW / 2f - pHuge.measureText("PAUSE") / 2f, 170f, pHuge)
        val cx = VW / 2f
        drawButton(c, b, "resume", cx - 100f, 210f, cx + 100f, 260f, "REPRENDRE", true)
        drawButton(c, b, "restart", cx - 100f, 270f, cx + 100f, 320f, "RECOMMENCER", false)
        drawButton(c, b, "menu", cx - 100f, 330f, cx + 100f, 380f, "MENU", false)
    }

    private fun renderEnd(c: Canvas, b: MutableMap<String, RectF>, victory: Boolean) {
        pFill.style = Paint.Style.FILL
        pFill.color = 0xC0080C14.toInt()
        c.drawRect(-offX, -offYc, viewW - offX, viewH - offYc, pFill)
        val title = if (victory) "VICTOIRE !" else "NEXUS DETRUIT"
        pHuge.color = if (victory) 0xFF88E06A.toInt() else 0xFFFF7070.toInt()
        c.drawText(title, VW / 2f - pHuge.measureText(title) / 2f, 170f, pHuge)
        pHuge.color = Color.WHITE
        pText.color = Color.WHITE
        val l1 = "Vague atteinte : $wave"
        c.drawText(l1, VW / 2f - pText.measureText(l1) / 2f, 222f, pText)
        val l2 = "Ennemis vaincus : $kills"
        c.drawText(l2, VW / 2f - pText.measureText(l2) / 2f, 246f, pText)
        val l3 = "Score : $score"
        c.drawText(l3, VW / 2f - pText.measureText(l3) / 2f, 270f, pText)
        if (newRecord) {
            pText.color = 0xFFF4C542.toInt()
            val rec = "NOUVEAU RECORD !"
            c.drawText(rec, VW / 2f - pText.measureText(rec) / 2f, 302f, pText)
            pText.color = Color.WHITE
        } else if (SaveData.bestScore > 0) {
            pSmall.color = 0xFF9AB0C8.toInt()
            val rec = "Record : ${SaveData.bestScore} points (vague ${SaveData.bestWave})"
            c.drawText(rec, VW / 2f - pSmall.measureText(rec) / 2f, 302f, pSmall)
            pSmall.color = Color.WHITE
        }
        val cx = VW / 2f
        drawButton(c, b, "restart", cx - 100f, 325f, cx + 100f, 380f, "REJOUER", true)
        drawButton(c, b, "menu", cx - 100f, 390f, cx + 100f, 445f, "MENU", false)
    }
}
